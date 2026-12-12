package aoc.day12;

import aoc.Day2026;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;

public class Day12 extends Day2026 {

    private static final long INF = Long.MAX_VALUE / 4;
    private static final int UP = 0;
    private static final int DOWN = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;
    private static final int[] DY = {-1, 1, 0, 0};
    private static final int[] DX = {0, 0, -1, 1};
    private static final int PORTS = 4;

    private final Map<Character, Room> rooms = new HashMap<>();

    public Day12() {
        super(12, "Unfathomable Workshop");
        parseRooms();
    }

    @Override
    public Object part1() {
        Map<Character, long[]> distances = levelZeroDistances();
        for (int level = 1; level <= 8; level++) {
            distances = nextLevelDistances(distances);
        }
        return leftToRightDistance(rooms.get('T').recursive, distances);
    }

    private Map<Character, long[]> levelZeroDistances() {
        Map<Character, long[]> result = new HashMap<>();
        for (Map.Entry<Character, Room> entry : rooms.entrySet()) {
            result.put(entry.getKey(), computeMundaneDistances(entry.getValue().mundane));
        }
        return result;
    }

    private long[] computeMundaneDistances(char[][] grid) {
        int n = grid.length;
        int mid = n / 2;
        int[][] portPoints = {{0, mid}, {n - 1, mid}, {mid, 0}, {mid, n - 1}};

        long[] distances = new long[PORTS * PORTS];
        Arrays.fill(distances, INF);
        for (int from = 0; from < PORTS; from++) {
            long[][] dist = bfs(grid, portPoints[from][0], portPoints[from][1]);
            for (int to = 0; to < PORTS; to++) {
                distances[from * PORTS + to] = dist[portPoints[to][0]][portPoints[to][1]];
            }
        }
        return distances;
    }

