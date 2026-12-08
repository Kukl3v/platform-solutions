package ru.kuklev.util;

import java.util.Arrays;
import java.util.StringJoiner;

public final class MatrixUtils {
    private static final int MATRIX_MAX_PART = 10;

    private MatrixUtils() {
    }

    public static String formatPartial(int[][] matrix) {
        StringJoiner fragment = new StringJoiner(System.lineSeparator());
        int[] rowValues = new int[Math.min(matrix.length, MATRIX_MAX_PART)];
        for (int row = 0; row < Math.min(matrix[0].length, MATRIX_MAX_PART); row++) {
            for (int col = 0; col < rowValues.length; col++) {
                rowValues[col] = matrix[col][row];
            }
            fragment.add(Arrays.toString(rowValues));
        }
        return fragment.toString();
    }
}
