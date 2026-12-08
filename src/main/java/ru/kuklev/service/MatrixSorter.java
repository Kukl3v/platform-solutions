package ru.kuklev.service;

import jakarta.inject.Singleton;
import org.apache.ignite.Ignite;
import ru.kuklev.algorithm.MatrixSortTask;

@Singleton
public class MatrixSorter {
    public int[][] sort(Ignite ignite, int[][] matrix) {
        return ignite.compute(ignite.cluster().forServers()).execute(MatrixSortTask.class, matrix);
    }
}
