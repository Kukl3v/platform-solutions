package ru.kuklev.service.worker.util;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MatrixSorterTest {
    private final MatrixSorter sorter = new MatrixSorter("worker-test");

    @Test
    void sortsColumnsByMinimumAndPreservesEqualMinimaOrder() {
        int[][] part = {{5, 3}, {8, -2}, {-2, 1}, {4, -5}};
        sorter.sort(part);
        assertArrayEquals(new int[][]{{4, -5}, {8, -2}, {-2, 1}, {5, 3}}, part);
    }

    @Test
    void rejectsMalformedMatrices() {
        int[][][] invalid = {new int[0][], {{1}, {2, 3}}, {{1}, null}, {{}}};
        for (int[][] part : invalid) {
            var error = assertThrows(ResponseStatusException.class, () -> sorter.sort(part));
            assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        }
    }
}
