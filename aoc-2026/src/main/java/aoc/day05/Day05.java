package aoc.day05;

import aoc.Day2026;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Day05 extends Day2026 {

    private enum ButtonType {
        APPEND, MULTIPLY, DIVIDE, REPLACE, OCT, BACKSPACE
    }

    private record Button(ButtonType type, int a, int b) {
    }

    private record State(long value, int presses) {
    }

    private final List<Button> buttons;

    public Day05() {
        super(5, "Rhythmic Factory");
        this.buttons = parseButtons(day());
    }

    private List<Button> parseButtons(String input) {
        Pattern pattern = Pattern.compile("\\[([^\\]]+)]");
        Matcher matcher = pattern.matcher(input);
        java.util.ArrayList<Button> parsed = new java.util.ArrayList<>();
        while (matcher.find()) {
            parsed.add(parseButton(matcher.group(1)));
        }
        return parsed;
    }

    private Button parseButton(String token) {
        if (token.equals("oct")) {
            return new Button(ButtonType.OCT, 0, 0);
        }
        if (token.equals("bksp")) {
            return new Button(ButtonType.BACKSPACE, 0, 0);
        }
        if (token.startsWith("*")) {
            return new Button(ButtonType.MULTIPLY, Integer.parseInt(token.substring(1)), 0);
        }
        if (token.startsWith("/")) {
            return new Button(ButtonType.DIVIDE, Integer.parseInt(token.substring(1)), 0);
        }
        if (token.contains("->")) {
            String[] parts = token.split("->");
            return new Button(ButtonType.REPLACE, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        return new Button(ButtonType.APPEND, Integer.parseInt(token), 0);
    }

    @Override
    public Object part1() {
        Set<Long> reachable = new HashSet<>();
        Set<Long> visited = new HashSet<>();
        Queue<State> queue = new ArrayDeque<>();

        queue.add(new State(0L, 0));
        reachable.add(0L);
        visited.add(0L);

        while (!queue.isEmpty()) {
            State current = queue.poll();
            if (current.presses() == 3) {
                continue;
            }
            for (Button button : buttons) {
                long next = apply(button, current.value());
                reachable.add(next);
                int nextPresses = current.presses() + 1;
                if (nextPresses < 3 && visited.add(next)) {
                    queue.add(new State(next, nextPresses));
                }
            }
        }

        long sum = 0L;
        for (long value : reachable) {
            sum = Math.addExact(sum, value);
        }
        return sum;
    }

    private long apply(Button button, long value) {
        return switch (button.type()) {
            case APPEND -> append(value, button.a());
            case MULTIPLY -> Math.multiplyExact(value, button.a());
            case DIVIDE -> value / button.a();
            case REPLACE -> replaceDigits(value, button.a(), button.b());
            case OCT -> Long.parseLong(Long.toOctalString(value));
            case BACKSPACE -> value / 10;
        };
    }

    private long append(long value, int a) {
        String digits = String.valueOf(a);
        if (value == 0) {
            return a;
        }
        return Long.parseLong(value + digits);
    }

    private long replaceDigits(long value, int from, int to) {
        String s = String.valueOf(value);
        String replaced = s.replace(String.valueOf(from), String.valueOf(to));
        return Long.parseLong(replaced);
    }

    @Override
    public Object part2() {
        boolean[] visited = new boolean[10000];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(0);
        visited[0] = true;

        while (!queue.isEmpty()) {
            int current = queue.poll();
            for (Button button : buttons) {
                int next = applyLimited(button, current);
                if (next >= 0 && !visited[next]) {
                    visited[next] = true;
                    queue.add(next);
                }
            }
        }

        long sum = 0L;
        for (int value = 0; value < visited.length; value++) {
            if (visited[value]) {
                sum += value;
            }
        }
        return sum;
    }

    private int applyLimited(Button button, int value) {
        long next = switch (button.type()) {
            case APPEND -> append(value, button.a());
            case MULTIPLY -> (long) value * button.a();
            case DIVIDE -> value / button.a();
            case REPLACE -> replaceDigits(value, button.a(), button.b());
            case OCT -> Long.parseLong(Long.toOctalString(value));
            case BACKSPACE -> value / 10;
        };
        return next >= 0 && next <= 9999 ? (int) next : -1;
    }
}
