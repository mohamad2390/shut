package com.shut.api.auth;

import com.shut.auth.OtpService;
import com.shut.auth.PhoneNumbers;
import com.shut.auth.SessionService;
import com.shut.auth.TelegramSignInService;
import com.shut.auth.WebAccountService;
import com.shut.user.service.UserService;
import org.springframework.stereotype.Service;

/** Signing in to the web app: a code by SMS, then a token. */
@Service
public class AuthApiService {

    private final OtpService otp;
    private final WebAccountService accounts;
    private final SessionService sessions;
    private final UserService users;
    private final TelegramSignInService telegram;

    public AuthApiService(OtpService otp, WebAccountService accounts, SessionService sessions, UserService users,
                          TelegramSignInService telegram) {
        this.otp = otp;
        this.accounts = accounts;
        this.sessions = sessions;
        this.users = users;
        this.telegram = telegram;
    }

    public void requestCode(String phone) {
        otp.request(PhoneNumbers.normalize(phone));
    }

    /** Checks the code, finds or creates the account of that phone and signs it in. */
    public LoginResponse login(String phone, String code) {
        String normalized = PhoneNumbers.normalize(phone);
        otp.verify(normalized, code);
        var user = accounts.accountFor(normalized);
        SessionService.Issued issued = sessions.create(user.getId());
        return new LoginResponse(issued.token(), issued.expiresAt(), MeResponse.of(user));
    }

    /** Messages a code to the Telegram account with that username. */
    public void requestUsernameCode(String username) {
        telegram.requestUsernameCode(username);
    }

    public LoginResponse loginWithUsername(String username, String code) {
        return signedIn(telegram.verifyUsernameCode(username, code));
    }

    /** Starts the "sign in with Telegram" button flow. */
    public TelegramStartedResponse startTelegram() {
        TelegramSignInService.Started started = telegram.start();
        return new TelegramStartedResponse(started.token(), started.link(), started.expiresInSeconds());
    }

    public LoginResponse loginWithTelegram(String token, String code) {
        return signedIn(telegram.verifyRequest(token, code));
    }

    private LoginResponse signedIn(com.shut.user.entity.User user) {
        SessionService.Issued issued = sessions.create(user.getId());
        return new LoginResponse(issued.token(), issued.expiresAt(), MeResponse.of(user));
    }

    public MeResponse me(String authorization) {
        return MeResponse.of(users.findById(sessions.requireUserId(authorization)));
    }

    public void logout(String authorization) {
        sessions.revoke(authorization);
    }
}
