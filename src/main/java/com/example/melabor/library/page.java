package com.example.melabor.library;

import com.example.melabor.model.Investment;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Feature 1 REST surface: the library, one-year estimates and saved ids. */
@RestController("libraryPage")
@RequestMapping("/api")
public class page {

    private final InvestmentRepository repository;
    private final SavedStore savedStore;

    public page(InvestmentRepository repository, SavedStore savedStore) {
        this.repository = repository;
        this.savedStore = savedStore;
    }

    @GetMapping("/investments")
    public Investment[] investments(@RequestParam(defaultValue = "all") String filter) {
        return repository.filter(filter);
    }

    @GetMapping("/investments/{id}")
    public Investment investment(@PathVariable String id) {
        return repository.findById(id);
    }

    @GetMapping("/investments/{id}/estimate")
    public EstimateResponse estimate(@PathVariable String id, @RequestParam double amount) {
        Investment investment = repository.findById(id);
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("amount must be greater than 0");
        }
        if (amount > 1_000_000_000) {
            throw new IllegalArgumentException("amount is too large");
        }
        double[] estimate = investment.estimateOneYear(amount);
        if (estimate.length == 0) {
            return new EstimateResponse(
                    investment.getId(), false, amount, 0, 0,
                    "This product has no promised return. Use the ROI projection for a range.");
        }
        return new EstimateResponse(
                investment.getId(), true, amount,
                round2(estimate[0]), round2(estimate[1]),
                "Estimated value after one year.");
    }

    @PostMapping("/investments/{id}/save")
    public SaveResponse save(@PathVariable String id) {
        Investment investment = repository.findById(id);
        savedStore.save(investment.getId());
        return new SaveResponse(investment.getId(), true);
    }

    @DeleteMapping("/investments/{id}/save")
    public SaveResponse unsave(@PathVariable String id) {
        Investment investment = repository.findById(id);
        savedStore.remove(investment.getId());
        return new SaveResponse(investment.getId(), false);
    }

    @GetMapping("/saved")
    public String[] saved() {
        return savedStore.readIds();
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
