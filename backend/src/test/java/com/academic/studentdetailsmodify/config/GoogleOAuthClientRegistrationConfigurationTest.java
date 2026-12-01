package com.academic.studentdetailsmodify.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

class GoogleOAuthClientRegistrationConfigurationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void buildsGoogleRegistrationFromWebClientJson() throws IOException {
        Path file = temporaryDirectory.resolve("client.json");
        Files.writeString(file, """
                {"web":{"client_id":"test-client","client_secret":"test-secret"}}
                """);

        GoogleOAuthClientRegistrationConfiguration configuration =
                new GoogleOAuthClientRegistrationConfiguration();
        ClientRegistrationRepository repository = configuration.clientRegistrationRepository(
                file.toString(), "http://localhost:5173/login/oauth2/code/google");
        ClientRegistration registration = repository.findByRegistrationId("google");

        assertEquals("test-client", registration.getClientId());
        assertEquals("test-secret", registration.getClientSecret());
        assertEquals("http://localhost:5173/login/oauth2/code/google", registration.getRedirectUri());
        assertTrue(registration.getScopes().containsAll(Set.of("openid", "profile", "email")));
    }

    @Test
    void rejectsCredentialsJsonWithoutClientSecret() throws IOException {
        Path file = temporaryDirectory.resolve("client.json");
        Files.writeString(file, """
                {"web":{"client_id":"test-client"}}
                """);

        GoogleOAuthClientRegistrationConfiguration configuration =
                new GoogleOAuthClientRegistrationConfiguration();

        assertThrows(IllegalStateException.class, () -> configuration.readCredentials(file));
    }
}
