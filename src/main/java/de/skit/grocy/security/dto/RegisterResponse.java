package de.skit.grocy.security.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RegisterResponse(
        String message,
        String email,
        String devVerificationLink,
        Boolean alreadyVerified) {

    public RegisterResponse(String message, String email, String devVerificationLink) {
        this(message, email, devVerificationLink, null);
    }

    public static RegisterResponse verified(String email) {
        return new RegisterResponse("Diese E-Mail-Adresse ist bereits bestätigt. Melde dich mit deinem bisherigen Passwort an.",
                email, null, true);
    }
}
