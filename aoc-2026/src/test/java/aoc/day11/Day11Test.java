package aoc.day11;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day11Test {

    @Test
    void examplePart1() {
        Day11 day = new Day11();
        day.setExample(1);
        assertEquals(3545L, day.part1());
    }

    @Test
    void examplePart2() {
        Day11 day = new Day11();
        day.setExample(1);
        assertEquals(40L, day.part2());
    }
}
