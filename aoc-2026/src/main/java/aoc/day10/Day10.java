package aoc.day10;

import aoc.Day2026;
import aoc.location.Loc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;

public class Day10 extends Day2026 {

    private static final long INF = Long.MAX_VALUE / 4;
    private static final int[] DX = {0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0};

    private final List<char[][]> regions;

    public Day10() {
        super(10, "Icy Expanse");
        this.regions = parseRegions();
    }

    @Override
    public Object part1() {
        long product = 1;
        for (char[][] region : regions) {
            product *= minInstructions(region);
        }
        return product;
    }

    private long minInstructions(char[][] grid) {
        int height = grid.length;
        int width = grid[0].length;

        List<Loc> robots = new ArrayList<>();
        List<Loc> shelters = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = grid[y][x];
                if (c == '@') {
                    robots.add(new Loc(x, y));
                } else if (c == 'S') {
                    shelters.add(new Loc(x, y));
                }
            }
        }

        int robotCount = robots.size();
        int shelterCount = shelters.size();
        long[][] distances = new long[robotCount][shelterCount];
        for (int i = 0; i < robotCount; i++) {
            long[][] distMap = bfsDistances(grid, robots.get(i), height, width);
            for (int j = 0; j < shelterCount; j++) {
                Loc shelter = shelters.get(j);
                distances[i][j] = distMap[shelter.intY()][shelter.intX()];
            }
        }

        return minAssignment(distances, robotCount, shelterCount);
    }

    private long[][] bfsDistances(char[][] grid, Loc start, int height, int width) {
        long[][] dist = new long[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(dist[y], INF);
        }

        Queue<Loc> queue = new ArrayDeque<>();
        queue.add(start);
        dist[start.intY()][start.intX()] = 0;

        while (!queue.isEmpty()) {
            Loc current = queue.poll();
            long nextDist = dist[current.intY()][current.intX()] + 1;
            for (int dir = 0; dir < 4; dir++) {
                int nx = current.intX() + DX[dir];
                int ny = current.intY() + DY[dir];
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) {
                    continue;
                }
                if (grid[ny][nx] == '#') {
                    continue;
                }
                if (dist[ny][nx] != INF) {
                    continue;
                }
                dist[ny][nx] = nextDist;
                queue.add(new Loc(nx, ny));
            }
        }

        return dist;
    }

    private long minAssignment(long[][] distances, int robotCount, int shelterCount) {
        int masks = 1 << shelterCount;
        long[] dp = new long[masks];
        Arrays.fill(dp, INF);
        dp[0] = 0;

        for (int robot = 0; robot < robotCount; robot++) {
            long[] next = new long[masks];
            Arrays.fill(next, INF);
            for (int mask = 0; mask < masks; mask++) {
                long cost = dp[mask];
                if (cost == INF) {
                    continue;
                }
                for (int shelter = 0; shelter < shelterCount; shelter++) {
                    if ((mask & (1 << shelter)) != 0) {
                        continue;
                    }
                    long d = distances[robot][shelter];
                    if (d == INF) {
                        continue;
                    }
                    int nextMask = mask | (1 << shelter);
                    long nextCost = cost + d;
                    if (nextCost < next[nextMask]) {
                        next[nextMask] = nextCost;
                    }
                }
            }
            dp = next;
        }

        long best = INF;
        for (int mask = 0; mask < masks; mask++) {
            if (Integer.bitCount(mask) == robotCount && dp[mask] < best) {
                best = dp[mask];
            }
        }
        return best;
    }

    private List<char[][]> parseRegions() {
        List<char[][]> result = new ArrayList<>();
        List<String> current = new ArrayList<>();

        for (String line : dayStream().toList()) {
            if (line.isEmpty()) {
                if (!current.isEmpty()) {
                    result.add(toGrid(current));
                    current.clear();
                }
            } else {
                current.add(line);
            }
        }
        if (!current.isEmpty()) {
            result.add(toGrid(current));
        }
        return result;
    }

    private char[][] toGrid(List<String> lines) {
        char[][] grid = new char[lines.size()][];
        for (int i = 0; i < lines.size(); i++) {
            grid[i] = lines.get(i).toCharArray();
        }
        return grid;
    }

    @Override
    public Object part2() {
        long product = 1;
        for (char[][] region : regions) {
            product *= minBroadcastInstructions(region);
        }
        return product;
    }

    private long minBroadcastInstructions(char[][] grid) {
        List<Component> components = components(grid);
        int[] start = new int[components.size()];
        int[] goal = new int[components.size()];
        for (int i = 0; i < components.size(); i++) {
            start[i] = components.get(i).start;
            goal[i] = components.get(i).goal;
        }

        if (Arrays.equals(start, goal)) {
            return 0;
        }

        int[] bits = new int[components.size()];
        int totalBits = 0;
        for (int i = 0; i < components.size(); i++) {
            int size = components.get(i).transitions.length;
            int b = 1;
            while ((1 << b) < size) {
                b++;
            }
            bits[i] = b;
            totalBits += b;
        }
        if (totalBits > 60) {
            throw new IllegalStateException("State too large to pack: " + totalBits + " bits");
        }

        int[][] goalDistance = goalDistanceTables(components);
        long startKey = pack(start, bits);
        long goalKey = pack(goal, bits);

        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));
        Map<Long, Integer> best = new HashMap<>();
        pq.add(new Node(startKey, 0, heuristic(start, goalDistance)));
        best.put(startKey, 0);

        while (!pq.isEmpty()) {
            Node node = pq.poll();
            int known = best.getOrDefault(node.key, Integer.MAX_VALUE);
            if (node.g != known) {
                continue;
            }
            if (node.key == goalKey) {
                return node.g;
            }

            int[] state = unpack(node.key, bits, components.size());
            for (int move = 0; move < 4; move++) {
                int[] next = new int[state.length];
                boolean changed = false;
                for (int i = 0; i < state.length; i++) {
                    next[i] = components.get(i).transitions[state[i]][move];
                    changed |= next[i] != state[i];
                }
                if (!changed) {
                    continue;
                }
                long nextKey = pack(next, bits);
                int ng = node.g + 1;
                int prev = best.getOrDefault(nextKey, Integer.MAX_VALUE);
                if (ng < prev) {
                    best.put(nextKey, ng);
                    pq.add(new Node(nextKey, ng, ng + heuristic(next, goalDistance)));
                }
            }
        }

        throw new IllegalStateException("No solution found for region");
    }

    private int[][] goalDistanceTables(List<Component> components) {
        int[][] tables = new int[components.size()][];
        for (int i = 0; i < components.size(); i++) {
            Component component = components.get(i);
            int n = component.transitions.length;
            int[] dist = new int[n];
            Arrays.fill(dist, Integer.MAX_VALUE);
            Queue<Integer> queue = new ArrayDeque<>();
            dist[component.goal] = 0;
            queue.add(component.goal);

            while (!queue.isEmpty()) {
                int cur = queue.poll();
                int nd = dist[cur] + 1;
                // reverse transitions: find predecessors
                for (int prev = 0; prev < n; prev++) {
                    for (int move = 0; move < 4; move++) {
                        if (component.transitions[prev][move] == cur && dist[prev] == Integer.MAX_VALUE) {
                            dist[prev] = nd;
                            queue.add(prev);
                            break;
                        }
                    }
                }
            }
            tables[i] = dist;
        }
        return tables;
    }

    private int heuristic(int[] state, int[][] goalDistance) {
        int h = 0;
        for (int i = 0; i < state.length; i++) {
            int d = goalDistance[i][state[i]];
            if (d > h) {
                h = d;
            }
        }
        return h;
    }

    private long pack(int[] state, int[] bits) {
        long key = 0;
        int shift = 0;
        for (int i = 0; i < state.length; i++) {
            key |= ((long) state[i]) << shift;
            shift += bits[i];
        }
        return key;
    }

    private int[] unpack(long key, int[] bits, int size) {
        int[] state = new int[size];
        int shift = 0;
        for (int i = 0; i < size; i++) {
            int mask = (1 << bits[i]) - 1;
            state[i] = (int) ((key >>> shift) & mask);
            shift += bits[i];
        }
        return state;
    }

    private static final class Node {
        final long key;
        final int g;
        final int f;

        Node(long key, int g, int f) {
            this.key = key;
            this.g = g;
            this.f = f;
        }
    }

    private List<Component> components(char[][] grid) {
        int height = grid.length;
        int width = grid[0].length;
        boolean[][] seen = new boolean[height][width];
        List<Component> components = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (grid[y][x] == '#' || seen[y][x]) {
                    continue;
                }
                List<Loc> cells = new ArrayList<>();
                Queue<Loc> queue = new ArrayDeque<>();
                Loc startCell = new Loc(x, y);
                queue.add(startCell);
                seen[y][x] = true;
                while (!queue.isEmpty()) {
                    Loc cur = queue.poll();
                    cells.add(cur);
                    for (int dir = 0; dir < 4; dir++) {
                        int nx = cur.intX() + DX[dir];
                        int ny = cur.intY() + DY[dir];
                        if (nx < 0 || nx >= width || ny < 0 || ny >= height || seen[ny][nx] || grid[ny][nx] == '#') {
                            continue;
                        }
                        seen[ny][nx] = true;
                        queue.add(new Loc(nx, ny));
                    }
                }
                components.add(buildComponent(grid, cells));
            }
        }

        return components;
    }

    private Component buildComponent(char[][] grid, List<Loc> cells) {
        cells.sort((a, b) -> {
            int cmp = Long.compare(a.y, b.y);
            return cmp != 0 ? cmp : Long.compare(a.x, b.x);
        });

        Map<Long, Integer> indexByPos = new HashMap<>();
        for (int i = 0; i < cells.size(); i++) {
            Loc cell = cells.get(i);
            indexByPos.put(key(cell.intX(), cell.intY()), i);
        }

        int start = -1;
        int goal = -1;
        int[][] transitions = new int[cells.size()][4];
        for (int i = 0; i < cells.size(); i++) {
            Loc cell = cells.get(i);
            char c = grid[cell.intY()][cell.intX()];
            if (c == '@') {
                start = i;
            } else if (c == 'S') {
                goal = i;
            }

            // move order must match U,D,L,R
            transitions[i][0] = transition(indexByPos, i, cell.intX(), cell.intY() - 1); // U
            transitions[i][1] = transition(indexByPos, i, cell.intX(), cell.intY() + 1); // D
            transitions[i][2] = transition(indexByPos, i, cell.intX() - 1, cell.intY()); // L
            transitions[i][3] = transition(indexByPos, i, cell.intX() + 1, cell.intY()); // R
        }

        if (start < 0 || goal < 0) {
            throw new IllegalStateException("Component missing robot or shelter");
        }
        return new Component(start, goal, transitions);
    }

    private int transition(Map<Long, Integer> indexByPos, int current, int nx, int ny) {
        Integer next = indexByPos.get(key(nx, ny));
        return next != null ? next : current;
    }

    private long key(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }

    private static final class Component {
        final int start;
        final int goal;
        final int[][] transitions;

        Component(int start, int goal, int[][] transitions) {
            this.start = start;
            this.goal = goal;
            this.transitions = transitions;
        }
    }

    private static final class StateKey {
        final int[] state;
        final int hash;

        StateKey(int[] state) {
            this.state = state.clone();
            this.hash = Arrays.hashCode(this.state);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StateKey other)) return false;
            return Arrays.equals(state, other.state);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}
