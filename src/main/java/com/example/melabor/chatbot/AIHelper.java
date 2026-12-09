package com.example.melabor.chatbot;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.AIServiceException;
import com.example.melabor.library.InvestmentRepository;
import com.example.melabor.model.Investment;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * The single AI entry point. It reads the key from data/config.txt (or the
 * GOOGLE_STUDIO_API_KEY environment variable), calls Google AI Studio with
 * HttpURLConnection, and parses the JSON reply with indexOf/substring so the
 * project needs no JSON library. Every failure becomes AIServiceException.
 */
@Component
public class AIHelper {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";

    private final InvestmentRepository repository;
    private final DataInitializer data;

    public AIHelper(InvestmentRepository repository, DataInitializer data) {
        this.repository = repository;
        this.data = data;
    }

    public String ask(String userMessage) {
        String apiKey = readApiKey();
        String prompt = buildPrompt(userMessage);
        String payload = "{\"contents\":[{\"parts\":[{\"text\":\"" + jsonEscape(prompt) + "\"}]}],"
                + "\"generationConfig\":{\"temperature\":0.4,\"maxOutputTokens\":450}}";

        HttpURLConnection connection = null;
        try {
            URI uri = URI.create(ENDPOINT + URLEncoder.encode(apiKey, StandardCharsets.UTF_8));
            connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(30_000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");

            try (OutputStream output = connection.getOutputStream()) {
                output.write(payload.getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            String body = readBody(stream);
            if (status < 200 || status >= 300) {
                throw new AIServiceException("AI service returned HTTP " + status + ": " + shorten(body));
            }
            String reply = extractText(body);
            if (reply.isBlank()) {
                throw new AIServiceException("AI service returned an empty reply");
            }
            return reply;
        } catch (AIServiceException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new AIServiceException("Could not reach the AI service", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readApiKey() {
        String environmentKey = System.getenv("GOOGLE_STUDIO_API_KEY");
        if (environmentKey != null && !environmentKey.isBlank()) {
            return environmentKey.trim();
        }
        Path config = data.path("config.txt");
        if (!Files.exists(config)) {
            throw new AIServiceException("data/config.txt is missing");
        }
        String key = "";
        try (BufferedReader reader = Files.newBufferedReader(config)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("GOOGLE_STUDIO_API_KEY=")) {
                    key = trimmed.substring("GOOGLE_STUDIO_API_KEY=".length()).trim();
                    break;
                }
            }
        } catch (IOException e) {
            throw new AIServiceException("Could not read data/config.txt", e);
        }
        if (key.isEmpty() || key.equalsIgnoreCase("your-key-here") || key.startsWith("your-")) {
            throw new AIServiceException("No Google AI Studio key is configured");
        }
        return key;
    }

    private String buildPrompt(String userMessage) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are Melaboss, an educational assistant for Malaysian students learning about investments.\n");
        prompt.append("Only name products that appear in the library below. Keep the answer under 180 words. ");
        prompt.append("Use plain language, state that this is education and not licensed financial advice, ");
        prompt.append("and never promise a return.\n\nInvestment library:\n");
        Investment[] investments = repository.findAll();
        for (int i = 0; i < investments.length; i++) {
            Investment investment = investments[i];
            prompt.append("- ").append(investment.getName())
                    .append(" (").append(investment.getGroup())
                    .append(", ").append(investment.getPlatform()).append("): ")
                    .append(join(investment.getReturns(), " / "))
                    .append("; risk ").append(investment.getRiskMin())
                    .append("-").append(investment.getRiskMax()).append("/5; ")
                    .append("minimum ").append(investment.getStartFrom()).append(".\n");
        }
        prompt.append("\nStudent question: ").append(userMessage);
        return prompt.toString();
    }

    private String readBody(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new java.io.InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line).append('\n');
            }
        }
        return body.toString();
    }

    private String extractText(String json) {
        int from = 0;
        while (true) {
            int key = json.indexOf("\"text\"", from);
            if (key < 0) {
                break;
            }
            int colon = json.indexOf(':', key + 6);
            if (colon < 0) {
                break;
            }
            int quote = json.indexOf('"', colon + 1);
            if (quote < 0) {
                break;
            }

            StringBuilder text = new StringBuilder();
            boolean closed = false;
            for (int i = quote + 1; i < json.length(); i++) {
                char current = json.charAt(i);
                if (current == '\\') {
                    i++;
                    if (i >= json.length()) {
                        break;
                    }
                    char escaped = json.charAt(i);
                    if (escaped == 'n') {
                        text.append('\n');
                    } else if (escaped == 't') {
                        text.append('\t');
                    } else if (escaped == 'r') {
                        text.append('\r');
                    } else if (escaped == '"') {
                        text.append('"');
                    } else if (escaped == '\\') {
                        text.append('\\');
                    } else if (escaped == '/') {
                        text.append('/');
                    } else if (escaped == 'u' && i + 4 < json.length()) {
                        String hex = json.substring(i + 1, i + 5);
                        try {
                            text.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException ignored) {
                            text.append("\\u").append(hex);
                        }
                        i += 4;
                    } else {
                        text.append(escaped);
                    }
                } else if (current == '"') {
                    closed = true;
                    break;
                } else {
                    text.append(current);
                }
            }
            if (closed && !text.toString().isBlank()) {
                return text.toString().trim();
            }
            from = quote + 1;
        }
        throw new AIServiceException("AI reply did not contain readable text");
    }

    private String jsonEscape(String value) {
        StringBuilder escaped = new StringBuilder(value.length() + 32);
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current == '"') {
                escaped.append("\\\"");
            } else if (current == '\\') {
                escaped.append("\\\\");
            } else if (current == '\n') {
                escaped.append("\\n");
            } else if (current == '\r') {
                escaped.append("\\r");
            } else if (current == '\t') {
                escaped.append("\\t");
            } else if (current < 0x20) {
                escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) current));
            } else {
                escaped.append(current);
            }
        }
        return escaped.toString();
    }

    private String join(String[] parts, String separator) {
        if (parts == null || parts.length == 0) {
            return "-";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                text.append(separator);
            }
            text.append(parts[i]);
        }
        return text.toString();
    }

    private String shorten(String body) {
        String singleLine = body.replace('\n', ' ').replace('\r', ' ').trim();
        return singleLine.length() > 300 ? singleLine.substring(0, 300) : singleLine;
    }
}
