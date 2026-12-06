package ru.kuklev.service.coordinator.util;

import org.apache.commons.lang3.math.NumberUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class MatrixSorter {

    private MatrixSorter() {
    }

    public static List<int[][]> split(int[][] matrix, int nodes) {
        List<int[][]> parts = new ArrayList<>(nodes);
        int offset = 0;
        for (int i = 0; i < nodes; i++) {
            int count = matrix.length / nodes + (i < matrix.length % nodes ? 1 : 0);
            parts.add(Arrays.copyOfRange(matrix, offset, offset + count));
            offset += count;
        }
        return parts;
    }

    public static void sort(int[][] matrix) {
        Arrays.sort(matrix, Comparator.comparingInt(NumberUtils::min));
    }

    public static int[][] mergeAll(List<int[][]> parts) {
        int[][] merged = parts.getFirst();
        for (int i = 1; i < parts.size(); i++) {
            merged = merge(merged, parts.get(i));
        }
        return merged;
    }

    public static int[][] merge(int[][] left, int[][] right) {
        int[][] merged = new int[left.length + right.length][];
        int[] leftMinima = Arrays.stream(left).mapToInt(NumberUtils::min).toArray();
        int[] rightMinima = Arrays.stream(right).mapToInt(NumberUtils::min).toArray();
        int first = 0;
        int second = 0;
        while (first < left.length && second < right.length) {
            int position = first + second;
            if (leftMinima[first] <= rightMinima[second]) {
                merged[position] = left[first++];
            } else {
                merged[position] = right[second++];
            }
        }
        int position = first + second;
        int leftRemaining = left.length - first;
        System.arraycopy(left, first, merged, position, leftRemaining);
        System.arraycopy(right, second, merged, position + leftRemaining, right.length - second);
        return merged;
    }
}
