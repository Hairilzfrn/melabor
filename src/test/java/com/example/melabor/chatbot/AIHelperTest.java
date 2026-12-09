package com.example.melabor.chatbot;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.AIServiceException;
import com.example.melabor.library.InvestmentRepository;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AIHelperTest {

    @TempDir
    Path tempDir;

    @Test
    void missingKeyThrowsTheMandatoryAiException() {
        DataInitializer data = new DataInitializer(tempDir.toString());
        InvestmentRepository repository = new InvestmentRepository(data);
        repository.load();
        AIHelper helper = new AIHelper(repository, data);

        AIServiceException exception = assertThrows(AIServiceException.class, () -> helper.ask("What is ASB?"));
        assertTrue(exception.getMessage().toLowerCase().contains("key"));
    }
}
