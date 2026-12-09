package aoc.day09;

import aoc.Day2026;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class Day09 extends Day2026 {

    private static final char[] SHAPES = {'|', '-', 'F', '7', 'L', 'J'};
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DY = {-1, 0, 1, 0};

    private final char[][] grid;
    private final int height;
    private final int width;

    public Day09() {
        super(9, "Peaceful Parlor");
        this.grid = dayGrid();
        this.height = grid.length;
        this.width = grid[0].length;
    }

    @Override
    public Object part1() {
        List<Character>[][] candidates = deduceCandidates();

        long total = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (candidates[y][x].size() == 1) {
                    total += (long) baseTime(candidates[y][x].get(0)) * positionFactor(x, y);
                }
            }
        }
        return total;
    }

    private List<Character>[][] deduceCandidates() {
        List<Character>[][] candidates = buildCandidates();
        propagate(candidates);
        return candidates;
    }

    private void propagate(List<Character>[][] candidates) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (grid[y][x] == '#' || candidates[y][x].size() <= 1) {
                        continue;
                    }
                    List<Character> next = new ArrayList<>();
                    for (char shape : candidates[y][x]) {
                        if (isCompatible(shape, x, y, candidates)) {
                            next.add(shape);
                        }
                    }
                    if (next.size() != candidates[y][x].size()) {
                        candidates[y][x] = next;
                        changed = true;
                    }
                }
            }
        }
    }

    private List<Character>[][] buildCandidates() {
        @SuppressWarnings("unchecked")
        List<Character>[][] candidates = new List[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = grid[y][x];
                if (c == '#') {
                    candidates[y][x] = List.of();
                } else if (c == '.') {
                    List<Character> list = new ArrayList<>();
                    for (char shape : SHAPES) {
                        list.add(shape);
                    }
                    candidates[y][x] = list;
                } else {
                    candidates[y][x] = new ArrayList<>(List.of(c));
                }
            }
        }
        return candidates;
    }

    private boolean isCompatible(char shape, int x, int y, List<Character>[][] candidates) {
        for (int dir = 0; dir < 4; dir++) {
            int nx = x + DX[dir];
            int ny = y + DY[dir];
            boolean need = connects(shape, dir);

            if (nx < 0 || nx >= width || ny < 0 || ny >= height || grid[ny][nx] == '#') {
                if (need) {
                    return false;
                }
                continue;
            }

            int opp = (dir + 2) % 4;
            boolean canConnect = false;
            boolean canNotConnect = false;
            List<Character> neighborCandidates = candidates[ny][nx];
            for (char nc : neighborCandidates) {
                if (connects(nc, opp)) {
                    canConnect = true;
                } else {
                    canNotConnect = true;
                }
            }

            if (need && !canConnect) {
                return false;
            }
            if (!need && !canNotConnect) {
                return false;
            }
        }
        return true;
    }

    private boolean connects(char shape, int dir) {
        return switch (shape) {
            case '|' -> dir == 0 || dir == 2;
            case '-' -> dir == 1 || dir == 3;
            case 'F' -> dir == 1 || dir == 2;
            case '7' -> dir == 2 || dir == 3;
            case 'L' -> dir == 0 || dir == 1;
            case 'J' -> dir == 0 || dir == 3;
            default -> false;
        };
    }

    private int baseTime(char shape) {
        return switch (shape) {
            case '|' -> 2;
            case '-' -> 3;
            case 'F' -> 5;
            case '7' -> 7;
            case 'L' -> 11;
            case 'J' -> 13;
            default -> throw new IllegalArgumentException("Unknown shape: " + shape);
        };
    }

    private int positionFactor(int x, int y) {
        return 1 + y + 1000 * x;
    }

    @Override
    public Object part2() {
        List<Character>[][] candidates = deduceCandidates();
        char[][] solution = new char[height][width];
        int unknown = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                solution[y][x] = grid[y][x];
                if (solution[y][x] == '.') {
                    unknown++;
                }
            }
        }

        final boolean[] result = new boolean[1];
        final int unknownCount = unknown;
        Thread solverThread = new Thread(null, () -> result[0] = solve(solution, candidates, unknownCount), "day09-solver", 32L * 1024 * 1024);
        solverThread.start();
        try {
            solverThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", e);
        }

        if (!result[0]) {
            throw new IllegalStateException("No solution found");
        }

        long total = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = solution[y][x];
                if (c != '#' && c != '.') {
                    total += (long) baseTime(c) * positionFactor(x, y);
                }
            }
        }
        return total;
    }

    private boolean solve(char[][] board, List<Character>[][] candidates, int unknown) {
        PropagationResult pr = propagateForced(board, candidates);
        if (pr.contradiction) {
            undo(board, pr.placed);
            return false;
        }

        int remainingUnknown = unknown - pr.placed.size();
        if (remainingUnknown == 0) {
            boolean ok = isValidComplete(board);
            if (!ok) {
                undo(board, pr.placed);
            }
            return ok;
        }

        if (!isPartiallyValid(board)) {
            undo(board, pr.placed);
            return false;
        }

        int bestX = -1;
        int bestY = -1;
        int bestCount = Integer.MAX_VALUE;
        List<Character> bestOpts = null;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (board[y][x] != '.') {
                    continue;
                }
                List<Character> opts = optionsFor(board, candidates, x, y);
                if (opts.isEmpty()) {
                    undo(board, pr.placed);
                    return false;
                }
                if (opts.size() < bestCount) {
                    bestCount = opts.size();
                    bestX = x;
                    bestY = y;
                    bestOpts = opts;
                    if (bestCount == 1) {
                        break;
                    }
                }
            }
            if (bestCount == 1) {
                break;
            }
        }

        if (bestX == -1) {
            boolean ok = isValidComplete(board);
            if (!ok) {
                undo(board, pr.placed);
            }
            return ok;
        }

        for (char shape : bestOpts) {
            board[bestY][bestX] = shape;
            if (solve(board, candidates, remainingUnknown - 1)) {
                return true;
            }
            board[bestY][bestX] = '.';
        }

        undo(board, pr.placed);
        return false;
    }

    private static final class PropagationResult {
        final List<int[]> placed = new ArrayList<>();
        boolean contradiction;
    }

    private PropagationResult propagateForced(char[][] board, List<Character>[][] candidates) {
        PropagationResult result = new PropagationResult();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (board[y][x] != '.') {
                        continue;
                    }
                    List<Character> opts = optionsFor(board, candidates, x, y);
                    if (opts.isEmpty()) {
                        result.contradiction = true;
                        return result;
                    }
                    if (opts.size() == 1) {
                        board[y][x] = opts.get(0);
                        result.placed.add(new int[]{x, y});
                        changed = true;
                    }
                }
            }
        }
        return result;
    }

    private void undo(char[][] board, List<int[]> placed) {
        for (int[] p : placed) {
            board[p[1]][p[0]] = '.';
        }
    }

    private List<Character> optionsFor(char[][] board, List<Character>[][] candidates, int x, int y) {
        List<Character> opts = new ArrayList<>(4);
        for (char shape : candidates[y][x]) {
            if (canPlace(board, shape, x, y)) {
                opts.add(shape);
            }
        }
        return opts;
    }

    private boolean canPlace(char[][] board, char shape, int x, int y) {
        for (int dir = 0; dir < 4; dir++) {
            int nx = x + DX[dir];
            int ny = y + DY[dir];
            boolean need = connects(shape, dir);
            if (nx < 0 || nx >= width || ny < 0 || ny >= height || board[ny][nx] == '#') {
                if (need) {
                    return false;
                }
                continue;
            }
            char nc = board[ny][nx];
            if (nc != '.') {
                boolean neighborConnects = connects(nc, (dir + 2) % 4);
                if (need != neighborConnects) {
                    return false;
                }
            }
        }
        // quick local degree feasibility for neighbors is handled by partial validation / propagation
        return true;
    }

    private boolean isPartiallyValid(char[][] board) {
        int traceCount = 0;
        int startX = -1;
        int startY = -1;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = board[y][x];
                if (c == '#' || c == '.') {
                    continue;
                }
                traceCount++;
                if (startX == -1) {
                    startX = x;
                    startY = y;
                }

                int connected = 0;
                int unknown = 0;
                for (int dir = 0; dir < 4; dir++) {
                    int nx = x + DX[dir];
                    int ny = y + DY[dir];
                    boolean need = connects(c, dir);
                    if (nx < 0 || nx >= width || ny < 0 || ny >= height || board[ny][nx] == '#') {
                        if (need) {
                            return false;
                        }
                        continue;
                    }
                    char nc = board[ny][nx];
                    if (nc == '.') {
                        if (need) {
                            unknown++;
                        }
                    } else {
                        boolean neighborConnects = connects(nc, (dir + 2) % 4);
                        if (need && neighborConnects) {
                            connected++;
                        } else if (need != neighborConnects) {
                            return false;
                        }
                    }
                }
                if (connected + unknown < 2 || connected > 2) {
                    return false;
                }
                if (unknown == 0 && connected != 2) {
                    return false;
                }
            }
        }

        if (traceCount == 0) {
            return true;
        }

        boolean hasUnknown = false;
        for (int y = 0; y < height && !hasUnknown; y++) {
            for (int x = 0; x < width; x++) {
                if (board[y][x] == '.') {
                    hasUnknown = true;
                    break;
                }
            }
        }

        if (!hasUnknown) {
            return isSingleClosedLoop(board, startX, startY, traceCount);
        }

        // For partial boards: reject only a component that is already a closed loop
        // while other traces/unknowns remain.
        boolean[][] seen = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = board[y][x];
                if (c == '#' || c == '.' || seen[y][x]) {
                    continue;
                }
                // BFS component
                Queue<int[]> q = new ArrayDeque<>();
                q.add(new int[]{x, y});
                seen[y][x] = true;
                int compSize = 0;
                boolean open = false;
                while (!q.isEmpty()) {
                    int[] cur = q.poll();
                    compSize++;
                    int cx = cur[0];
                    int cy = cur[1];
                    char cc = board[cy][cx];
                    for (int dir = 0; dir < 4; dir++) {
                        if (!connects(cc, dir)) {
                            continue;
                        }
                        int nx = cx + DX[dir];
                        int ny = cy + DY[dir];
                        if (nx < 0 || nx >= width || ny < 0 || ny >= height) {
                            continue;
                        }
                        char nc = board[ny][nx];
                        if (nc == '.') {
                            open = true;
                            continue;
                        }
                        if (nc == '#') {
                            continue;
                        }
                        if (!seen[ny][nx]) {
                            seen[ny][nx] = true;
                            q.add(new int[]{nx, ny});
                        }
                    }
                }
                if (!open && compSize > 0) {
                    // Closed component too early (there are still unknowns elsewhere).
                    return false;
                }
            }
        }

        return true;
    }

    private boolean isSingleClosedLoop(char[][] board, int startX, int startY, int traceCount) {
        boolean[][] seen = new boolean[height][width];
        Queue<int[]> q = new ArrayDeque<>();
        q.add(new int[]{startX, startY});
        seen[startY][startX] = true;
        int visited = 0;
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            visited++;
            int cx = cur[0];
            int cy = cur[1];
            char c = board[cy][cx];
            for (int dir = 0; dir < 4; dir++) {
                if (!connects(c, dir)) {
                    continue;
                }
                int nx = cx + DX[dir];
                int ny = cy + DY[dir];
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) {
                    continue;
                }
                char nc = board[ny][nx];
                if (nc == '#' || nc == '.') {
                    continue;
                }
                if (!connects(nc, (dir + 2) % 4)) {
                    continue;
                }
                if (!seen[ny][nx]) {
                    seen[ny][nx] = true;
                    q.add(new int[]{nx, ny});
                }
            }
        }
        return visited == traceCount;
    }

    private boolean isValidComplete(char[][] board) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (board[y][x] == '.') {
                    return false;
                }
            }
        }
        return isPartiallyValid(board);
    }
}
