package ru.kuklev.service;

import jakarta.inject.Singleton;
import mpi.MPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.kuklev.storage.MatrixStorage;
import ru.kuklev.util.MatrixGenerator;
import ru.kuklev.util.MatrixSorter;
import ru.kuklev.util.MatrixUtils;
import ru.kuklev.util.MpiContext;

@Singleton
public class MatrixService {
    private final MatrixGenerator generator;
    private final MatrixStorage storage;
    private final MpiContext context;
    private final MatrixSorter sorter;

    private static final Logger LOGGER = LoggerFactory.getLogger(MatrixService.class);

    public MatrixService(MatrixGenerator generator,
                         MatrixStorage storage,
                         MpiContext context,
                         MatrixSorter sorter) {
        this.generator = generator;
        this.storage = storage;
        this.context = context;
        this.sorter = sorter;
    }

    public void execute(int rows, int columns, int minNum, int maxNum) throws MPIException {
        generateMatrix(rows, columns, minNum, maxNum);

        int[] matrix = storage.get();

        if (context.isMaster()) {
            LOGGER.info("Изначальная матрица:\n{}", MatrixUtils.formatPartial(matrix, storage.getRows(), 10));
        }

        sorter.sort(matrix, storage.getRows(), storage.getCols());

        if (context.isMaster()) {
            LOGGER.info("Отсортированная матрица:\n{}", MatrixUtils.formatPartial(matrix, storage.getRows(), 10));
        }
    }

    public void generateMatrix(int rows, int columns, int minNum, int maxNum) {
        storage.save(generator.generate(rows, columns, minNum, maxNum), rows, columns);
    }
}
