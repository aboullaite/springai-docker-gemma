package aboullaite.me.service;

import java.util.List;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

import aboullaite.me.domain.Ticket;

public final class PromptTemplates {

    private PromptTemplates() {
    }

    public static Prompt replyPrompt(Ticket ticket) {
        Message system = new SystemMessage("You are a professional customer support assistant. Reply with a warm, concise tone. Always acknowledge the customer's concern, reference the provided order id, set clear expectations, and never promise anything that cannot be guaranteed.");

        String userMessage = String.format("Customer name: %s%nOrder id: %s%nTicket subject: %s%nCustomer message: %s%n%nDraft a short email-style response with greeting and closing.",
                ticket.customerName(),
                ticket.orderId(),
                ticket.subject(),
                ticket.message());

        Message user = new UserMessage(userMessage);

        return new Prompt(List.of(system, user));
    }
}
