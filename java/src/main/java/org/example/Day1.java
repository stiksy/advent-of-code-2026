package org.example;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Day1 {
    public long multiplyThreeMostCommonIds(List<String> lines) {
        return multiplyThreeIds(lines, Map.Entry.<Integer, Integer>comparingByValue().reversed());
    }

    public long multiplyThreeLeastCommonIds(List<String> lines) {
        return multiplyThreeIds(lines, Map.Entry.comparingByValue());
    }

    private long multiplyThreeIds(List<String> lines, Comparator<Map.Entry<Integer, Integer>> byFrequency) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (String line : lines) {
            int id = Integer.parseInt(line);
            counts.merge(id, 1, Integer::sum);
        }

        if (counts.size() < 3) {
            throw new IllegalArgumentException("Expected at least three distinct IDs");
        }

        List<Integer> selectedIds = counts.entrySet().stream()
                .sorted(byFrequency)
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();

        return (long) selectedIds.get(0) * selectedIds.get(1) * selectedIds.get(2);
    }
}
