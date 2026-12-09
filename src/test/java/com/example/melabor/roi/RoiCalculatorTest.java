package com.example.melabor.roi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.melabor.model.RateBasedInvestment;
import org.junit.jupiter.api.Test;

class RoiCalculatorTest {

    @Test
    void projectsThreeOrderedSeriesIncludingMonthZero() {
        RateBasedInvestment investment = new RateBasedInvestment();
        investment.setId("test-rate");
        investment.setName("Test rate");
        investment.setReturnLow(5.0);
        investment.setReturnHigh(6.0);

        RoiProjection projection = new RoiCalculator().project(investment, 200, 12);

        assertEquals(13, projection.best().length);
        assertEquals(0.0, projection.best()[0], 0.001);
        assertEquals(2400.0, projection.invested()[12], 0.01);
        assertTrue(projection.best()[12] > projection.average()[12]);
        assertTrue(projection.average()[12] > projection.conservative()[12]);
        assertTrue(projection.conservative()[12] > projection.invested()[12]);
    }

    @Test
    void customPlanRepeatsCyclicallyForLongerHorizons() {
        RateBasedInvestment investment = new RateBasedInvestment();
        investment.setId("test-rate");
        investment.setName("Test rate");
        investment.setReturnLow(5.0);
        investment.setReturnHigh(6.0);

        double[] plan = new double[12];
        plan[0] = 100;

        RoiProjection projection = new RoiCalculator().project(investment, plan, 24);

        assertEquals(200.0, projection.invested()[24], 0.01);
        assertEquals(100.0, projection.invested()[12], 0.01);
        assertEquals(100.0, projection.invested()[11], 0.01);
    }

    @Test
    void rejectsAMalformedPlan() {
        RateBasedInvestment investment = new RateBasedInvestment();
        assertThrows(IllegalArgumentException.class,
                () -> new RoiCalculator().project(investment, new double[11], 12));
    }
}
