package aboullaite.me.web;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.BDDMockito;
import org.mockito.Mockito;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReplyController.class)
class ReplyControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatClient.Builder chatClientBuilder;

    private ChatClient chatClient;

    @BeforeEach
    void setUp() {
        this.chatClient = Mockito.mock(ChatClient.class, Mockito.withSettings().defaultAnswer(Answers.RETURNS_DEEP_STUBS));
        BDDMockito.given(chatClientBuilder.build()).willReturn(chatClient);
    }

    @Test
    void draftsReplySuccessfully() throws Exception {
        BDDMockito.given(chatClient.prompt().messages(any(Message[].class)).call().content())
                .willReturn("Thanks for letting us know. We'll help arrange the right size.");

        String payload = """
                {
                  "customerName": "Sara Lindgren",
                  "orderId": "SE-48271",
                  "subject": "Wrong size received",
                  "message": "I ordered size M but got size S. How do I exchange?"
                }
                """;

        mockMvc.perform(post("/ai/draft-reply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("Re: Wrong size received"))
                .andExpect(jsonPath("$.body").value("Thanks for letting us know. We'll help arrange the right size."));
    }
}
