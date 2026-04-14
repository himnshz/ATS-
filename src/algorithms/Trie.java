package algorithms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Trie (Prefix Tree) Data Structure.
 * 
 * Used to index job description keywords for fast prefix-based
 * lookup and storage.
 * 
 * Time Complexity: O(L) per operation, where L = length of the word.
 * Space Complexity: O(ALPHABET_SIZE × L × N) in worst case for N words.
 */
public class Trie {

    /**
     * Internal node of the Trie.
     */
    private static class TrieNode {
        Map<Character, TrieNode> children;
        boolean isEndOfWord;
        int wordCount; // how many times this word has been inserted

        TrieNode() {
            this.children = new HashMap<>();
            this.isEndOfWord = false;
            this.wordCount = 0;
        }
    }

    private final TrieNode root;
    private final List<String> traceLogs;
    private int totalWords;

    public Trie() {
        this.root = new TrieNode();
        this.traceLogs = new ArrayList<>();
        this.totalWords = 0;
    }

    /**
     * Inserts a word into the Trie.
     *
     * @param word The word to insert (case-insensitive).
     */
    public void insert(String word) {
        if (word == null || word.isEmpty()) return;

        String lowerWord = word.toLowerCase().trim();
        TrieNode current = root;

        traceLogs.add("[TRIE] Inserting keyword: \"" + lowerWord + "\"");

        for (int i = 0; i < lowerWord.length(); i++) {
            char ch = lowerWord.charAt(i);
            if (!current.children.containsKey(ch)) {
                current.children.put(ch, new TrieNode());
                traceLogs.add("[TRIE]   Created node for '" + ch + "' at depth " + (i + 1));
            } else {
                traceLogs.add("[TRIE]   Traversed existing node '" + ch + "' at depth " + (i + 1));
            }
            current = current.children.get(ch);
        }

        current.isEndOfWord = true;
        current.wordCount++;
        totalWords++;

        traceLogs.add("[TRIE]   ✓ Marked end-of-word for \"" + lowerWord + "\" (count: " + current.wordCount + ")");
    }

    /**
     * Searches for an exact word in the Trie.
     *
     * @param word The word to search for.
     * @return true if the word exists in the Trie.
     */
    public boolean search(String word) {
        if (word == null || word.isEmpty()) return false;

        String lowerWord = word.toLowerCase().trim();
        TrieNode node = findNode(lowerWord);

        boolean found = node != null && node.isEndOfWord;
        traceLogs.add("[TRIE] Search \"" + lowerWord + "\": " + (found ? "✓ FOUND" : "✗ NOT FOUND"));

        return found;
    }

    /**
     * Checks if any word in the Trie starts with the given prefix.
     *
     * @param prefix The prefix to search for.
     * @return true if any word starts with the prefix.
     */
    public boolean startsWith(String prefix) {
        if (prefix == null || prefix.isEmpty()) return false;

        String lowerPrefix = prefix.toLowerCase().trim();
        TrieNode node = findNode(lowerPrefix);

        boolean found = node != null;
        traceLogs.add("[TRIE] Prefix search \"" + lowerPrefix + "\": " + (found ? "✓ EXISTS" : "✗ NOT FOUND"));

        return found;
    }

    /**
     * Retrieves all words stored in the Trie.
     *
     * @return List of all words.
     */
    public List<String> getAllWords() {
        List<String> words = new ArrayList<>();
        collectWords(root, new StringBuilder(), words);
        return words;
    }

    /**
     * Returns the total number of unique words inserted.
     */
    public int getTotalWords() {
        return totalWords;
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

    private TrieNode findNode(String word) {
        TrieNode current = root;
        for (int i = 0; i < word.length(); i++) {
            char ch = word.charAt(i);
            if (!current.children.containsKey(ch)) {
                return null;
            }
            current = current.children.get(ch);
        }
        return current;
    }

    private void collectWords(TrieNode node, StringBuilder prefix, List<String> words) {
        if (node.isEndOfWord) {
            words.add(prefix.toString());
        }
        for (Map.Entry<Character, TrieNode> entry : node.children.entrySet()) {
            prefix.append(entry.getKey());
            collectWords(entry.getValue(), prefix, words);
            prefix.deleteCharAt(prefix.length() - 1);
        }
    }
}
