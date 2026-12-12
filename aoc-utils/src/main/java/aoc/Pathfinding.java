package aoc;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;
import java.util.function.IntPredicate;

public final class Pathfinding {

    private static final int[] DY = {-1, 1, 0, 0};
    private static final int[] DX = {0, 0, -1, 1};

    private Pathfinding() {
    }

    public static long[][] bfsDistances(char[][] grid, int startY, int startX, IntPredicate passable) {
        int height = grid.length;
        int width = grid[0].length;
        long[][] dist = new long[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(dist[y], Long.MAX_VALUE);
        }

        if (!inBounds(startX, startY, width, height) || !passable.test(grid[startY][startX])) {
            return dist;
        }

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        dist[startY][startX] = 0;
        queue.add(new int[]{startY, startX});

        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            int y = current[0];
            int x = current[1];
            long nextDist = dist[y][x] + 1;
            for (int dir = 0; dir < 4; dir++) {
                int ny = y + DY[dir];
                int nx = x + DX[dir];
                if (!inBounds(nx, ny, width, height) || dist[ny][nx] != Long.MAX_VALUE || !passable.test(grid[ny][nx])) {
                    continue;
                }
                dist[ny][nx] = nextDist;
                queue.add(new int[]{ny, nx});
            }
        }
        return dist;
    }

    private static boolean inBounds(int x, int y, int width, int height) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
}
