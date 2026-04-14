package model;

import java.util.Map;

/**
 * Encapsulates the full screening result for one candidate.
 */
public class ScreeningResult {

    private String candidateName;
    private double overallScore;
    private Map<String, Integer> kmpMatches;      // keyword → match count
    private Map<String, Double> tfidfScores;       // keyword → TF-IDF score
    private int rank;

    /**
     * Creates a new ScreeningResult.
     *
     * @param candidateName The candidate's name.
     * @param overallScore  The aggregate TF-IDF score.
     * @param kmpMatches    Map of keyword to number of KMP matches found.
     * @param tfidfScores   Map of keyword to individual TF-IDF score.
     */
    public ScreeningResult(String candidateName, double overallScore,
                           Map<String, Integer> kmpMatches,
                           Map<String, Double> tfidfScores) {
        this.candidateName = candidateName;
        this.overallScore = overallScore;
        this.kmpMatches = kmpMatches;
        this.tfidfScores = tfidfScores;
        this.rank = 0;
    }

    // ──────── Getters & Setters ────────

    public String getCandidateName() {
        return candidateName;
    }

    public double getOverallScore() {
        return overallScore;
    }

    public Map<String, Integer> getKmpMatches() {
        return kmpMatches;
    }

    public Map<String, Double> getTfidfScores() {
        return tfidfScores;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    @Override
    public String toString() {
        return "ScreeningResult{candidate='" + candidateName 
                + "', score=" + String.format("%.4f", overallScore)
                + ", rank=" + rank + "}";
    }
}
