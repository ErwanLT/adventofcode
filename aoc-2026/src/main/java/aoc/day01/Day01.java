package aoc.day01;

import aoc.Day2026;
import aoc.customMap.LongCountMap;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class Day01 extends Day2026 {

    private final List<Long> ids;

    public Day01() {
        super(1, "Dusty Shed");
        this.ids = dayNumberStream().boxed().toList();
    }

    private LongCountMap<Long> buildCounts() {
        LongCountMap<Long> counts = new LongCountMap<>();
        for (long id : ids) {
            counts.increment(id);
        }
        return counts;
    }

    @Override
    public Object part1() {
        return buildCounts().entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(3)
                .mapToLong(Map.Entry::getKey)
                .reduce(1L, Math::multiplyExact);
    }

    @Override
    public Object part2() {
        return buildCounts().entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(3)
                .mapToLong(Map.Entry::getKey)
                .reduce(1L, Math::multiplyExact);
    }
}
