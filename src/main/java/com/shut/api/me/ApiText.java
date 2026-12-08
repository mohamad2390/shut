package com.shut.api.me;

import com.shut.api.BadRequestException;
import com.shut.auth.InvalidPhoneException;
import com.shut.auth.PhoneNumbers;

/** Checks the texts a member sends, with the same rules the bot applies to what is typed there. */
public final class ApiText {

    private ApiText() {
    }

    private static String clean(String raw) {
        return raw.strip().replaceAll("\\s+", " ");
    }

    /** @throws BadRequestException if it is empty or longer than {@code max} */
    public static String required(String raw, int max, String what) {
        String value = raw == null ? "" : clean(raw);
        if (value.isEmpty()) {
            throw new BadRequestException(what + " is required");
        }
        if (value.length() > max) {
            throw new BadRequestException(what + " can be at most " + max + " characters");
        }
        return value;
    }

    /** Empty becomes null (the field is cleared). @throws BadRequestException if it is longer than {@code max} */
    public static String optional(String raw, int max, String what) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = clean(raw);
        if (value.length() > max) {
            throw new BadRequestException(what + " can be at most " + max + " characters");
        }
        return value;
    }

    /** A mobile number stored as {@code 09xxxxxxxxx}. @throws BadRequestException if it is not one */
    public static String mobile(String raw) {
        try {
            return PhoneNumbers.normalize(raw);
        } catch (InvalidPhoneException e) {
            throw new BadRequestException("The phone number is not valid");
        }
    }
}
