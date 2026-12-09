package com.example.melabor.model;

/**
 * Shared data for every investment in the library. Each concrete type decides
 * how a one-year estimate is produced, which keeps the maths next to the data
 * it describes while the API can treat every row the same way.
 */

public abstract class Investment {

    private String id;
    private String name;
    private String group;
    private String platform;
    private String shariahType;
    private String shariahStatus;
    private String startFrom;
    private String[] minimumEntry = new String[0];
    private String[] returns = new String[0];
    private double returnLow;
    private double returnHigh;
    private int riskMin;
    private int riskMax;
    private String riskSummary;
    private String liquidity;
    private String whoCanJoin;
    private String[] eligibility = new String[0];
    private double minAmount;
    private double maxAmount;

    public abstract double[] estimateOneYear(double amount);

    public abstract String returnType();

    public String getReturnType() {
        return returnType();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getShariahType() {
        return shariahType;
    }

    public void setShariahType(String shariahType) {
        this.shariahType = shariahType;
    }

    public String getShariahStatus() {
        return shariahStatus;
    }

    public void setShariahStatus(String shariahStatus) {
        this.shariahStatus = shariahStatus;
    }

    public String getStartFrom() {
        return startFrom;
    }

    public void setStartFrom(String startFrom) {
        this.startFrom = startFrom;
    }

    public String[] getMinimumEntry() {
        return minimumEntry;
    }

    public void setMinimumEntry(String[] minimumEntry) {
        this.minimumEntry = minimumEntry == null ? new String[0] : minimumEntry;
    }

    public String[] getReturns() {
        return returns;
    }

    public void setReturns(String[] returns) {
        this.returns = returns == null ? new String[0] : returns;
    }

    public double getReturnLow() {
        return returnLow;
    }

    public void setReturnLow(double returnLow) {
        this.returnLow = returnLow;
    }

    public double getReturnHigh() {
        return returnHigh;
    }

    public void setReturnHigh(double returnHigh) {
        this.returnHigh = returnHigh;
    }

    public int getRiskMin() {
        return riskMin;
    }

    public void setRiskMin(int riskMin) {
        this.riskMin = riskMin;
    }

    public int getRiskMax() {
        return riskMax;
    }

    public void setRiskMax(int riskMax) {
        this.riskMax = riskMax;
    }

    public String getRiskSummary() {
        return riskSummary;
    }

    public void setRiskSummary(String riskSummary) {
        this.riskSummary = riskSummary;
    }

    public String getLiquidity() {
        return liquidity;
    }

    public void setLiquidity(String liquidity) {
        this.liquidity = liquidity;
    }

    public String getWhoCanJoin() {
        return whoCanJoin;
    }

    public void setWhoCanJoin(String whoCanJoin) {
        this.whoCanJoin = whoCanJoin;
    }

    public String[] getEligibility() {
        return eligibility;
    }

    public void setEligibility(String[] eligibility) {
        this.eligibility = eligibility == null ? new String[0] : eligibility;
    }

    public double getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(double minAmount) {
        this.minAmount = minAmount;
    }

    public double getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(double maxAmount) {
        this.maxAmount = maxAmount;
    }
}
