package engine;

import algorithms.KMPMatcher;
import algorithms.MinHeap;
import algorithms.TFIDFCalculator;
import algorithms.Trie;
import model.Resume;
import model.ScreeningResult;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Core Screening Engine.
 * 
 * Orchestrates the full resume screening pipeline:
 * 1. Parse JD → extract keywords → insert into Trie
 * 2. For each resume, run KMP for every keyword
 * 3. Compute TF-IDF scores across all resumes
 * 4. Insert candidates into Min-Heap to extract top-K
 * 
 * Returns a ranked list of ScreeningResult objects.
 */
public class ScreeningEngine {

    private final List<String> traceLogs;

    public ScreeningEngine() {
        this.traceLogs = new ArrayList<>();
    }

    /**
     * Screens a list of resumes against a job description.
     *
     * @param jobDescription The job description text.
     * @param resumes        The list of candidate resumes.
     * @param topK           Number of top candidates to return (0 = all).
     * @return A list of ScreeningResult, ranked from best to worst.
     */
    public List<ScreeningResult> screen(String jobDescription, List<Resume> resumes, int topK) {
        traceLogs.clear();
        traceLogs.add("═══════════════════════════════════════════════════════════════");
        traceLogs.add("  SMART RESUME SCREENING ENGINE — Processing Started");
        traceLogs.add("═══════════════════════════════════════════════════════════════");
        traceLogs.add("");

        // ── Step 1: Extract keywords from JD and index in Trie ──
        traceLogs.add("━━━ STEP 1: Keyword Extraction & Trie Indexing ━━━");
        List<String> keywords = extractKeywords(jobDescription);
        
        Trie trie = new Trie();
        for (String keyword : keywords) {
            trie.insert(keyword);
        }
        traceLogs.addAll(trie.getTraceLogs());
        traceLogs.add("");
        traceLogs.add("[ENGINE] Indexed " + keywords.size() + " unique keywords into Trie.");
        traceLogs.add("[ENGINE] Keywords: " + keywords);
        traceLogs.add("");

        // ── Step 2: KMP Pattern Matching ──
        traceLogs.add("━━━ STEP 2: KMP Pattern Matching ━━━");
        KMPMatcher kmp = new KMPMatcher();
        
        // Map: candidateName → (keyword → matchCount)
        Map<String, Map<String, Integer>> allKmpMatches = new LinkedHashMap<>();

        for (Resume resume : resumes) {
            kmp.clearLogs();
            Map<String, Integer> matchCounts = new LinkedHashMap<>();
            
            traceLogs.add("[ENGINE] ──── Scanning resume: " + resume.getName() + " ────");

            for (String keyword : keywords) {
                List<Integer> positions = kmp.search(resume.getText(), keyword);
                matchCounts.put(keyword, positions.size());
            }

            traceLogs.addAll(kmp.getTraceLogs());
            allKmpMatches.put(resume.getName(), matchCounts);

            // Summary for this resume
            int totalMatches = matchCounts.values().stream().mapToInt(Integer::intValue).sum();
            traceLogs.add("[ENGINE]   → Total keyword matches for " + resume.getName() + ": " + totalMatches);
            traceLogs.add("");
        }

        // ── Step 3: TF-IDF Scoring ──
        traceLogs.add("━━━ STEP 3: TF-IDF Scoring ━━━");
        TFIDFCalculator tfidf = new TFIDFCalculator();

        List<String> allTexts = resumes.stream()
                .map(Resume::getText)
                .collect(Collectors.toList());

        Map<String, Map<String, Double>> allTfidfScores = new LinkedHashMap<>();
        Map<String, Double> aggregateScores = new LinkedHashMap<>();

        for (Resume resume : resumes) {
            Map<String, Double> scores = tfidf.computeTFIDF(keywords, resume.getText(), allTexts, resume.getName());
            allTfidfScores.put(resume.getName(), scores);
            aggregateScores.put(resume.getName(), tfidf.computeAggregateScore(scores));
        }

        traceLogs.addAll(tfidf.getTraceLogs());
        traceLogs.add("");

        // ── Step 4: Min-Heap Ranking ──
        traceLogs.add("━━━ STEP 4: Min-Heap Ranking (Top-K Extraction) ━━━");

        int k = (topK > 0 && topK <= resumes.size()) ? topK : resumes.size();
        MinHeap heap = new MinHeap(k);

        for (Map.Entry<String, Double> entry : aggregateScores.entrySet()) {
            heap.insert(entry.getKey(), entry.getValue());
        }

        List<MinHeap.HeapEntry> ranked = heap.extractAllSorted();
        traceLogs.addAll(heap.getTraceLogs());
        traceLogs.add("");

        // ── Build Results ──
        traceLogs.add("━━━ FINAL: Building Screening Results ━━━");

        List<ScreeningResult> results = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            MinHeap.HeapEntry entry = ranked.get(i);
            String name = entry.candidateName;

            ScreeningResult result = new ScreeningResult(
                    name,
                    entry.score,
                    allKmpMatches.getOrDefault(name, new HashMap<>()),
                    allTfidfScores.getOrDefault(name, new HashMap<>())
            );
            result.setRank(i + 1);
            results.add(result);

            traceLogs.add("[ENGINE]   Rank #" + (i + 1) + ": " + name 
                    + " — Score: " + String.format("%.6f", entry.score));
        }

