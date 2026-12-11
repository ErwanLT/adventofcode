package aoc.day11;

import aoc.Day2026;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Day11 extends Day2026 {

    private final List<String> instructions;

    public Day11() {
        super(11, "Sprawling Warehouse");
        this.instructions = dayStream().toList();
    }

    @Override
    public Object part1() {
        return run(2026L);
    }

    private long run(long initialAcc) {
        long acc = initialAcc;
        for (String line : instructions) {
            if (line.isBlank()) {
                continue;
            }

            String expression = line;
            boolean shouldRun = true;
            int ifIndex = line.indexOf(" if ");
            if (ifIndex >= 0) {
                expression = line.substring(0, ifIndex);
                String condition = line.substring(ifIndex + 4);
                shouldRun = evaluateCondition(acc, condition);
            }

            if (shouldRun) {
                acc = apply(acc, expression);
            }
        }
        return acc;
    }

    private boolean evaluateCondition(long acc, String condition) {
        int ltIndex = condition.indexOf(" < ");
        if (ltIndex >= 0) {
            long value = Long.parseLong(condition.substring(ltIndex + 3).trim());
            return acc < value;
        }

        int gtIndex = condition.indexOf(" > ");
        if (gtIndex >= 0) {
            long value = Long.parseLong(condition.substring(gtIndex + 3).trim());
            return acc > value;
        }

        throw new IllegalArgumentException("Unknown condition: " + condition);
    }

    private long apply(long acc, String expression) {
        String right = expression.substring(expression.indexOf(" = ") + 3).trim();
        if (right.startsWith("acc + ")) {
            long value = Long.parseLong(right.substring("acc + ".length()).trim());
            return acc + value;
        }
        if (right.endsWith(" - acc")) {
            long value = Long.parseLong(right.substring(0, right.length() - " - acc".length()).trim());
            return value - acc;
        }
        throw new IllegalArgumentException("Unknown expression: " + expression);
    }

    @Override
    public Object part2() {
        List<Instruction> program = instructions.stream()
                .filter(line -> !line.isBlank())
                .map(this::parseInstruction)
                .toList();

        List<Interval> possible = new ArrayList<>();
        possible.add(new Interval(2026L, 2026L));

        for (int i = program.size() - 1; i >= 0; i--) {
            possible = inverseApply(possible, program.get(i));
        }

        long count = 0;
        for (Interval interval : possible) {
            if (interval.lo() == null || interval.hi() == null) {
                throw new IllegalStateException("Unbounded interval: " + interval);
            }
            count += interval.hi() - interval.lo() + 1;
        }
        return count;
    }

    private Instruction parseInstruction(String line) {
        String expression = line;
        Condition condition = null;
        int ifIndex = line.indexOf(" if ");
        if (ifIndex >= 0) {
            expression = line.substring(0, ifIndex);
            condition = parseCondition(line.substring(ifIndex + 4));
        }
        return new Instruction(parseOperation(expression), condition);
    }

    private Condition parseCondition(String condition) {
        int ltIndex = condition.indexOf(" < ");
        if (ltIndex >= 0) {
            return new Condition(true, Long.parseLong(condition.substring(ltIndex + 3).trim()));
        }
        int gtIndex = condition.indexOf(" > ");
        if (gtIndex >= 0) {
            return new Condition(false, Long.parseLong(condition.substring(gtIndex + 3).trim()));
        }
        throw new IllegalArgumentException("Unknown condition: " + condition);
    }

    private Operation parseOperation(String expression) {
        String right = expression.substring(expression.indexOf(" = ") + 3).trim();
        if (right.startsWith("acc + ")) {
            return new Operation(true, Long.parseLong(right.substring("acc + ".length()).trim()));
        }
        if (right.endsWith(" - acc")) {
            return new Operation(false, Long.parseLong(right.substring(0, right.length() - " - acc".length()).trim()));
        }
        throw new IllegalArgumentException("Unknown expression: " + expression);
    }

    private List<Interval> inverseApply(List<Interval> post, Instruction instruction) {
        List<Interval> preimage = preimage(post, instruction.operation());
        if (instruction.condition() == null) {
            return normalize(preimage);
        }

        Interval condTrue;
        Interval condFalse;
        if (instruction.condition().lessThan()) {
            condTrue = new Interval(null, instruction.condition().value() - 1);
            condFalse = new Interval(instruction.condition().value(), null);
        } else {
            condTrue = new Interval(instruction.condition().value() + 1, null);
            condFalse = new Interval(null, instruction.condition().value());
        }

        List<Interval> whenTrue = intersect(preimage, List.of(condTrue));
        List<Interval> whenFalse = intersect(post, List.of(condFalse));
        return union(whenTrue, whenFalse);
    }

    private List<Interval> preimage(List<Interval> intervals, Operation operation) {
        if (operation.add()) {
            List<Interval> result = new ArrayList<>(intervals.size());
            for (Interval interval : intervals) {
                Long lo = interval.lo() == null ? null : interval.lo() - operation.value();
                Long hi = interval.hi() == null ? null : interval.hi() - operation.value();
                result.add(new Interval(lo, hi));
            }
            return result;
        }

        List<Interval> result = new ArrayList<>(intervals.size());
        for (Interval interval : intervals) {
            Long lo = interval.hi() == null ? null : operation.value() - interval.hi();
            Long hi = interval.lo() == null ? null : operation.value() - interval.lo();
            result.add(new Interval(lo, hi));
        }
        return normalize(result);
    }

    private List<Interval> intersect(List<Interval> a, List<Interval> b) {
        List<Interval> left = normalize(a);
        List<Interval> right = normalize(b);
        List<Interval> result = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size()) {
            Interval x = left.get(i);
            Interval y = right.get(j);
            Long lo = max(x.lo(), y.lo());
            Long hi = min(x.hi(), y.hi());
            if (leq(lo, hi)) {
                result.add(new Interval(lo, hi));
            }
            if (isLessOrUnknown(x.hi(), y.hi())) {
                i++;
            } else if (isLessOrUnknown(y.hi(), x.hi())) {
                j++;
            } else {
                i++;
                j++;
            }
        }
        return normalize(result);
    }

    private List<Interval> union(List<Interval> a, List<Interval> b) {
        List<Interval> merged = new ArrayList<>(a.size() + b.size());
        merged.addAll(a);
        merged.addAll(b);
        return normalize(merged);
    }

    private List<Interval> normalize(List<Interval> intervals) {
        if (intervals.isEmpty()) {
            return List.of();
        }

        List<Interval> sorted = new ArrayList<>(intervals);
        sorted.sort(Comparator
                .comparing((Interval i) -> i.lo(), this::compareNullable)
                .thenComparing((Interval i) -> i.hi(), this::compareNullable));

        List<Interval> result = new ArrayList<>();
        Interval current = sorted.getFirst();
        for (int i = 1; i < sorted.size(); i++) {
            Interval next = sorted.get(i);
            if (overlapsOrAdjacent(current, next)) {
                current = new Interval(current.lo(), maxNullable(current.hi(), next.hi()));
            } else {
                result.add(current);
                current = next;
            }
        }
        result.add(current);
        return result;
    }

    private boolean overlapsOrAdjacent(Interval a, Interval b) {
        if (a.hi() == null) {
            return true;
        }
        if (b.lo() == null) {
            return true;
        }
        return b.lo() <= a.hi() + 1;
    }

    private Long max(Long a, Long b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return Math.max(a, b);
    }

    private Long min(Long a, Long b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return Math.min(a, b);
    }

    private Long maxNullable(Long a, Long b) {
        if (a == null || b == null) {
            return null;
        }
        return Math.max(a, b);
    }

    private boolean leq(Long lo, Long hi) {
        if (lo == null || hi == null) {
            return true;
        }
        return lo <= hi;
    }

    private boolean isLessOrUnknown(Long a, Long b) {
        if (a == null) {
            return false;
        }
        if (b == null) {
            return true;
        }
        return a < b;
    }

    private int compareNullable(Long a, Long b) {
        if (a == b) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        return Long.compare(a, b);
    }

    private record Interval(Long lo, Long hi) {
    }

    private record Instruction(Operation operation, Condition condition) {
    }

    private record Operation(boolean add, long value) {
    }

    private record Condition(boolean lessThan, long value) {
    }
}
