package ru.kuklev.util;

import org.apache.commons.lang3.ArrayUtils;

import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


public final class MatrixUtils {

    private MatrixUtils() {
    }

    public static int get(int[] data, int rows, int row, int col) {
        return data[col * rows + row];
    }

    public static void set(int[] data, int rows, int row, int col, int value) {
        data[col * rows + row] = value;
    }

    public static int columnMin(int[] data, int rows, int col) {
        return Arrays.stream(data, col * rows, (col + 1) * rows)
                .min()
                .orElseThrow();
    }

    public static int[] columnMinima(int[] data, int rows) {
        return IntStream.range(0, data.length / rows)
                .map(col -> columnMin(data, rows, col))
                .toArray();
    }

    public static void swapColumns(int[] data, int rows, int first, int second) {
        ArrayUtils.swap(data, first * rows, second * rows, rows);
    }

    public static String formatPartial(int[] data, int rows, int maxPart) {
        int cols = data.length / rows;

        return IntStream.range(0, Math.min(rows, maxPart))
                .mapToObj(row -> Arrays.toString(
                        IntStream.range(0, Math.min(cols, maxPart))
                                .map(col -> get(data, rows, row, col))
                                .toArray()
                ))
                .collect(Collectors.joining("\n"));
    }
}
