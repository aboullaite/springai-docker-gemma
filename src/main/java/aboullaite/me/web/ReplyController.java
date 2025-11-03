package aboullaite.me.web;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import aboullaite.me.domain.DraftReply;
import aboullaite.me.domain.Ticket;
import aboullaite.me.service.PromptTemplates;

@RestController
@RequestMapping(path = "/ai", produces = MediaType.APPLICATION_JSON_VALUE)
public class ReplyController {

    private final ChatClient.Builder chatClientBuilder;

    public ReplyController(ChatClient.Builder chatClientBuilder) {
        this.chatClientBuilder = chatClientBuilder;
    }

    @PostMapping(path = "/draft-reply", consumes = MediaType.APPLICATION_JSON_VALUE)
    public DraftReply draftReply(@RequestBody Ticket ticket) {
        Prompt prompt = PromptTemplates.replyPrompt(ticket);
        List<Message> messages = prompt.getInstructions();
        ChatClient chatClient = this.chatClientBuilder.build();
        String body = chatClient.prompt()
                .messages(messages.toArray(Message[]::new))
                .call()
                .content()
                .trim();

        return new DraftReply("Re: " + ticket.subject(), body);
    }
}
