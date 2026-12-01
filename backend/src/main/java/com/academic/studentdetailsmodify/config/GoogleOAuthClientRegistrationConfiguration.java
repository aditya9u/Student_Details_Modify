package com.academic.studentdetailsmodify.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

@Configuration
@Profile("!test")
class GoogleOAuthClientRegistrationConfiguration {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.auth.google-credentials-file}") String credentialsFile,
            @Value("${app.auth.google-redirect-uri}") String redirectUri) {
        Credentials credentials = readCredentials(resolveCredentialsFile(credentialsFile));
        ClientRegistration registration = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(credentials.clientId())
                .clientSecret(credentials.clientSecret())
                .redirectUri(redirectUri)
                .scope("openid", "profile", "email")
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    private Path resolveCredentialsFile(String configuredPath) {
        Path path = Path.of(configuredPath);
        if (path.isAbsolute()) {
            return requireFile(path);
        }

        Path directory = Path.of("").toAbsolutePath().normalize();
        while (directory != null) {
            Path candidate = directory.resolve(path).normalize();
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            directory = directory.getParent();
        }
        throw new IllegalStateException(
                "Google OAuth credentials file was not found. Set GOOGLE_OAUTH_CREDENTIALS_FILE to its path.");
    }

    private Path requireFile(Path path) {
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException(
                    "Google OAuth credentials file was not found. Set GOOGLE_OAUTH_CREDENTIALS_FILE to its path.");
        }
        return path;
    }

    Credentials readCredentials(Path path) {
        JsonNode webCredentials;
        try {
            webCredentials = objectMapper.readTree(Files.readString(path)).path("web");
        } catch (IOException | JacksonException exception) {
            throw new IllegalStateException("Unable to read Google OAuth credentials file at " + path + ".", exception);
        }
        String clientId = webCredentials.path("client_id").asText();
        String clientSecret = webCredentials.path("client_secret").asText();
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException(
                    "Google OAuth credentials file must contain web.client_id and web.client_secret.");
        }
        return new Credentials(clientId, clientSecret);
    }

    record Credentials(String clientId, String clientSecret) {
    }
}
