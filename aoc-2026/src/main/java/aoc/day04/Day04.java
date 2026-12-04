package aoc.day04;

import aoc.Day2026;

import java.util.Arrays;

public class Day04 extends Day2026 {

    private final String[] barcodes;

    public Day04() {
        super(4, "Perilous Pier");
        this.barcodes = dayStream()
                .filter(line -> !line.isBlank())
                .toArray(String[]::new);
    }

    @Override
    public Object part1() {
        long total = 0L;
        for (String barcode : barcodes) {
            total += minInstructions(barcode);
        }
        return total;
    }

    @Override
    public Object part2() {
        String giantBarcode = String.join("", barcodes);
        return minInstructions(giantBarcode);
    }

    private int minInstructions(String barcode) {
        int n = barcode.length();
        for (int period = 1; period <= n; period++) {
            if (canRepeat(barcode, period)) {
                return period;
            }
        }
        return n;
    }

    private boolean canRepeat(String barcode, int period) {
        char[] pattern = new char[period];
        Arrays.fill(pattern, '?');
        for (int i = 0; i < barcode.length(); i++) {
            char c = barcode.charAt(i);
            if (c == '?') {
                continue;
            }
            int idx = i % period;
            if (pattern[idx] == '?') {
                pattern[idx] = c;
            } else if (pattern[idx] != c) {
                return false;
            }
        }
        return true;
    }


}
