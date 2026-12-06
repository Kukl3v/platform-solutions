package ru.kuklev.service.coordinator.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatrixSorterTest {

    @Test
    void mergesTwoPartsStably() {
        int[] first = {6, -2};
        int[] second = {-2, 8};
        int[] third = {4, 1};
        int[] fourth = {3, 5};

        assertArrayEquals(new int[][]{first, second, third, fourth},
                MatrixSorter.merge(new int[][]{first, fourth}, new int[][]{second, third}));
    }

    @Test
    void sortsUnevenPartsAndMergesAllColumns() {
        int[][] original = {{5, 1}, {6, -2}, {7, 0}, {-2, 9}, {4, -7}, {4, 1}, {6, -2}};
        int[][] expected = {{4, -7}, {6, -2}, {-2, 9}, {6, -2}, {7, 0}, {5, 1}, {4, 1}};

        var parts = MatrixSorter.split(original, 3);
        assertArrayEquals(new int[]{3, 2, 2}, parts.stream().mapToInt(part -> part.length).toArray());
        parts.forEach(MatrixSorter::sort);

        int[][] sorted = MatrixSorter.mergeAll(parts);
        assertArrayEquals(expected, sorted);
        assertTrue(MatrixUtils.isCorrect(original, sorted));
        assertArrayEquals(new int[][]{{5, 6, 7, -2, 4, 4, 6}, {1, -2, 0, 9, -7, 1, -2}},
                MatrixUtils.preview(original));
    }

    @Test
    void checksColumnContentsAndMultiplicity() {
        int[][] original = {{-2, 6}, {-2, 7}, {-2, 6}};
        int[][] changed = {{-2, 6}, {-2, 7}, {-2, 7}};
        int[][] reversedContents = {{6, -2}, {-2, 7}, {-2, 6}};

        assertFalse(MatrixUtils.isCorrect(original, changed));
        assertFalse(MatrixUtils.isCorrect(original, reversedContents));
        assertFalse(MatrixUtils.isCorrect(new int[][]{{1}, {-1}}, new int[][]{{1}, {-1}}));
    }

    @Test
    void generatesInclusiveIntegerBounds() {
        assertArrayEquals(new int[][]{{Integer.MAX_VALUE, Integer.MAX_VALUE}},
                MatrixUtils.generate(2, 1, Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertArrayEquals(new int[][]{{Integer.MIN_VALUE}},
                MatrixUtils.generate(1, 1, Integer.MIN_VALUE, Integer.MIN_VALUE));
    }
}
