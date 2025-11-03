package aboullaite.me.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

import aboullaite.me.domain.Ticket;

class PromptTemplatesTest {

    @Test
    void replyPromptContainsGuardrailsAndTicketDetails() {
        Ticket ticket = new Ticket("Sara Lindgren", "SE-48271", "Wrong size received", "I ordered size M but got size S. How do I exchange?");

        Prompt prompt = PromptTemplates.replyPrompt(ticket);

        assertThat(prompt.getInstructions()).hasSize(2);

        Message system = prompt.getInstructions().get(0);
        assertThat(system).isInstanceOf(SystemMessage.class);
        assertThat(system.getContent())
                .contains("warm, concise tone")
                .contains("never promise anything that cannot be guaranteed");

        Message user = prompt.getInstructions().get(1);
        assertThat(user).isInstanceOf(UserMessage.class);
        String userContent = user.getContent();
        assertThat(userContent)
                .contains(ticket.customerName())
                .contains(ticket.orderId())
                .contains(ticket.subject())
                .contains(ticket.message())
                .contains("Draft a short email-style response");
    }
}
