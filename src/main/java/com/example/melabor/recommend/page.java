package com.example.melabor.recommend;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Feature 4 REST surface: suggestions, formula disclosure and history. */
@RestController("recommendPage")
@RequestMapping("/api")
public class page {

    private final SuggestionService suggestionService;
    private final SuggestionHistoryStore historyStore;

    public page(SuggestionService suggestionService, SuggestionHistoryStore historyStore) {
        this.suggestionService = suggestionService;
        this.historyStore = historyStore;
    }

    @PostMapping("/suggestions")
    public SuggestionResult create(@RequestBody SuggestionRequest request) {
        return suggestionService.suggest(request.amount(), request.answers());
    }

    @GetMapping("/suggestions/history")
    public SuggestionRecord[] history() {
        return historyStore.readAll();
    }

    @DeleteMapping("/suggestions/history")
    public ClearResponse clearHistory() {
        historyStore.clear();
        return new ClearResponse(true);
    }

    @GetMapping("/suggestions/config")
    public AllocationFormula config() {
        return suggestionService.formula();
    }

    public record ClearResponse(boolean cleared) {
    }
}
