package aoc.day06;

import aoc.Day2026;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class Day06 extends Day2026 {

    private final Map<Integer, List<Integer>> graph;

    public Day06() {
        super(6, "Obscured Airfield");
        this.graph = parseGraph();
    }

    private Map<Integer, List<Integer>> parseGraph() {
        Map<Integer, Set<Integer>> tmp = new HashMap<>();
        dayStream().forEach(line -> {
            String[] parts = line.split("-");
            int from = Integer.parseInt(parts[0].trim());
            String[] tos = parts[1].split(",");
            tmp.computeIfAbsent(from, k -> new HashSet<>());
            for (String toStr : tos) {
                int to = Integer.parseInt(toStr.trim());
                tmp.computeIfAbsent(to, k -> new HashSet<>());
                tmp.get(from).add(to);
                tmp.get(to).add(from);
            }
        });
        Map<Integer, List<Integer>> result = new HashMap<>();
        for (var entry : tmp.entrySet()) {
            result.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return result;
    }

    @Override
    public Object part1() {
        List<Integer> corners = graph.entrySet().stream()
                .filter(e -> e.getValue().size() == 2)
                .map(Map.Entry::getKey)
                .toList();
        if (corners.size() != 4) {
            throw new IllegalStateException("Expected 4 corners, got " + corners.size());
        }

        int cornerA = corners.get(0);
        Map<Integer, Integer> distA = bfs(cornerA);

        int cornerC = corners.stream()
                .max((a, b) -> Integer.compare(distA.getOrDefault(a, -1), distA.getOrDefault(b, -1)))
                .orElseThrow();
        int diameter = distA.get(cornerC);
        int midDist = diameter / 2;

        Map<Integer, Integer> distC = bfs(cornerC);

        // The other two corners form the second diagonal; checking a third corner
        // disambiguates the true grid center from other nodes on the same anti-diagonal.
        int cornerB = corners.stream()
                .filter(c -> c != cornerA && c != cornerC)
                .findFirst()
                .orElseThrow();
        Map<Integer, Integer> distB = bfs(cornerB);

        for (int node : graph.keySet()) {
            if (distA.getOrDefault(node, -1) == midDist
                    && distC.getOrDefault(node, -1) == midDist
                    && distB.getOrDefault(node, -1) == midDist) {
                return node;
            }
        }
        throw new IllegalStateException("Center not found");
    }

    private Map<Integer, Integer> bfs(int start) {
        Map<Integer, Integer> dist = new HashMap<>();
        Queue<Integer> queue = new ArrayDeque<>();
        dist.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            int nd = dist.get(cur) + 1;
            for (int next : graph.getOrDefault(cur, List.of())) {
                if (!dist.containsKey(next)) {
                    dist.put(next, nd);
                    queue.add(next);
                }
            }
        }
        return dist;
    }

    @Override
    public Object part2() {
        Map<Integer, int[]> gridCoords = computeGridCoordinates();

        int[] p1 = gridCoords.get(1);
        int[] p2 = gridCoords.get(2);
        int[] p3 = gridCoords.get(3);
        if (p1 == null || p2 == null || p3 == null) {
            throw new IllegalStateException("Missing coordinates for lights 1-3");
        }

        // Target coordinates from problem statement
        int tx1 = 47, ty1 = 30;
        int tx2 = 29, ty2 = 59;
        int tx3 = 56, ty3 = 35;

        // Solve affine transform: X = a*x + b*y + c, Y = d*x + e*y + f
        // p3 -> t3 gives c,f after solving with others; use three points.
        int x1 = p1[0], y1 = p1[1];
        int x2 = p2[0], y2 = p2[1];
        int x3 = p3[0], y3 = p3[1];

        // Solve for a,b,c using:
        // a*x1+b*y1+c = tx1
        // a*x2+b*y2+c = tx2
        // a*x3+b*y3+c = tx3
        double[] abc = solveAffine(x1, y1, tx1, x2, y2, tx2, x3, y3, tx3);
        double[] def = solveAffine(x1, y1, ty1, x2, y2, ty2, x3, y3, ty3);

        int[] p2026 = gridCoords.get(2026);
        if (p2026 == null) {
            throw new IllegalStateException("Missing coordinates for light 2026");
        }
        long X = Math.round(abc[0] * p2026[0] + abc[1] * p2026[1] + abc[2]);
        long Y = Math.round(def[0] * p2026[0] + def[1] * p2026[1] + def[2]);
        return X + "," + Y;
    }

    private Map<Integer, int[]> computeGridCoordinates() {
        List<Integer> corners = graph.entrySet().stream()
                .filter(e -> e.getValue().size() == 2)
                .map(Map.Entry::getKey)
                .toList();
        if (corners.size() != 4) {
            throw new IllegalStateException("Expected 4 corners, got " + corners.size());
        }

        int cornerA = corners.get(0);
        Map<Integer, Integer> distA = bfs(cornerA);

        int cornerC = corners.stream()
                .max((a, b) -> Integer.compare(distA.getOrDefault(a, -1), distA.getOrDefault(b, -1)))
                .orElseThrow();
        int s = distA.get(cornerC) / 2; // grid side length in steps

        // Pick B as an adjacent corner (distance s from A)
        int cornerB = corners.stream()
                .filter(c -> c != cornerA && c != cornerC)
                .filter(c -> distA.getOrDefault(c, -1) == s)
                .findFirst()
                .orElseThrow();
        Map<Integer, Integer> distB = bfs(cornerB);

        Map<Integer, int[]> coords = new HashMap<>();
        for (int node : graph.keySet()) {
            int dA = distA.get(node);
            int dB = distB.get(node);
            // x = (dA - dB + s) / 2, y = (dA + dB - s) / 2
            int x = (dA - dB + s) / 2;
            int y = (dA + dB - s) / 2;
            coords.put(node, new int[]{x, y});
        }
        return coords;
    }

    private double[] solveAffine(int x1, int y1, int t1, int x2, int y2, int t2, int x3, int y3, int t3) {
        // Solve:
        // a*x1 + b*y1 + c = t1
        // a*x2 + b*y2 + c = t2
        // a*x3 + b*y3 + c = t3
        double det = (double) x1 * (y2 - y3) - (double) y1 * (x2 - x3) + ((double) x2 * y3 - (double) x3 * y2);
        if (Math.abs(det) < 1e-9) {
            throw new IllegalStateException("Singular transform");
        }
        double a = (t1 * (y2 - y3) - y1 * (t2 - t3) + (t2 * y3 - t3 * y2)) / det;
        double b = (x1 * (t2 - t3) - t1 * (x2 - x3) + (x2 * t3 - x3 * t2)) / det;
        double c = (x1 * (y2 * t3 - y3 * t2) - y1 * (x2 * t3 - x3 * t2) + t1 * (x2 * y3 - x3 * y2)) / det;
        return new double[]{a, b, c};
    }
}
