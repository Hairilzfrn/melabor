package com.example.melabor.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Owns the data directory. Files are seeded once from the classpath so a packaged
 * jar still starts with usable data, then every feature reads and writes the
 * plain-text files in app.data-dir.
 */
@Component
public class DataInitializer {

    private static final String CONFIG_TEMPLATE =
            "# Get a free key from Google AI Studio, then paste it after the equals sign.\n"
            + "# The chatbot works without a key by showing a clear offline fallback reply.\n"
            + "GOOGLE_STUDIO_API_KEY=\n";

    private static final String HISTORY_HEADER =
            "# timestamp|amount|profile|score|riskFreeAmt|asbAmt|goldAmt\n";

    private static final String AI_LOG_HEADER = "# timestamp|userMessage|aiReply\n";

    private final Path dataDir;

    public DataInitializer(@Value("${app.data-dir:data}") String dataDir) {
        this.dataDir = Paths.get(dataDir).toAbsolutePath().normalize();
        initialize();
    }

    public Path path(String fileName) {
        return dataDir.resolve(fileName);
    }

    public Path getDataDir() {
        return dataDir;
    }

    private void initialize() {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create data directory " + dataDir, e);
        }
        copySeed("investments.txt");
        copySeed("allocation-config.txt");
        createText("config.txt", CONFIG_TEMPLATE);
        createText("saved.txt", "");
        createText("suggestion_history.txt", HISTORY_HEADER);
        createText("ai_log.txt", AI_LOG_HEADER);
    }

    private void copySeed(String fileName) {
        Path target = path(fileName);
        if (Files.exists(target)) {
            return;
        }
        try (InputStream input = getClass().getResourceAsStream("/seed/" + fileName)) {
            if (input == null) {
                throw new IllegalStateException("Missing bundled seed /seed/" + fileName);
            }
            Files.copy(input, target);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot seed " + target, e);
        }
    }

    private void createText(String fileName, String content) {
        Path target = path(fileName);
        if (Files.exists(target)) {
            return;
        }
        try {
            Files.writeString(target, content);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create " + target, e);
        }
    }
}
