package ru.kuklev.util;

import jakarta.inject.Singleton;

import java.util.concurrent.ThreadLocalRandom;

@Singleton
public class MatrixGenerator {
    public int[][] generate(int rows, int columns, int minNum, int maxNum) {
        int[][] matrix = new int[columns][rows];
        var random = ThreadLocalRandom.current();
        long upperBound = (long) maxNum + 1;
        for (int[] column : matrix) {
            for (int row = 0; row < rows; row++) {
                column[row] = (int) random.nextLong(minNum, upperBound);
            }
        }
        return matrix;
    }
}
