package ru.kuklev.util;

import jakarta.inject.Singleton;
import mpi.Intracomm;
import mpi.MPI;
import mpi.MPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Singleton
public class MatrixSorter {
    private static final Logger LOGGER = LoggerFactory.getLogger(MatrixSorter.class);

    private final MpiContext context;

    public MatrixSorter(MpiContext context) {
        this.context = context;
    }

    public void sort(int[] matrix, int rows, int cols) throws MPIException {
        Intracomm comm = context.getCommunicator();
        int rank = context.getRank();
        int size = context.getSize();
        boolean master = context.isMaster();

        comm.barrier();
        double startedAt = MPI.wtime();

        int[] columnCounts = new int[size];
        int[] columnOffsets = new int[size];
        int[] elementCounts = new int[size];
        int[] elementOffsets = new int[size];
        int offset = 0;
        for (int i = 0; i < size; i++) {
            columnCounts[i] = cols / size + (i < cols % size ? 1 : 0);
            columnOffsets[i] = offset;
            elementCounts[i] = columnCounts[i] * rows;
            elementOffsets[i] = offset * rows;
            offset += columnCounts[i];
        }

        int localCols = columnCounts[rank];
        int[] localMatrix = new int[elementCounts[rank]];
        LOGGER.info("MPI Scatterv: получение блока из {} столбцов", localCols);
        comm.scatterv(master ? matrix : new int[0], elementCounts, elementOffsets, MPI.INT,
                localMatrix, localMatrix.length, MPI.INT, 0);

        LOGGER.info("Вычисление минимумов для {} локальных столбцов", localCols);
        int[] localMinima = MatrixUtils.columnMinima(localMatrix, rows);
        int[] minima = new int[cols];
        LOGGER.info("MPI Allgatherv: обмен минимумами столбцов между рангами");
        comm.allGatherv(localMinima, localCols, MPI.INT,
                minima, columnCounts, columnOffsets, MPI.INT);

        LOGGER.info("Вычисление позиций для {} локальных столбцов", localCols);
        int[] localPositions = new int[localCols];
        for (int i = 0; i < localCols; i++) {
            int originalColumn = columnOffsets[rank] + i;
            int minimum = localMinima[i];
            // При равных минимумах раньше идёт столбец с меньшим исходным индексом.
            for (int other = 0; other < cols; other++) {
                if (minima[other] < minimum || (minima[other] == minimum && other < originalColumn)) {
                    localPositions[i]++;
                }
            }
        }

        int[] positions = new int[master ? cols : 0];
        LOGGER.info("MPI Gatherv: передача вычисленных позиций на ранг 0");
        comm.gatherv(localPositions, localCols, MPI.INT,
                positions, columnCounts, columnOffsets, MPI.INT, 0);

        if (master) {
            LOGGER.info("Перестановка {} столбцов по вычисленным позициям", cols);
            int[] sorted = new int[matrix.length];
            for (int col = 0; col < cols; col++) {
                System.arraycopy(matrix, col * rows, sorted, positions[col] * rows, rows);
            }
            System.arraycopy(sorted, 0, matrix, 0, matrix.length);
        }

        double[] elapsed = {MPI.wtime() - startedAt};
        double[] maxElapsed = new double[1];
        comm.reduce(elapsed, maxElapsed, 1, MPI.DOUBLE, MPI.MAX, 0);

        LOGGER.info("Время упорядочивания на ранге {}: {} мс",
                rank, String.format("%.3f", elapsed[0] * 1000));
        if (master) {
            LOGGER.info("Общее время упорядочивания (максимум по {} рангам): {} мс",
                    size, String.format("%.3f", maxElapsed[0] * 1000));
        }
    }
}
