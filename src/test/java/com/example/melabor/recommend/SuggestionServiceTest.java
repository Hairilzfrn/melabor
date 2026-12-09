package com.example.melabor.recommend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.melabor.data.DataInitializer;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SuggestionServiceTest {

    @TempDir
    Path tempDir;

    private SuggestionService service() {
        DataInitializer data = new DataInitializer(tempDir.toString());
        SuggestionHistoryStore history = new SuggestionHistoryStore(data);
        return new SuggestionService(new RiskScoringService(), history);
    }

    @Test
    void conservativeAnswersRoundToFiveAndAddUpToTheAmount() {
        SuggestionResult result = service().suggest(1000, new int[] {1, 1, 1, 1, 1, 1});

        assertEquals(6, result.score());
        assertEquals("CONSERVATIVE", result.profile());
        assertEquals(3, result.buckets().length);
        assertEquals("Risk-free cash", result.buckets()[0].name());
        assertEquals(700, result.buckets()[0].amount());
        assertEquals(250, result.buckets()[1].amount());
        assertEquals(50, result.buckets()[2].amount());

        int total = 0;
        for (int i = 0; i < result.buckets().length; i++) {
            total += result.buckets()[i].amount();
        }
        assertEquals(1000, total);
    }

    @Test
    void aggressiveAnswersUseTheAggressiveAnchorAndHistoryIsNewestFirst() {
        SuggestionService service = service();
        service.suggest(500, new int[] {1, 1, 1, 1, 1, 1});
        SuggestionResult result = service.suggest(500, new int[] {3, 3, 3, 3, 3, 3});

        assertEquals(18, result.score());
        assertEquals("AGGRESSIVE", result.profile());
        assertEquals(50, result.buckets()[0].amount());
        assertEquals(275, result.buckets()[1].amount());
        assertEquals(175, result.buckets()[2].amount());
        assertEquals(10, result.buckets()[0].pct());
        assertEquals(55, result.buckets()[1].pct());
        assertEquals(35, result.buckets()[2].pct());

        DataInitializer data = new DataInitializer(tempDir.toString());
        SuggestionRecord[] records = new SuggestionHistoryStore(data).readAll();
        assertEquals(2, records.length);
        assertEquals("AGGRESSIVE", records[0].profile());
        assertTrue(records[0].timestamp().compareTo(records[1].timestamp()) >= 0);
    }

    @Test
    void middleScoresInterpolateInsteadOfUsingAFixedBucket() {
        SuggestionResult result = service().suggest(1000, new int[] {2, 2, 2, 2, 2, 2});

        assertEquals(12, result.score());
        assertEquals("MODERATE", result.profile());
        assertEquals(40, result.buckets()[0].pct());
        assertEquals(40, result.buckets()[1].pct());
        assertEquals(20, result.buckets()[2].pct());
        assertEquals(400, result.buckets()[0].amount());
        assertEquals(400, result.buckets()[1].amount());
        assertEquals(200, result.buckets()[2].amount());
    }
}
