package id.ac.ui.cs.advprog.kebun.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HasilPanenClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final HasilPanenClient client = new HasilPanenClient(builder, "http://hasil-panen");

    @Test
    void sendsAssignment() {
        server.expect(requestTo("http://hasil-panen/api/integration/mandor-assigned"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"kebunCode\": \"KB001\", \"mandorId\": \"7\"}"))
                .andRespond(withSuccess());

        client.onMandorAssigned(new MandorAssignedEvent("KB001", "7"));

        server.verify();
    }

    @Test
    void failureDoesNotBreakTheAssignment() {
        server.expect(requestTo("http://hasil-panen/api/integration/mandor-assigned")).andRespond(withServerError());

        assertDoesNotThrow(() -> client.onMandorAssigned(new MandorAssignedEvent("KB001", "7")));
    }
}
