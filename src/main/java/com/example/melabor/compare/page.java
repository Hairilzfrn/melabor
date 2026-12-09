package com.example.melabor.compare;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Feature 3 REST surface: side-by-side attributes for two or more ids. */
@RestController("comparePage")
@RequestMapping("/api")
public class page {

    private final ComparisonService comparisonService;

    public page(ComparisonService comparisonService) {
        this.comparisonService = comparisonService;
    }

    @GetMapping("/compare")
    public ComparisonResult compare(@RequestParam(defaultValue = "") String ids) {
        return comparisonService.compare(ids.split(","));
    }
}
