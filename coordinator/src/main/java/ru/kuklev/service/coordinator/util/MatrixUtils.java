package ru.kuklev.service.coordinator.util;

import org.apache.commons.lang3.math.NumberUtils;

import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class MatrixUtils {
    private static final int MATRIX_MAX_PART = 10;

    private MatrixUtils() {
    }

    public static int[][] generate(int rows, int columns, int minNum, int maxNum) {
        int[][] matrix = new int[columns][rows];
        ThreadLocalRandom random = ThreadLocalRandom.current();
        long upperBound = (long) maxNum + 1;
        for (int[] column : matrix) {
            for (int row = 0; row < rows; row++) {
                column[row] = (int) random.nextLong(minNum, upperBound);
            }
        }
        return matrix;
    }

    public static int[][] preview(int[][] matrix) {
        int[][] preview = new int[Math.min(matrix[0].length, MATRIX_MAX_PART)]
                [Math.min(matrix.length, MATRIX_MAX_PART)];
        for (int row = 0; row < preview.length; row++) {
            for (int column = 0; column < preview[row].length; column++) {
                preview[row][column] = matrix[column][row];
            }
        }
        return preview;
    }

    public static boolean isCorrect(int[][] original, int[][] sorted) {
        if (original.length != sorted.length) {
            return false;
        }

        Map<IntBuffer, Integer> columnCounts = new HashMap<>();
        for (int[] column : original) {
            columnCounts.merge(IntBuffer.wrap(column), 1, Integer::sum);
        }

        int previousMin = Integer.MIN_VALUE;
        for (int[] column : sorted) {
            int minimum = NumberUtils.min(column);
            IntBuffer key = IntBuffer.wrap(column);
            Integer count = columnCounts.get(key);
            if (minimum < previousMin || count == null) {
                return false;
            }
            if (count == 1) {
                columnCounts.remove(key);
            } else {
                columnCounts.put(key, count - 1);
            }
            previousMin = minimum;
        }
        return columnCounts.isEmpty();
    }
}
