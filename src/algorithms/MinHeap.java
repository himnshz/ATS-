package algorithms;

import java.util.ArrayList;
import java.util.List;

/**
 * Min-Heap (Priority Queue) for extracting Top-K candidates.
 * 
 * Maintains a heap of size K. For each new element, if it is larger
 * than the minimum, the minimum is replaced. This yields the top-K
 * largest elements efficiently.
 * 
 * Time Complexity: O(n log k) for n insertions with heap size k.
 * Space Complexity: O(k).
 */
public class MinHeap {

    /**
     * Represents an entry in the heap: a candidate name and their score.
     */
    public static class HeapEntry {
        public String candidateName;
        public double score;

        public HeapEntry(String candidateName, double score) {
            this.candidateName = candidateName;
            this.score = score;
        }

        @Override
        public String toString() {
            return candidateName + " (score=" + String.format("%.4f", score) + ")";
        }
    }

    private final List<HeapEntry> heap;
    private final int maxSize;
    private final List<String> traceLogs;

    /**
     * Creates a Min-Heap with the given maximum capacity (K).
     *
     * @param k The maximum number of top elements to maintain.
     */
    public MinHeap(int k) {
        this.heap = new ArrayList<>();
        this.maxSize = k;
        this.traceLogs = new ArrayList<>();
        traceLogs.add("[HEAP] ─── Initialized Min-Heap with capacity K=" + k + " ───");
    }

    /**
     * Inserts a candidate into the heap. If the heap is full and the
     * new score is greater than the current minimum, the minimum is replaced.
     *
     * @param name  The candidate name.
     * @param score The candidate's aggregate score.
     */
    public void insert(String name, double score) {
        HeapEntry entry = new HeapEntry(name, score);

        if (heap.size() < maxSize) {
            heap.add(entry);
            siftUp(heap.size() - 1);
            traceLogs.add("[HEAP]   INSERT " + entry + " → heap size=" + heap.size());
        } else if (score > heap.get(0).score) {
            traceLogs.add("[HEAP]   REPLACE min " + heap.get(0) + " with " + entry);
            heap.set(0, entry);
            siftDown(0);
        } else {
            traceLogs.add("[HEAP]   SKIP " + entry + " (score <= min " 
                    + String.format("%.4f", heap.get(0).score) + ")");
        }
    }

    /**
     * Extracts the minimum element from the heap.
     *
     * @return The entry with the smallest score, or null if empty.
     */
    public HeapEntry extractMin() {
        if (heap.isEmpty()) return null;

        HeapEntry min = heap.get(0);

        HeapEntry last = heap.remove(heap.size() - 1);
        if (!heap.isEmpty()) {
            heap.set(0, last);
            siftDown(0);
        }

        traceLogs.add("[HEAP]   EXTRACT-MIN: " + min);
        return min;
    }

    /**
     * Returns the minimum element without removing it.
     */
    public HeapEntry peek() {
        return heap.isEmpty() ? null : heap.get(0);
    }

    /**
     * Returns the current size of the heap.
     */
    public int size() {
        return heap.size();
    }

    /**
     * Extracts all elements from the heap in sorted order (ascending).
     * This operation empties the heap.
     *
     * @return A list of entries sorted by score (ascending).
     */
    public List<HeapEntry> extractAllSorted() {
        List<HeapEntry> sorted = new ArrayList<>();
        traceLogs.add("[HEAP] ─── Extracting all elements in sorted order ───");
        while (!heap.isEmpty()) {
            sorted.add(extractMin());
        }
        // Reverse to get descending order (highest score first)
        List<HeapEntry> descending = new ArrayList<>();
        for (int i = sorted.size() - 1; i >= 0; i--) {
            descending.add(sorted.get(i));
        }
        traceLogs.add("[HEAP]   Final ranking (descending):");
        for (int i = 0; i < descending.size(); i++) {
            traceLogs.add("[HEAP]     #" + (i + 1) + " " + descending.get(i));
        }
        return descending;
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

    // ──────── Heap Operations ────────

    private void siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (heap.get(index).score < heap.get(parent).score) {
                swap(index, parent);
                traceLogs.add("[HEAP]     Sift-up: swapped pos " + index + " ↔ " + parent);
                index = parent;
            } else {
                break;
            }
        }
    }

    private void siftDown(int index) {
        int size = heap.size();
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;

            if (left < size && heap.get(left).score < heap.get(smallest).score) {
                smallest = left;
            }
            if (right < size && heap.get(right).score < heap.get(smallest).score) {
                smallest = right;
            }

            if (smallest != index) {
                swap(index, smallest);
                traceLogs.add("[HEAP]     Sift-down: swapped pos " + index + " ↔ " + smallest);
                index = smallest;
            } else {
                break;
            }
        }
    }

    private void swap(int i, int j) {
        HeapEntry temp = heap.get(i);
        heap.set(i, heap.get(j));
        heap.set(j, temp);
    }
}
