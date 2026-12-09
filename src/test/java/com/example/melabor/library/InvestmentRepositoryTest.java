package com.example.melabor.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.InvestmentNotFoundException;
import com.example.melabor.model.Investment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InvestmentRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsSeedDataAndKeepsGoingAfterOneBadRow() throws Exception {
        DataInitializer data = new DataInitializer(tempDir.toString());
        Files.writeString(data.path("investments.txt"),
                "broken|ROW|only|four\n", StandardOpenOption.APPEND);

        InvestmentRepository repository = new InvestmentRepository(data);
        repository.load();

        assertTrue(repository.count() >= 10);
        Investment asb = repository.findById("ASB");
        assertEquals("FIXED_UNIT", asb.returnType());
        assertEquals(2, asb.estimateOneYear(1000).length);
        assertTrue(asb.estimateOneYear(1000)[1] > asb.estimateOneYear(1000)[0]);
        assertEquals(0, repository.findById("bitcoin").estimateOneYear(1000).length);
        assertEquals(2, repository.filter("gold").length);
        assertThrows(InvestmentNotFoundException.class, () -> repository.findById("missing-id"));
    }
}
