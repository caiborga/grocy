package de.skit.grocy.integration;

import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ChangePasswordTest extends IntegrationTestBase {
    @Test
    void changeRequiresCurrentPasswordAndKeepsOnlyCurrentSession() throws Exception {
        String email = "change@example.org";
        String current = registerAndLogin(email);
        String login = "{\"email\":\"" + email + "\",\"password\":\"secret123\"}";
        String other = objectMapper.readTree(mockMvc.perform(post("/api/auth/login")
                .contentType("application/json").content(login)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("accessToken").asText();
        String path = "/api/auth/change-password";
        String body = "{\"currentPassword\":\"secret123\",\"newPassword\":\"changed456\"}";
        mockMvc.perform(post(path).contentType("application/json").content(body))
                .andExpect(status().is4xxClientError());
        for (String invalid : new String[]{body.replace("secret123", "wrong"),
                body.replace("changed456", "short"), body.replace("changed456", "secret123")}) {
            mockMvc.perform(post(path).header("Authorization", "Bearer " + current)
                    .contentType("application/json").content(invalid)).andExpect(status().isBadRequest());
        }
        mockMvc.perform(post(path).header("Authorization", "Bearer " + current)
                .contentType("application/json").content(body)).andExpect(status().isOk());
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + current)).andExpect(status().isOk());
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + other)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType("application/json").content(login))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType("application/json").content(login.replace("secret123", "changed456")))
                .andExpect(status().isOk());
    }
}
