package com.example.melabor.model;

/** One row of data/allocation-config.txt: a risk profile and its percentage split. */
public class AllocationRule {

    private String profile;
    private int minScore;
    private int maxScore;
    private int riskFreePct;
    private int asbPct;
    private int tabungHajiPct;
    private int goldPct;

    public String getProfile() {
        return profile;
    }

    public void setProfile(String profile) {
        this.profile = profile;
    }

    public int getMinScore() {
        return minScore;
    }

    public void setMinScore(int minScore) {
        this.minScore = minScore;
    }

    public int getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(int maxScore) {
        this.maxScore = maxScore;
    }

    public int getRiskFreePct() {
        return riskFreePct;
    }

    public void setRiskFreePct(int riskFreePct) {
        this.riskFreePct = riskFreePct;
    }

    public int getAsbPct() {
        return asbPct;
    }

    public void setAsbPct(int asbPct) {
        this.asbPct = asbPct;
    }

    public int getTabungHajiPct() {
        return tabungHajiPct;
    }

    public void setTabungHajiPct(int tabungHajiPct) {
        this.tabungHajiPct = tabungHajiPct;
    }

    public int getGoldPct() {
        return goldPct;
    }

    public void setGoldPct(int goldPct) {
        this.goldPct = goldPct;
    }
}
