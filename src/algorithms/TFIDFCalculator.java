package algorithms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TF-IDF (Term Frequency - Inverse Document Frequency) Calculator.
 * 
 * Calculates the relevance of a resume based on global and local word
 * frequencies relative to a set of job description keywords.
 * 
 * TF(t, d)  = (count of t in d) / (total words in d)
 * IDF(t, D) = log(|D| / (1 + number of documents containing t))
 * TF-IDF    = TF × IDF
 * 
 * Time Complexity: O(n × k) where n = number of documents, k = number of keywords.
 */
public class TFIDFCalculator {

    private final List<String> traceLogs;

    public TFIDFCalculator() {
        this.traceLogs = new ArrayList<>();
    }

    /**
     * Computes the Term Frequency of a word in a document.
     *
     * @param word     The keyword to compute TF for.
     * @param document The document text.
     * @return The TF value.
     */
    public double computeTF(String word, String document) {
        String[] words = tokenize(document);
        if (words.length == 0) return 0.0;

        String lowerWord = word.toLowerCase();
        int count = 0;

        for (String w : words) {
            if (w.equals(lowerWord)) {
                count++;
            }
        }

        double tf = (double) count / words.length;
        return tf;
    }

    /**
     * Computes the Inverse Document Frequency of a word across all documents.
     *
     * @param word      The keyword to compute IDF for.
     * @param documents The list of all document texts.
     * @return The IDF value.
     */
    public double computeIDF(String word, List<String> documents) {
        String lowerWord = word.toLowerCase();
        int docsContaining = 0;

        for (String doc : documents) {
            String[] words = tokenize(doc);
            for (String w : words) {
                if (w.equals(lowerWord)) {
                    docsContaining++;
                    break;
                }
            }
        }

        // Smoothed IDF: log((N + 1) / (1 + docsContaining)) + 1
        double idf = Math.log((double) (documents.size() + 1) / (1 + docsContaining)) + 1.0;
        return idf;
    }

    /**
     * Computes TF-IDF scores for all keywords in a single document.
     *
     * @param keywords     The list of JD keywords.
     * @param document     The resume text.
     * @param allDocuments All resume texts (for IDF calculation).
     * @param candidateName The candidate's name (for logging).
     * @return A map of keyword → TF-IDF score.
     */
    public Map<String, Double> computeTFIDF(List<String> keywords, String document, 
                                             List<String> allDocuments, String candidateName) {
        Map<String, Double> scores = new LinkedHashMap<>();

        traceLogs.add("[TF-IDF] ─── Computing scores for: " + candidateName + " ───");
        traceLogs.add("[TF-IDF]   Document length: " + tokenize(document).length + " words");
        traceLogs.add("[TF-IDF]   Corpus size: " + allDocuments.size() + " documents");
        traceLogs.add("[TF-IDF]   Keywords to evaluate: " + keywords.size());
        traceLogs.add("");

        for (String keyword : keywords) {
            double tf = computeTF(keyword, document);
            double idf = computeIDF(keyword, allDocuments);
            double tfidf = tf * idf;

            scores.put(keyword, tfidf);

            traceLogs.add(String.format("[TF-IDF]   %-20s → TF=%.4f  IDF=%.4f  TF-IDF=%.6f", 
                    keyword, tf, idf, tfidf));
        }

        double totalScore = scores.values().stream().mapToDouble(Double::doubleValue).sum();
        traceLogs.add("");
        traceLogs.add(String.format("[TF-IDF]   ★ Total TF-IDF score for %s: %.6f", candidateName, totalScore));
        traceLogs.add("");

        return scores;
    }

    /**
     * Computes the aggregate TF-IDF score (sum of all keyword scores).
     */
    public double computeAggregateScore(Map<String, Double> tfidfScores) {
        return tfidfScores.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    /**
     * Returns the trace logs.
     */
    public List<String> getTraceLogs() {
        return new ArrayList<>(traceLogs);
    }

    /**
     * Clears accumulated trace logs.
     */
    public void clearLogs() {
        traceLogs.clear();
    }

    // ──────── Private Helpers ────────

    /**
     * Tokenizes a text into lowercase words, removing non-alphanumeric characters.
     */
    private String[] tokenize(String text) {
        if (text == null || text.isEmpty()) return new String[0];
        return text.toLowerCase()
                   .replaceAll("[^a-z0-9\\s]", " ")
                   .trim()
                   .split("\\s+");
    }
}
