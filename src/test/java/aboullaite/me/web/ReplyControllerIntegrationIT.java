package aboullaite.me.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockserver.client.MockServerClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MockServerContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import aboullaite.me.domain.DraftReply;
import aboullaite.me.domain.Ticket;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ReplyControllerIntegrationIT {

    private static final DockerImageName MOCKSERVER_IMAGE =
        DockerImageName.parse("mockserver/mockserver:5.15.0");

    @Container
    static final MockServerContainer MOCK_SERVER =
        new MockServerContainer(MOCKSERVER_IMAGE);

    @Autowired
    private TestRestTemplate restTemplate;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.openai.base-url", () -> MOCK_SERVER.getEndpoint() + "/v1");
        registry.add("spring.ai.openai.api-key", () -> "test-key");
        registry.add("spring.ai.openai.chat.options.model", () -> "test-model");
    }

    @BeforeAll
    static void stubModelRunner() {
        MockServerClient client = new MockServerClient(MOCK_SERVER.getHost(), MOCK_SERVER.getServerPort());
        client.when(request().withMethod("POST").withPath("/v1/chat/completions"))
                .respond(response()
                        .withStatusCode(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": "chatcmpl-test",
                                  "object": "chat.completion",
                                  "choices": [
                                    {
                                      "index": 0,
                                      "message": {
                                        "role": "assistant",
                                        "content": "Hi Sara, we can help with your exchange."
                                      },
                                      "finish_reason": "stop"
                                    }
                                  ],
                                  "created": 1700000000,
                                  "model": "test-model"
                                }
                                """));
    }

    @Test
    void draftsReplyEndToEnd() {
        Ticket ticket = new Ticket("Sara Lindgren", "SE-48271", "Wrong size received",
                "I ordered size M but got size S. How do I exchange?");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Ticket> entity = new HttpEntity<>(ticket, headers);

        ResponseEntity<DraftReply> response = restTemplate.postForEntity("/ai/draft-reply", entity, DraftReply.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().subject()).isEqualTo("Re: Wrong size received");
        assertThat(response.getBody().body()).contains("Hi Sara");
    }
}
