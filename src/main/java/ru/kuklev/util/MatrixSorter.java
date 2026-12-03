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

        int[] counts = new int[size];
        int[] offsets = new int[size];
        int offset = 0;
        
        for (int i = 0; i < size; i++) {
            counts[i] = cols / size + (i < cols % size ? 1 : 0);
            offsets[i] = offset;
            offset += counts[i];
        }

        // Минимумы индексируются по исходным номерам столбцов.
        int[] minima;
        if (master) {
            LOGGER.info("Вычисление минимумов для {} столбцов", cols);
            minima = MatrixUtils.columnMinima(matrix, rows);
        } else {
            minima = new int[cols];
        }

        LOGGER.info("MPI Bcast: рассылка минимумов столбцов");
        comm.bcast(minima, cols, MPI.INT, 0);

        int[] order = new int[cols];
        for (int col = 0; col < cols; col++) {
            order[col] = col;
        }

        int[] localOrder = new int[counts[rank]];
        LOGGER.info("Odd-even: {} фаз, {} локальных позиций, обмен через MPI Allgatherv",
                cols, localOrder.length);

        for (int phase = 0; phase < cols; phase++) {
            int parity = phase % 2;

            for (int i = 0; i < localOrder.length; i++) {
                int position = offsets[rank] + i;
                int current = order[position];
                boolean left = position % 2 == parity;
                int partner = left ? position + 1 : position - 1;

                localOrder[i] = current;
                if (partner < 0 || partner >= cols) {
                    continue;
                }

                int other = order[partner];
                boolean swap = left
                        ? minima[current] > minima[other]
                        : minima[current] < minima[other];

                if (swap) {
                    localOrder[i] = other;
                }
            }

            // Все ранги получают новый порядок перед следующей фазой.
            comm.allGatherv(localOrder, localOrder.length, MPI.INT, order, counts, offsets, MPI.INT);
        }

        if (master) {
            LOGGER.info("Перестановка {} столбцов по вычисленному порядку", cols);
            int[] sorted = new int[matrix.length];
            for (int position = 0; position < cols; position++) {
                System.arraycopy(matrix, order[position] * rows,
                        sorted, position * rows, rows);
            }
            System.arraycopy(sorted, 0, matrix, 0, matrix.length);
        }

        double[] elapsed = {MPI.wtime() - startedAt};
        double[] maxElapsed = new double[1];
        comm.reduce(elapsed, maxElapsed, 1, MPI.DOUBLE, MPI.MAX, 0);

        LOGGER.info("Время упорядочивания на ранге {}: {} мс",
                rank, String.format("%.3f", elapsed[0] * 1000));
        if (master) {
            LOGGER.info("Общее время упорядочивания (максимум по {} рангам): {} мс", size, String.format("%.3f", maxElapsed[0] * 1000));
        }
    }
}