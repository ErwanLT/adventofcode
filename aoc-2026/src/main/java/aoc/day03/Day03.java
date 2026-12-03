package aoc.day03;

import aoc.Day2026;

import java.util.ArrayList;
import java.util.List;

public class Day03 extends Day2026 {

    private final char[][] grid;

    public Day03() {
        super(3, "Foggy Forest");
        this.grid = dayGrid();
    }

    @Override
    public Object part1() {
        long squares = 0L;
        int rows = grid.length;

        for (int r1 = 0; r1 < rows; r1++) {
            for (int r2 = r1 + 1; r2 < rows; r2++) {
                int side = r2 - r1;
                List<Integer> columns = new ArrayList<>();
                for (int c = 0; c < grid[r1].length; c++) {
                    if (grid[r1][c] == '#' && grid[r2][c] == '#') {
                        columns.add(c);
                    }
                }
                for (int i = 0; i < columns.size(); i++) {
                    int c1 = columns.get(i);
                    for (int j = i + 1; j < columns.size(); j++) {
                        if (columns.get(j) - c1 == side) {
                            squares++;
                        }
                    }
                }
            }
        }

        return squares;
    }

    @Override
    public Object part2() {
        List<int[]> trees = new ArrayList<>();
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length; c++) {
                if (grid[r][c] == '#') {
                    trees.add(new int[] {r, c});
                }
            }
        }

        long count = 0L;
        for (int i = 0; i < trees.size(); i++) {
            int[] p1 = trees.get(i);
            for (int j = i + 1; j < trees.size(); j++) {
                int[] p2 = trees.get(j);
                int dr = p2[0] - p1[0];
                int dc = p2[1] - p1[1];

                int r3 = p2[0] - dc;
                int c3 = p2[1] + dr;
                int r4 = p1[0] - dc;
                int c4 = p1[1] + dr;
                if (isTree(r3, c3) && isTree(r4, c4)) {
                    count++;
                }

                r3 = p2[0] + dc;
                c3 = p2[1] - dr;
                r4 = p1[0] + dc;
                c4 = p1[1] - dr;
                if (isTree(r3, c3) && isTree(r4, c4)) {
                    count++;
                }
            }
        }

        return count / 4;
    }

    private boolean isTree(int r, int c) {
        return r >= 0 && r < grid.length && c >= 0 && c < grid[r].length && grid[r][c] == '#';
    }
}
