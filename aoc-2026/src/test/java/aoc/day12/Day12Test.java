package aoc.day12;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day12Test {

    @Test
    void examplePart1() {
        Day12 day = new Day12();
        day.setExample(1);
        assertEquals(19472200L, day.part1());
    }
}
