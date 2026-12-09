package com.example.melabor.chatbot;

import com.example.melabor.exception.AIServiceException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Feature 5 REST surface: a scoped chat with a clear offline fallback. */
@RestController("chatbotPage")
@RequestMapping("/api")
public class page {

    private static final String FALLBACK =
            "Melaboss is offline right now because the AI key is missing or the AI service "
            + "could not be reached. You can still use the Library, ROI, Compare and "
            + "Recommendation pages. This tool gives educational information only, not licensed "
            + "financial advice.";

    private final AIHelper aiHelper;
    private final AiLogStore logStore;

    public page(AIHelper aiHelper, AiLogStore logStore) {
        this.aiHelper = aiHelper;
        this.logStore = logStore;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String message = request.message() == null ? "" : request.message().trim();
        if (message.isEmpty()) {
            throw new IllegalArgumentException("message must not be empty");
        }
        if (message.length() > 1000) {
            throw new IllegalArgumentException("message must be 1000 characters or fewer");
        }
        try {
            String reply = aiHelper.ask(message);
            logStore.append(message, reply);
            return new ChatResponse(reply, false);
        } catch (AIServiceException e) {
            System.err.println("AI fallback: " + e.getMessage());
            logStore.append(message, FALLBACK);
            return new ChatResponse(FALLBACK, true);
        }
    }
}
