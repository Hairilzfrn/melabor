package com.example.melabor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.data-dir=target/test-data")
class ApiIntegrationTest {

    @LocalServerPort
    private int port;

    private RestClient client;

    @BeforeEach
    void setUp() {
        client = RestClient.create("http://localhost:" + port);
    }

    @Test
    void libraryAndEstimateEndpointsWork() {
        String investments = client.get().uri("/api/investments?filter=all")
                .retrieve().body(String.class);
        assertTrue(investments.contains("asb"));
        assertTrue(investments.contains("returnType"));

        String estimate = client.get().uri("/api/investments/asb/estimate?amount=1000")
                .retrieve().body(String.class);
        assertTrue(estimate.contains("\"canEstimate\":true"));
        assertTrue(estimate.contains("low"));
    }

    @Test
    void roiCompareAndSuggestionEndpointsWork() {
        String roi = client.get().uri("/api/roi?id=asb&monthly=200&months=12")
                .retrieve().body(String.class);
        assertTrue(roi.contains("conservative"));
        assertTrue(roi.contains("best"));

        String customRoi = client.get()
                .uri("/api/roi?id=asb&months=24&contributions=100,0,0,0,0,0,0,0,0,0,0,0")
                .retrieve().body(String.class);
        assertTrue(customRoi.contains("\"invested\""));

        String compare = client.get().uri("/api/compare?ids=asb,maybank-miga-i")
                .retrieve().body(String.class);
        assertTrue(compare.contains("Amanah Saham Bumiputera"));
        assertTrue(compare.contains("Maybank MIGA-i"));
        assertTrue(compare.contains("winnerIndex"));

        String suggestion = client.post().uri("/api/suggestions")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"amount\":1000,\"answers\":[1,1,1,1,1,1]}")
                .retrieve().body(String.class);
        assertTrue(suggestion.contains("CONSERVATIVE"));
        assertTrue(suggestion.contains("Risk-free cash"));
        assertTrue(suggestion.contains("Gold"));

        String history = client.get().uri("/api/suggestions/history")
                .retrieve().body(String.class);
        assertTrue(history.contains("CONSERVATIVE"));
    }

    @Test
    void compareRejectsMoreThanThreeInvestments() {
        RestClientResponseException exception = assertThrows(
                RestClientResponseException.class,
                () -> client.get().uri("/api/compare?ids=asb,asm,maybank-fd,bitcoin")
                        .retrieve().body(String.class));
        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void chatReturnsAFallbackWhenNoKeyIsConfigured() {
        String chat = client.post().uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"message\":\"What is ASB?\"}")
                .retrieve().body(String.class);
        assertTrue(chat.contains("\"fallback\":true"));
        assertTrue(chat.toLowerCase().contains("educational"));
    }

    @Test
    void htmlPagesAreServed() {
        String home = client.get().uri("/").retrieve().body(String.class);
        assertTrue(home.contains("Investing, explained"));

        String libraryPage = client.get().uri("/library").retrieve().body(String.class);
        assertTrue(libraryPage.contains("Investment library"));

        String roiPage = client.get().uri("/roi").retrieve().body(String.class);
        assertTrue(roiPage.contains("Project your returns"));

        String comparePage = client.get().uri("/compare").retrieve().body(String.class);
        assertTrue(comparePage.contains("Compare investments"));

        String recommendPage = client.get().uri("/recommend").retrieve().body(String.class);
        assertTrue(recommendPage.contains("A split that fits your risk"));

        String chatbotPage = client.get().uri("/chatbot").retrieve().body(String.class);
        assertTrue(chatbotPage.contains("Ask Melaboss"));
    }

    @Test
    void unknownInvestmentReturns404() {
        RestClientResponseException exception = assertThrows(
                RestClientResponseException.class,
                () -> client.get().uri("/api/investments/not-a-real-id").retrieve().body(String.class));
        assertEquals(404, exception.getStatusCode().value());
    }
}