    private long[][] bfs(char[][] grid, int startY, int startX) {
        int n = grid.length;
        long[][] dist = new long[n][n];
        for (int y = 0; y < n; y++) {
            Arrays.fill(dist[y], INF);
        }
        Queue<int[]> queue = new ArrayDeque<>();
        dist[startY][startX] = 0;
        queue.add(new int[]{startY, startX});

        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int y = cur[0];
            int x = cur[1];
            long nd = dist[y][x] + 1;
            for (int dir = 0; dir < 4; dir++) {
                int ny = y + DY[dir];
                int nx = x + DX[dir];
                if (ny < 0 || ny >= n || nx < 0 || nx >= n || grid[ny][nx] == '#' || dist[ny][nx] != INF) {
                    continue;
                }
                dist[ny][nx] = nd;
                queue.add(new int[]{ny, nx});
            }
        }
        return dist;
    }

    private Map<Character, long[]> nextLevelDistances(Map<Character, long[]> childDistances) {
        Map<Character, long[]> result = new HashMap<>();
        for (Map.Entry<Character, Room> entry : rooms.entrySet()) {
            result.put(entry.getKey(), computeTemplateDistances(entry.getValue().recursive, childDistances));
        }
        return result;
    }

    private long[] computeTemplateDistances(char[][] template, Map<Character, long[]> childDistances) {
        int n = template.length;
        int mid = n / 2;
        int[] external = {
                nodeId(0, mid, UP, n),
                nodeId(n - 1, mid, DOWN, n),
                nodeId(mid, 0, LEFT, n),
                nodeId(mid, n - 1, RIGHT, n)
        };

        long[] result = new long[PORTS * PORTS];
        Arrays.fill(result, INF);
        for (int from = 0; from < PORTS; from++) {
            long[] dist = dijkstra(template, childDistances, external[from], null);
            for (int to = 0; to < PORTS; to++) {
                result[from * PORTS + to] = dist[external[to]];
            }
        }
        return result;
    }

    private long leftToRightDistance(char[][] template, Map<Character, long[]> childDistances) {
        int n = template.length;
        boolean[] sources = new boolean[n * n * PORTS];
        for (int y = 0; y < n; y++) {
            sources[nodeId(y, 0, LEFT, n)] = true;
        }

        long[] dist = dijkstra(template, childDistances, -1, sources);
        long best = INF;
        for (int y = 0; y < n; y++) {
            best = Math.min(best, dist[nodeId(y, n - 1, RIGHT, n)]);
        }
        return best;
    }

    private long[] dijkstra(char[][] template, Map<Character, long[]> childDistances, int source, boolean[] sources) {
        int n = template.length;
        int total = n * n * PORTS;
        long[] dist = new long[total];
        Arrays.fill(dist, INF);
        PriorityQueue<long[]> pq = new PriorityQueue<>((a, b) -> Long.compare(a[0], b[0]));

        if (source >= 0) {
            dist[source] = 0;
            pq.add(new long[]{0, source});
        } else {
            for (int i = 0; i < total; i++) {
                if (sources[i]) {
                    dist[i] = 0;
                    pq.add(new long[]{0, i});
                }
            }
        }

        while (!pq.isEmpty()) {
            long[] cur = pq.poll();
            long d = cur[0];
            int id = (int) cur[1];
            if (d != dist[id]) {
                continue;
            }

            int port = id % PORTS;
            int rest = id / PORTS;
            int x = rest % n;
            int y = rest / n;
            char roomName = template[y][x];
            long[] child = childDistances.get(roomName);
            if (child == null) {
                throw new IllegalStateException("Unknown room: " + roomName);
            }

            for (int toPort = 0; toPort < PORTS; toPort++) {
                if (toPort == port) {
                    continue;
                }
                long nd = d + child[port * PORTS + toPort];
                if (nd < dist[nodeId(y, x, toPort, n)]) {
                    int toId = nodeId(y, x, toPort, n);
                    dist[toId] = nd;
                    pq.add(new long[]{nd, toId});
                }
            }

            int ny = y + DY[port];
            int nx = x + DX[port];
            if (ny >= 0 && ny < n && nx >= 0 && nx < n) {
                int toPort = opposite(port);
                int toId = nodeId(ny, nx, toPort, n);
                long nd = d + 1;
                if (nd < dist[toId]) {
                    dist[toId] = nd;
                    pq.add(new long[]{nd, toId});
                }
            }
        }

        return dist;
    }

    private int nodeId(int y, int x, int port, int n) {
        return (y * n + x) * PORTS + port;
    }

    private int opposite(int port) {
        return switch (port) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
            default -> throw new IllegalArgumentException("Unknown port: " + port);
        };
    }

    private void parseRooms() {
        List<String> lines = dayStream().toList();
        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.startsWith("Room \"")) {
                char name = line.charAt(line.indexOf('"') + 1);
                i++;
                while (i < lines.size() && lines.get(i).isEmpty()) {
                    i++;
                }
                List<String> recursive = new ArrayList<>();
                while (i < lines.size() && !lines.get(i).isEmpty() && !lines.get(i).startsWith("Room \"")) {
                    String row = lines.get(i);
                    if (isMundaneRow(row)) {
                        break;
                    }
                    recursive.add(row);
                    i++;
                }
                while (i < lines.size() && lines.get(i).isEmpty()) {
                    i++;
                }
                List<String> mundane = new ArrayList<>();
                while (i < lines.size() && !lines.get(i).isEmpty() && !lines.get(i).startsWith("Room \"")) {
                    mundane.add(lines.get(i));
                    i++;
                }
                rooms.put(name, new Room(toGrid(recursive), toGrid(mundane)));
            } else {
                i++;
            }
        }
    }

    private boolean isMundaneRow(String row) {
        for (int i = 0; i < row.length(); i++) {
            char c = row.charAt(i);
            if (c != '#' && c != '.') {
                return false;
            }
        }
        return true;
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
        return "Merry Christmass";
    }

    private record Room(char[][] recursive, char[][] mundane) {
    }
}
