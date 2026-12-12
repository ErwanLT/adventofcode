package aoc.day10;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day10Test {

    @Test
    void examplePart1() {
        Day10 day = new Day10();
        day.setExample(1);
        assertEquals(48384L, day.part1());
    }

    @Test
    void examplePart2() {
        Day10 day = new Day10();
        day.setExample(1);
        assertEquals(11424L, day.part2());
    }
}
