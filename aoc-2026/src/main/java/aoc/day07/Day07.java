package aoc.day07;

import aoc.Day2026;
import aoc.location.Loc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Day07 extends Day2026 {

    private sealed interface Instr permits At, From, Between {
        String name();
    }

    private record At(String name, long x, long y) implements Instr {
    }

    private record From(String name, long dx, long dy, String ref) implements Instr {
    }

    private record Between(String name, String a, String b) implements Instr {
    }

    private static final Pattern AT = Pattern.compile("^(.+) is at (-?\\d+),(-?\\d+)$");
    private static final Pattern FROM = Pattern.compile("^(.+) is ([+-]?\\d+),([+-]?\\d+) from (.+)$");
    private static final Pattern BETWEEN = Pattern.compile("^(.+) is between (.+) and (.+)$");

    private final List<Instr> instructions;

    public Day07() {
        super(7, "Lava Flows");
        this.instructions = dayStream()
                .map(this::parse)
                .toList();
    }

    private Instr parse(String line) {
        Matcher m = AT.matcher(line);
        if (m.matches()) {
            return new At(m.group(1), Long.parseLong(m.group(2)), Long.parseLong(m.group(3)));
        }
        m = FROM.matcher(line);
        if (m.matches()) {
            return new From(m.group(1), Long.parseLong(m.group(2)), Long.parseLong(m.group(3)), m.group(4));
        }
        m = BETWEEN.matcher(line);
        if (m.matches()) {
            return new Between(m.group(1), m.group(2), m.group(3));
        }
        throw new IllegalArgumentException("Unknown instruction: " + line);
    }

    @Override
    public Object part1() {
        return format(resolve().get("SHOVEL"), "SHOVEL");
    }

    @Override
    public Object part2() {
        return format(resolve().get("X"), "X");
    }

    private Map<String, Loc> resolve() {
        // Collect variable names and assign indices.
        Map<String, Integer> index = new LinkedHashMap<>();
        for (Instr instr : instructions) {
            index.computeIfAbsent(instr.name(), k -> index.size());
            if (instr instanceof From from) {
                index.computeIfAbsent(from.ref(), k -> index.size());
            } else if (instr instanceof Between between) {
                index.computeIfAbsent(between.a(), k -> index.size());
                index.computeIfAbsent(between.b(), k -> index.size());
            }
        }
        List<String> names = new ArrayList<>(index.keySet());

        Map<Integer, Double> solvedX = solveCoord(index, true);
        Map<Integer, Double> solvedY = solveCoord(index, false);

        Map<String, Loc> known = new HashMap<>();
        for (int i = 0; i < names.size(); i++) {
            Double x = solvedX.get(i);
            Double y = solvedY.get(i);
            if (x != null && y != null) {
                known.put(names.get(i), new Loc(Math.round(x), Math.round(y)));
            }
        }
        return known;
    }

    private Map<Integer, Double> solveCoord(Map<String, Integer> index, boolean xCoord) {
        List<Map<Integer, Double>> rows = new ArrayList<>();
        List<Double> rhs = new ArrayList<>();

        for (Instr instr : instructions) {
            if (instr instanceof At at) {
                rows.add(single(index.get(at.name()), 1.0));
                rhs.add((double) (xCoord ? at.x() : at.y()));
            } else if (instr instanceof From from) {
                Map<Integer, Double> row = new HashMap<>();
                row.put(index.get(from.name()), 1.0);
                merge(row, index.get(from.ref()), -1.0);
                rows.add(row);
                rhs.add((double) (xCoord ? from.dx() : from.dy()));
            } else if (instr instanceof Between between) {
                Map<Integer, Double> row = new HashMap<>();
                row.put(index.get(between.name()), 2.0);
                merge(row, index.get(between.a()), -1.0);
                merge(row, index.get(between.b()), -1.0);
                rows.add(row);
                rhs.add(0.0);
            }
        }

        // Gauss-Jordan elimination: pivot column -> (row, rhs)
        Map<Integer, Map<Integer, Double>> pivotRow = new HashMap<>();
        Map<Integer, Double> pivotRhs = new HashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            Map<Integer, Double> row = new HashMap<>(rows.get(i));
            double rh = rhs.get(i);

            // Eliminate already-known pivots from this row.
            boolean changed = true;
            while (changed) {
                changed = false;
                Integer piv = null;
                for (Integer col : row.keySet()) {
                    if (row.get(col) != 0.0 && pivotRow.containsKey(col)) {
                        piv = col;
                        break;
                    }
                }
                if (piv == null) {
                    break;
                }
                Map<Integer, Double> pr = pivotRow.get(piv);
                double factor = row.get(piv) / pr.get(piv);
                row.remove(piv);
                for (var e : pr.entrySet()) {
                    if (e.getKey().equals(piv)) continue;
                    merge(row, e.getKey(), -factor * e.getValue());
                }
                rh -= factor * pivotRhs.get(piv);
                changed = true;
            }

            cleanup(row);
            if (row.isEmpty()) {
                // inconsistent/duplicate equation; ignore
                continue;
            }

            int pivotCol = row.keySet().stream().mapToInt(Integer::intValue).min().orElseThrow();
            double pivotVal = row.get(pivotCol);
            // Normalize
            for (Integer c : new ArrayList<>(row.keySet())) {
                row.put(c, row.get(c) / pivotVal);
            }
            rh /= pivotVal;

            // Eliminate pivotCol from existing pivot rows.
            for (Integer col : new ArrayList<>(pivotRow.keySet())) {
                Map<Integer, Double> existing = pivotRow.get(col);
                Double f = existing.get(pivotCol);
                if (f == null || f == 0.0) {
                    continue;
                }
                existing.remove(pivotCol);
                for (var e : row.entrySet()) {
                    if (e.getKey() == pivotCol) continue;
                    merge(existing, e.getKey(), -f * e.getValue());
                }
                cleanup(existing);
                pivotRhs.put(col, pivotRhs.get(col) - f * rh);
                pivotRow.put(col, existing);
            }

            pivotRow.put(pivotCol, row);
            pivotRhs.put(pivotCol, rh);
        }

        Map<Integer, Double> solved = new HashMap<>();
        for (var e : pivotRow.entrySet()) {
            int col = e.getKey();
            Map<Integer, Double> row = e.getValue();
            boolean onlySelf = row.size() == 1 && row.containsKey(col);
            if (onlySelf) {
                solved.put(col, pivotRhs.get(col));
            }
        }
        return solved;
    }

    private static Map<Integer, Double> single(int col, double val) {
        Map<Integer, Double> row = new HashMap<>();
        row.put(col, val);
        return row;
    }

    private static void merge(Map<Integer, Double> row, int col, double delta) {
        double v = row.getOrDefault(col, 0.0) + delta;
        if (Math.abs(v) < 1e-9) {
            row.remove(col);
        } else {
            row.put(col, v);
        }
    }

    private static void cleanup(Map<Integer, Double> row) {
        row.entrySet().removeIf(e -> Math.abs(e.getValue()) < 1e-9);
    }

    private String format(Loc loc, String name) {
        if (loc == null) {
            throw new IllegalStateException(name + " not resolved");
        }
        return loc.x + "," + loc.y;
    }
}