        traceLogs.add("");
        traceLogs.add("═══════════════════════════════════════════════════════════════");
        traceLogs.add("  SCREENING COMPLETE — " + results.size() + " candidates ranked.");
        traceLogs.add("═══════════════════════════════════════════════════════════════");

        return results;
    }

    /**
     * Returns the trace logs from the last screening operation.
     */
    public List<String> getTraceLogs() {
        return new ArrayList<>(traceLogs);
    }

    // ──────── Private Helpers ────────

    /**
     * Extracts meaningful keywords from a job description.
     * Removes common stop words and short words.
     */
    private List<String> extractKeywords(String jobDescription) {
        Set<String> stopWords = new HashSet<>(Arrays.asList(
                "a", "an", "the", "and", "or", "but", "in", "on", "at", "to", "for",
                "of", "with", "by", "from", "is", "are", "was", "were", "be", "been",
                "being", "have", "has", "had", "do", "does", "did", "will", "would",
                "could", "should", "may", "might", "shall", "can", "need", "must",
                "it", "its", "this", "that", "these", "those", "i", "we", "you", "he",
                "she", "they", "me", "him", "her", "us", "them", "my", "your", "his",
                "our", "their", "what", "which", "who", "whom", "when", "where", "why",
                "how", "not", "no", "nor", "as", "if", "then", "else", "so", "than",
                "too", "very", "just", "about", "above", "after", "again", "all", "also",
                "am", "any", "because", "before", "between", "both", "each", "few",
                "more", "most", "other", "own", "same", "some", "such", "into", "over",
                "under", "up", "down", "out", "off", "only", "well", "get", "got",
                "able", "like", "etc", "through", "during", "work", "working",
                "experience", "required", "strong", "good", "skills", "knowledge",
                "understanding", "looking", "role", "team", "using", "used", "including",
                "years", "year", "must", "ability", "candidate", "job", "description",
                "responsibilities", "requirements", "preferred", "minimum", "plus"
        ));

        String[] words = jobDescription.toLowerCase()
                .replaceAll("[^a-z0-9+#\\s]", " ")
                .trim()
                .split("\\s+");

        // Use LinkedHashSet to maintain insertion order & ensure uniqueness
        Set<String> keywordSet = new LinkedHashSet<>();
        for (String word : words) {
            String trimmed = word.trim();
            if (trimmed.length() >= 2 && !stopWords.contains(trimmed)) {
                keywordSet.add(trimmed);
            }
        }

        return new ArrayList<>(keywordSet);
    }
}
