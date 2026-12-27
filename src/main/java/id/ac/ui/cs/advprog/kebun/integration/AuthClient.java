package id.ac.ui.cs.advprog.kebun.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class AuthClient {

    private final RestClient restClient;

    public AuthClient(RestClient.Builder builder,
                      @Value("${mysawit.services.auth.base-url}") String baseUrl,
                      @Value("${mysawit.security.internal-api-token}") String internalToken) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Service-Token", internalToken)
                .build();
    }

    public String requireMandor(String id) {
        return requireUser(id, "MANDOR");
    }

    public String requireSupir(String id) {
        return requireUser(id, "SUPIR");
    }

    public Optional<User> findUser(String id) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/internal/users/{id}/identity", id)
                    .retrieve()
                    .body(User.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    private String requireUser(String id, String role) {
        if (id == null || !id.trim().matches("\\d+")) {
            throw new IllegalArgumentException(role + " ID must be a valid numeric user ID");
        }
        User user = findUser(id.trim())
                .orElseThrow(() -> new IllegalArgumentException(role + " user not found: " + id));
        if (!role.equalsIgnoreCase(user.role())) {
            throw new IllegalArgumentException("User " + user.id() + " must have role " + role);
        }
        return String.valueOf(user.id());
    }

    public record User(Long id, String nama, String role) {
    }
}
