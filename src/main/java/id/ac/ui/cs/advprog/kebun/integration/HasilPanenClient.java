package id.ac.ui.cs.advprog.kebun.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HasilPanenClient {

    private static final Logger log = LoggerFactory.getLogger(HasilPanenClient.class);

    private final RestClient restClient;

    public HasilPanenClient(RestClient.Builder builder,
                            @Value("${mysawit.services.hasil-panen.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /**
     * Runs after commit, so Hasil Panen never hears about an assignment that was rolled back.
     * A failed call is only logged because the assignment itself is already saved.
     */
    @TransactionalEventListener
    public void onMandorAssigned(MandorAssignedEvent event) {
        try {
            restClient.post()
                    .uri("/api/integration/mandor-assigned")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(event)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Hasil Panen was not notified: kebun={}, mandor={}", event.kebunCode(), event.mandorId(), e);
        }
    }
}
