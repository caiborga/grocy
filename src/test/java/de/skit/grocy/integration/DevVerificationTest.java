package de.skit.grocy.integration;

import de.skit.grocy.mail.MailProperties;
import de.skit.grocy.mail.MailService;
import de.skit.grocy.security.AuthService;
import de.skit.grocy.security.dto.ForgotPasswordRequest;
import de.skit.grocy.security.dto.RegisterRequest;
import de.skit.grocy.security.dto.VerifyEmailRequest;
import de.skit.grocy.security.session.AuthSessionService;
import de.skit.grocy.security.token.AuthTokenService;
import de.skit.grocy.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DevVerificationTest extends IntegrationTestBase {
    @Autowired UserService users;
    @Autowired AuthTokenService tokens;
    @Autowired PasswordEncoder encoder;
    @Autowired AuthSessionService sessions;

    private final RegisterRequest request = new RegisterRequest("Local", "dev@example.org", "testpassword");
    private final ForgotPasswordRequest resend = new ForgotPasswordRequest(request.email());

    private AuthService service(boolean mailEnabled, String... profiles) {
        var env = new MockEnvironment();
        env.setActiveProfiles(profiles);
        var mail = new MailProperties();
        mail.setEnabled(mailEnabled);
        return new AuthService(users, userRepository, tokens, mock(MailService.class), mail, env,
                encoder, sessions, "http://localhost:8080", true);
    }

    @Test
    void localLinkCanBeRenewedAndUsedForNormalVerification() {
        var auth = service(false, "local");
        String prefix = "/verify-email?token=";
        String link = auth.register(request).devVerificationLink();
        assertThat(link).startsWith(prefix);
        String renewed = auth.resendVerification(resend).devVerificationLink();
        assertThat(renewed).startsWith(prefix).isNotEqualTo(link);
        auth.verifyEmail(new VerifyEmailRequest(renewed.substring(prefix.length())));
        assertThat(userRepository.findByEmail(request.email()).orElseThrow().isEmailVerified()).isTrue();
        assertThat(auth.resendVerification(resend).alreadyVerified()).isTrue();
        assertThat(auth.register(request).alreadyVerified()).isTrue();
        var prod = service(false, "prod");
        assertThat(prod.register(request).alreadyVerified()).isNull();
        assertThat(prod.resendVerification(resend).alreadyVerified()).isNull();
    }

    @Test
    void linkIsOmittedOutsideLocalOrWhenMailIsEnabled() throws Exception {
        var prod = service(false, "prod");
        assertThat(objectMapper.writeValueAsString(prod.register(request))).doesNotContain("devVerificationLink");
        for (var auth : new AuthService[] { prod, service(false), service(false, "local", "prod"),
                service(true, "local") }) {
            assertThat(objectMapper.writeValueAsString(auth.resendVerification(resend)))
                    .doesNotContain("devVerificationLink");
        }
    }
}
