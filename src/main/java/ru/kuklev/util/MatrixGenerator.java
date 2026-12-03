package ru.kuklev.util;

import jakarta.inject.Singleton;

import java.util.random.RandomGenerator;

@Singleton
public class MatrixGenerator {
    private final RandomGenerator random = RandomGenerator.getDefault();

    public int[] generate(int rows,
                          int cols,
                          int minNum,
                          int maxNum) {

        int[] data = new int[Math.multiplyExact(rows, cols)];

        for (int i = 0; i < data.length; i++) {
            data[i] = random.nextInt(minNum, maxNum + 1);
        }

        return data;
    }
}
