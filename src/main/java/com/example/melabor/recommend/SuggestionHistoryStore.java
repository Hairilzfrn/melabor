package com.example.melabor.recommend;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.InvestmentDataException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Appends every saved suggestion to data/suggestion_history.txt. */
@Component
public class SuggestionHistoryStore {

    private static final String HEADER =
            "# timestamp|amount|profile|score|riskFreeAmt|asbAmt|goldAmt";

    private final DataInitializer data;

    public SuggestionHistoryStore(DataInitializer data) {
        this.data = data;
    }

    public synchronized void append(SuggestionRecord record) {
        Path file = data.path("suggestion_history.txt");
        String line = record.timestamp()
                + "|" + String.format(Locale.ROOT, "%.2f", record.amount())
                + "|" + safe(record.profile())
                + "|" + record.score()
                + "|" + record.riskFreeAmt()
                + "|" + record.asbAmt()
                + "|" + record.goldAmt();
        try {
            Files.writeString(file, line + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to append " + file, e);
        }
    }

    public synchronized SuggestionRecord[] readAll() {
        Path file = data.path("suggestion_history.txt");
        SuggestionRecord[] records = new SuggestionRecord[16];
        int count = 0;
        if (!Files.exists(file)) {
            return new SuggestionRecord[0];
        }
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                try {
                    SuggestionRecord record = parse(trimmed);
                    if (count == records.length) {
                        SuggestionRecord[] grown = new SuggestionRecord[records.length * 2];
                        System.arraycopy(records, 0, grown, 0, count);
                        records = grown;
                    }
                    records[count++] = record;
                } catch (RuntimeException e) {
                    System.err.println("Skipping suggestion_history.txt line " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to read " + file, e);
        }

        SuggestionRecord[] newestFirst = new SuggestionRecord[count];
        for (int i = 0; i < count; i++) {
            newestFirst[i] = records[count - 1 - i];
        }
        return newestFirst;
    }

    public synchronized void clear() {
        Path file = data.path("suggestion_history.txt");
        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write(HEADER);
            writer.newLine();
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to clear " + file, e);
        }
    }

    private SuggestionRecord parse(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7 && parts.length != 8) {
            throw new InvestmentDataException("expected 7 or 8 columns but found " + parts.length);
        }
        int goldIndex = parts.length == 8 ? 7 : 6;
        return new SuggestionRecord(
                parts[0].trim(),
                Double.parseDouble(parts[1].trim()),
                parts[2].trim(),
                Integer.parseInt(parts[3].trim()),
                Integer.parseInt(parts[4].trim()),
                Integer.parseInt(parts[5].trim()),
                Integer.parseInt(parts[goldIndex].trim()));
    }

    private String safe(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }
}
