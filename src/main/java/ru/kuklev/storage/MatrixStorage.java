package ru.kuklev.storage;

import jakarta.inject.Singleton;
import org.apache.commons.lang3.Validate;

import java.util.Objects;

@Singleton
public class MatrixStorage {

    private int[] matrix;

    private int rows;

    private int cols;

    public void save(int[] matrix, int rows, int cols) {
        Objects.requireNonNull(matrix);

        Validate.isTrue(rows > 0 && cols > 0, "Размеры матрицы должны быть положительными");
        Validate.isTrue(matrix.length == Math.multiplyExact(rows, cols), "Некорректный размер массива");

        this.matrix = matrix;
        this.rows = rows;
        this.cols = cols;
    }

    public int[] get() {
        Validate.validState(exists(), "Матрица не сгенерирована");

        return matrix;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int[] copy() {
        return get().clone();
    }

    public boolean exists() {
        return matrix != null;
    }

    public void clear() {
        matrix = null;
        rows = 0;
        cols = 0;
    }
}
