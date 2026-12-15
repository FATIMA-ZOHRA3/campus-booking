package edu.campus.booking.room;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class RoomsPageTest {

    @LocalServerPort
    private int port;

    @Test
    void homePageListsSeededRoomsWithNameAndKind() {
        RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();

        ResponseEntity<String> response = restClient.get()
                .uri("/")
                .retrieve()
                .toEntity(String.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        String body = response.getBody();
        assertThat(body).contains("Lecture Hall A101");
        assertThat(body).contains("Study Room B202");
        assertThat(body).contains("Staff Meeting Room C301");
        assertThat(body).contains("Standard Room");
        assertThat(body).contains("Restricted Room");
    }
}