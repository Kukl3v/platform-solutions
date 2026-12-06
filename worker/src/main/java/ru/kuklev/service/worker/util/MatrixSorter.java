package ru.kuklev.service.worker.util;

import org.apache.commons.lang3.math.NumberUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Comparator;

@Component
public class MatrixSorter {
    private static final Logger LOGGER = LoggerFactory.getLogger(MatrixSorter.class);

    private final String instanceId;

    public MatrixSorter(@Value("${eureka.instance.instance-id}") String instanceId) {
        this.instanceId = instanceId;
    }

    public void sort(int[][] matrix) {
        int rows = matrix.length == 0 || matrix[0] == null ? 0 : matrix[0].length;
        if (rows == 0 || Arrays.stream(matrix).anyMatch(column -> column == null || column.length != rows)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ожидается непустая прямоугольная матрица в формате matrix[column][row]");
        }

        LOGGER.info("Worker {}: начата сортировка части {} × {}", instanceId, rows, matrix.length);
        long startedAt = System.nanoTime();
        Arrays.sort(matrix, Comparator.comparingInt(NumberUtils::min));
        double elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000.0;
        LOGGER.info("Worker {}: сортировка завершена за {} мс", instanceId, elapsedMillis);
    }
}
