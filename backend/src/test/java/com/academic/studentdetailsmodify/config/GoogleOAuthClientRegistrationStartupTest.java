package com.academic.studentdetailsmodify.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class GoogleOAuthClientRegistrationStartupTest {

    @Autowired
    private ClientRegistrationRepository clientRegistrationRepository;

    @DynamicPropertySource
    static void configureGoogleCredentials(DynamicPropertyRegistry registry) {
        Path credentialsFile = Path.of("target", "test-classes", "google-oauth-test.json").toAbsolutePath();
        registry.add("app.auth.google-credentials-file", credentialsFile::toString);
    }

    @Test
    void startsWithGoogleRegistrationLoadedFromJson() {
        assertEquals(
                "test-client",
                clientRegistrationRepository.findByRegistrationId("google").getClientId());
    }
}
