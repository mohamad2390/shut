package com.shut.auth;

import com.shut.common.text.PersianDigits;
import com.shut.user.dto.UserOnboardingRequest;
import com.shut.user.entity.TelegramAccount;
import com.shut.user.entity.User;
import com.shut.user.repository.TelegramAccountRepository;
import com.shut.user.repository.UserRepository;
import com.shut.user.service.UserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Signing in to the web with a Telegram account, in two ways. With a username, the bot messages a code to the account
 * that has that username. With the "sign in with Telegram" button, the site starts a request, the person opens it in
 * the bot, the bot hands them a code, and they type it on the site; this also creates the profile of someone who has
 * never used the bot.
 */
@Service
public class TelegramSignInService {

    static final Duration REQUEST_LIFETIME = Duration.ofMinutes(10);
    static final int MAX_CODES_PER_REQUEST = 5;
    static final int MAX_WRONG_ATTEMPTS = 5;
    static final int MAX_REQUESTS_PER_MINUTE = 200;

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9_]{5,32}");
    private static final String KEY_PREFIX = "tg:";

    /** A started website request: the token stays in the site's server, the link goes to the person. */
    public record Started(String token, String link, long expiresInSeconds) {
    }

    private final OtpService otp;
    private final TelegramAccountRepository accounts;
    private final UserRepository users;
    private final UserService userService;
    private final TelegramLoginRequestRepository requests;
    private final ObjectProvider<TelegramCodeSender> sender;
    private final Clock clock;
    private final String botUsername;
    private final SecureRandom random = new SecureRandom();

    public TelegramSignInService(OtpService otp, TelegramAccountRepository accounts, UserRepository users,
                                 UserService userService, TelegramLoginRequestRepository requests,
                                 ObjectProvider<TelegramCodeSender> sender, Clock clock,
                                 @Value("${telegram.bot.username:}") String botUsername) {
        this.otp = otp;
        this.accounts = accounts;
        this.users = users;
        this.userService = userService;
        this.requests = requests;
        this.sender = sender;
        this.clock = clock;
        this.botUsername = botUsername == null ? "" : botUsername.replace("@", "").trim();
    }

    // ---- by username ---------------------------------------------------------------------------------------

    /**
     * Messages a code to the Telegram account with that username. Nothing tells the caller whether such an account
     * exists; the code goes to the account's id, so someone who only took over a released username gets nothing.
     *
     * @throws TooManyOtpRequestsException if codes were asked for too often
     */
    @Transactional
    public void requestUsernameCode(String username) {
        String normalized = normalizeUsername(username);
        TelegramCodeSender codeSender = sender.getIfAvailable();
        if (normalized == null || codeSender == null) {
            return;
        }
        accounts.findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc(normalized)
                .ifPresent(account -> otp.request(KEY_PREFIX + normalized,
                        code -> codeSender.send(account.getTelegramId(), code)));
    }

    /** @throws InvalidOtpException if the username, the code or the account is not right */
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public User verifyUsernameCode(String username, String code) {
        String normalized = normalizeUsername(username);
        if (normalized == null) {
            throw new InvalidOtpException();
        }
        otp.verify(KEY_PREFIX + normalized, code);
        TelegramAccount account = accounts.findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc(normalized)
                .orElseThrow(InvalidOtpException::new);
        return active(users.findById(account.getUserId()).orElseThrow(InvalidOtpException::new));
    }

    /** Lower case without the {@code @}, or null if it cannot be a Telegram username. */
    static String normalizeUsername(String username) {
        if (username == null) {
            return null;
        }
        String normalized = username.trim().replace("@", "").toLowerCase();
        return USERNAME.matcher(normalized).matches() ? normalized : null;
    }

    // ---- the "sign in with Telegram" button -----------------------------------------------------------------

    /** Starts a request. The link opens the bot with the request's token. */
    @Transactional
    public Started start() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (requests.countByCreatedAtAfter(now.minusMinutes(1)) >= MAX_REQUESTS_PER_MINUTE) {
            throw new TooManyOtpRequestsException("Too many sign-ins were started; try again in a minute");
        }
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        requests.save(new TelegramLoginRequest(Hashing.sha256(token), now.plus(REQUEST_LIFETIME), now));
        String link = botUsername.isEmpty() ? null : "https://t.me/" + botUsername + "?start=" + LoginLinks.PAYLOAD_PREFIX + token;
        return new Started(token, link, REQUEST_LIFETIME.toSeconds());
    }

    /**
     * Called by the bot when a person presses "get code" for a request: the person becomes the request's Telegram
     * account and gets a fresh code, which the bot must show only to them.
     *
     * @return the code
     * @throws InvalidOtpException         if the request is unknown, expired or already used
     * @throws TooManyOtpRequestsException if this request already got its codes
     */
    @Transactional
    public String issueCode(String token, long telegramId, String username, String firstName, String lastName) {
        TelegramLoginRequest request = open(token);
        if (request.getCodesIssued() >= MAX_CODES_PER_REQUEST) {
            throw new TooManyOtpRequestsException("This sign-in already got its codes; start again on the site");
        }
        String code = "%06d".formatted(random.nextInt(1_000_000));
        request.issue(telegramId, username, firstName, lastName, codeHash(token, code));
        return code;
    }

    /**
     * Checks the code typed on the site and returns the profile of the Telegram account that got it, creating the
     * profile when this is the account's first contact.
     *
     * @throws InvalidOtpException if the request or the code is not right
     */
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public User verifyRequest(String token, String code) {
        TelegramLoginRequest request = open(token);
        if (request.getCodeHash() == null || request.getAttempts() >= MAX_WRONG_ATTEMPTS) {
            throw new InvalidOtpException();
        }
        request.recordAttempt();
        String given = code == null ? "" : PersianDigits.toAscii(code).trim();
        if (!Hashing.same(request.getCodeHash(), codeHash(token, given))) {
            throw new InvalidOtpException();
        }
        request.markUsed();
        return active(userService.onboard(new UserOnboardingRequest(request.getTelegramId(),
                request.getTelegramUsername(), request.getFirstName(), request.getLastName())));
    }

    private TelegramLoginRequest open(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidOtpException();
        }
        Optional<TelegramLoginRequest> found = requests.findByTokenHash(Hashing.sha256(token.trim()));
        TelegramLoginRequest request = found.orElseThrow(InvalidOtpException::new);
        if (request.isUsed() || request.getExpiresAt().isBefore(OffsetDateTime.now(clock))) {
            throw new InvalidOtpException();
        }
        return request;
    }

    private static User active(User user) {
        if (!user.isActive()) {
            throw new UnauthorizedException("This account is disabled");
        }
        return user;
    }

    private static String codeHash(String token, String code) {
        return Hashing.sha256(token.trim() + ":" + code);
    }
}
