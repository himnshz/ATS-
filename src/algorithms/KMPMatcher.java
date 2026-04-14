package algorithms;

import java.util.ArrayList;
import java.util.List;

/**
 * Knuth-Morris-Pratt (KMP) String Matching Algorithm.
 * 
 * Scans a text for all occurrences of a pattern using the prefix/failure
 * function to avoid redundant comparisons.
 * 
 * Time Complexity: O(n + m) where n = text length, m = pattern length.
 * Space Complexity: O(m) for the failure function array.
 */
public class KMPMatcher {

    private final List<String> traceLogs;

    public KMPMatcher() {
        this.traceLogs = new ArrayList<>();
    }

    /**
     * Builds the KMP failure (prefix) function for the given pattern.
     * lps[i] = length of the longest proper prefix of pattern[0..i]
     * which is also a suffix.
     */
    public int[] buildFailureFunction(String pattern) {
        int m = pattern.length();
        int[] lps = new int[m];
        int len = 0; // length of the previous longest prefix suffix
        int i = 1;

        lps[0] = 0;
        traceLogs.add("[KMP] Building failure function for pattern: \"" + pattern + "\"");

        while (i < m) {
            if (pattern.charAt(i) == pattern.charAt(len)) {
                len++;
                lps[i] = len;
                traceLogs.add("[KMP]   lps[" + i + "] = " + len
                        + "  (matched '" + pattern.charAt(i) + "' at pos " + i + " with prefix pos " + (len - 1) + ")");
                i++;
            } else {
                if (len != 0) {
                    len = lps[len - 1];
                    traceLogs.add("[KMP]   Mismatch at pos " + i + ", falling back len -> " + len);
                } else {
                    lps[i] = 0;
                    traceLogs.add("[KMP]   lps[" + i + "] = 0  (no matching prefix)");
                    i++;
                }
            }
        }

        return lps;
    }

    /**
     * Searches for all occurrences of the pattern in the text using KMP.
     *
     * @param text    The text to search within (case-insensitive).
     * @param pattern The pattern to search for (case-insensitive).
     * @return A list of starting indices where the pattern is found.
     */
    public List<Integer> search(String text, String pattern) {
        List<Integer> matches = new ArrayList<>();

        if (text == null || pattern == null || pattern.isEmpty() || text.isEmpty()) {
            return matches;
        }

        // Case-insensitive matching
        String lowerText = text.toLowerCase();
        String lowerPattern = pattern.toLowerCase();

        int n = lowerText.length();
        int m = lowerPattern.length();

        traceLogs.add("[KMP] ─── Searching for \"" + pattern + "\" in text (length=" + n + ") ───");

        int[] lps = buildFailureFunction(lowerPattern);

        int i = 0; // index for text
        int j = 0; // index for pattern

        while (i < n) {
            if (lowerText.charAt(i) == lowerPattern.charAt(j)) {
                i++;
                j++;
            }

            if (j == m) {
                int matchIndex = i - j;
                matches.add(matchIndex);
                traceLogs.add("[KMP]   ✓ Match found at index " + matchIndex
                        + " → \"" + text.substring(matchIndex, Math.min(matchIndex + m, n)) + "\"");
                j = lps[j - 1];
            } else if (i < n && lowerText.charAt(i) != lowerPattern.charAt(j)) {
                if (j != 0) {
                    j = lps[j - 1];
                } else {
                    i++;
                }
            }
        }

        if (matches.isEmpty()) {
            traceLogs.add("[KMP]   ✗ No matches found for \"" + pattern + "\"");
        } else {
            traceLogs.add("[KMP]   Total matches for \"" + pattern + "\": " + matches.size());
        }

        return matches;
    }

    /**
     * Returns the trace logs generated during search operations.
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
}
