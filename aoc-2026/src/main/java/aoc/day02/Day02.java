package aoc.day02;

import aoc.Day2026;

public class Day02 extends Day2026 {

    private static final String COLORS = "roygbv";

    private final String program;

    public Day02() {
        super(2, "Fulminating Farmland");
        this.program = day().replaceAll("\\s+", "");
    }

    @Override
    public Object part1() {
        int position = 0;
        long distance = 0L;

        for (int i = 0; i < program.length(); i++) {
            int target = COLORS.indexOf(program.charAt(i));
            int step = (target - position + COLORS.length()) % COLORS.length();
            if (step == 0) {
                step = COLORS.length();
            }
            distance += step;
            position = target;
        }

        return distance;
    }

    @Override
    public Object part2() {
        int[] remaining = new int[COLORS.length()];
        for (int i = 0; i < program.length(); i++) {
            remaining[COLORS.indexOf(program.charAt(i))]++;
        }

        int position = 0;
        long distance = 0L;
        int total = program.length();

        for (int used = 0; used < total; used++) {
            int bestColor = -1;
            int bestStep = -1;
            for (int step = COLORS.length(); step >= 1; step--) {
                int color = (position + step) % COLORS.length();
                if (remaining[color] > 0) {
                    bestColor = color;
                    bestStep = step;
                    break;
                }
            }

            remaining[bestColor]--;
            distance += bestStep;
            position = bestColor;
        }

        return distance;
    }
}
