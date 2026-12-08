package aoc.day08;

import aoc.Day2026;

import java.util.List;

public class Day08 extends Day2026 {

    private final String seed;
    private final int passwordStart;
    private final int passwordLength;

    public Day08() {
        super(8, "Word Pass");
        List<String> lines = dayStream().toList();
        this.seed = parseValue(lines.get(0));
        this.passwordStart = Integer.parseInt(parseValue(lines.get(1)));
        this.passwordLength = Integer.parseInt(parseValue(lines.get(2)));
    }

    private String parseValue(String line) {
        int idx = line.indexOf(':');
        return line.substring(idx + 1).trim();
    }

    @Override
    public Object part1() {
        return passwordAt(passwordStart);
    }

    @Override
    public Object part2() {
        long shiftedStart = 100_000_000_000_000L + passwordStart;
        return passwordAt(shiftedStart);
    }

    private String passwordAt(long start1Based) {
        StringBuilder out = new StringBuilder(passwordLength);
        for (long i = 0; i < passwordLength; i++) {
            out.append(charAt(start1Based - 1 + i));
        }
        return out.toString();
    }

    private char charAt(long index0Based) {
        long idx = index0Based;
        int l0 = seed.length();
        while (idx >= l0) {
            long m = idx - l0; // offset within appended area
            long n = stepFor(m); // 1-based step number
            long blockStart = l0 + n * (n - 1) / 2;
            long j = idx - blockStart; // offset inside block
            // appended[j] = source[2*n - 2 - j]
            idx = 2 * n - 2 - j;
        }
        return seed.charAt((int) idx);
    }

    private long stepFor(long m) {
        // Find n >= 1 such that n*(n-1)/2 <= m < n*(n+1)/2
        long n = (long) ((Math.sqrt(1.0 + 8.0 * (double) m) - 1.0) / 2.0);
        if (n < 1) {
            n = 1;
        }
        while (n * (n + 1) / 2 <= m) {
            n++;
        }
        while (n > 1 && n * (n - 1) / 2 > m) {
            n--;
        }
        return n;
    }
}
