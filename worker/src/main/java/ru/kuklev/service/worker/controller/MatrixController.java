package ru.kuklev.service.worker.controller;

import org.springframework.web.bind.annotation.RestController;
import ru.kuklev.service.worker.util.MatrixSorter;

@RestController
public class MatrixController implements MatrixApi {
    private final MatrixSorter matrixSorter;

    public MatrixController(MatrixSorter matrixSorter) {
        this.matrixSorter = matrixSorter;
    }

    @Override
    public int[][] sort(int[][] matrix) {
        matrixSorter.sort(matrix);
        return matrix;
    }
}
