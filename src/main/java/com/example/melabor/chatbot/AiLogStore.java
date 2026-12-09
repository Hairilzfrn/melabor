package com.example.melabor.chatbot;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.InvestmentDataException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** Appends every reply actually shown to the student to data/ai_log.txt. */
@Component
public class AiLogStore {

    private final DataInitializer data;

    public AiLogStore(DataInitializer data) {
        this.data = data;
    }

    public synchronized void append(String userMessage, String reply) {
        Path file = data.path("ai_log.txt");
        String line = LocalDateTime.now().withNano(0)
                + "|" + safe(userMessage)
                + "|" + safe(reply);
        try {
            Files.writeString(file, line + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to append " + file, e);
        }
    }

    private String safe(String value) {
        if (value == null) {
            return "";
        }
        String singleLine = value.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
        return singleLine.length() > 4000 ? singleLine.substring(0, 4000) : singleLine;
    }
}
