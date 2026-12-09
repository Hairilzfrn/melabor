package com.example.melabor.model;

/** One scored answer in the six-question risk quiz. */
public class RiskAnswer {

    private int questionId;
    private int points;

    public RiskAnswer() {
    }

    public RiskAnswer(int questionId, int points) {
        this.questionId = questionId;
        this.points = points;
    }

    public int getQuestionId() {
        return questionId;
    }

    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }
}
