package com.example.melabor.library;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.InvestmentDataException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

/** Reads and writes data/saved.txt, one investment id per line. */
@Component
public class SavedStore {

    private final DataInitializer data;

    public SavedStore(DataInitializer data) {
        this.data = data;
    }

    public synchronized String[] readIds() {
        Path file = data.path("saved.txt");
        if (!Files.exists(file)) {
            return new String[0];
        }
        String[] ids = new String[16];
        int count = 0;
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String id = line.trim();
                if (id.isEmpty() || id.startsWith("#")) {
                    continue;
                }
                if (count == ids.length) {
                    String[] grown = new String[ids.length * 2];
                    System.arraycopy(ids, 0, grown, 0, count);
                    ids = grown;
                }
                ids[count++] = id;
            }
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to read " + file, e);
        }
        String[] result = new String[count];
        System.arraycopy(ids, 0, result, 0, count);
        return result;
    }

    public synchronized boolean isSaved(String id) {
        String[] ids = readIds();
        for (int i = 0; i < ids.length; i++) {
            if (ids[i].equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    public synchronized void save(String id) {
        if (isSaved(id)) {
            return;
        }
        String[] ids = readIds();
        String[] next = new String[ids.length + 1];
        System.arraycopy(ids, 0, next, 0, ids.length);
        next[ids.length] = id;
        write(next);
    }

    public synchronized void remove(String id) {
        String[] ids = readIds();
        int keep = 0;
        for (int i = 0; i < ids.length; i++) {
            if (!ids[i].equalsIgnoreCase(id)) {
                keep++;
            }
        }
        String[] next = new String[keep];
        int at = 0;
        for (int i = 0; i < ids.length; i++) {
            if (!ids[i].equalsIgnoreCase(id)) {
                next[at++] = ids[i];
            }
        }
        write(next);
    }

    public synchronized void clear() {
        write(new String[0]);
    }

    private void write(String[] ids) {
        Path file = data.path("saved.txt");
        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            for (int i = 0; i < ids.length; i++) {
                writer.write(ids[i]);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to write " + file, e);
        }
    }
}
