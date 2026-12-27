package id.ac.ui.cs.advprog.kebun.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AuthClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final AuthClient authClient = new AuthClient(builder, "http://auth", "secret");

    @Test
    void returnsIdWhenRoleMatches() {
        server.expect(requestTo("http://auth/internal/users/7/identity"))
                .andExpect(header("X-Internal-Service-Token", "secret"))
                .andRespond(withSuccess("""
                        {"id": 7, "email": "budi@mysawit.id", "nama": "Budi", "role": "MANDOR"}
                        """, MediaType.APPLICATION_JSON));

        assertEquals("7", authClient.requireMandor(" 7 "));
    }

    @Test
    void rejectsWrongRole() {
        server.expect(requestTo("http://auth/internal/users/7/identity"))
                .andRespond(withSuccess("{\"id\": 7, \"nama\": \"Budi\", \"role\": \"MANDOR\"}", MediaType.APPLICATION_JSON));

        assertThrows(IllegalArgumentException.class, () -> authClient.requireSupir("7"));
    }

    @Test
    void rejectsUnknownUser() {
        server.expect(requestTo("http://auth/internal/users/99/identity")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(IllegalArgumentException.class, () -> authClient.requireMandor("99"));
    }

    @Test
    void rejectsIdsThatAreNotNumbersWithoutCallingAuth() {
        assertThrows(IllegalArgumentException.class, () -> authClient.requireMandor("abc"));
        assertThrows(IllegalArgumentException.class, () -> authClient.requireMandor(null));
        server.verify();
    }

    @Test
    void authFailureIsNotReportedAsUnknownUser() {
        server.expect(requestTo("http://auth/internal/users/7/identity"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(RestClientException.class, () -> authClient.requireMandor("7"));
    }
}
