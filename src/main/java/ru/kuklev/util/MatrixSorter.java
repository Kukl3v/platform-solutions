package ru.kuklev.util;

import jakarta.inject.Singleton;
import mpi.Intracomm;
import mpi.MPI;
import mpi.MPIException;
import org.apache.commons.lang3.ArrayUtils;


@Singleton
public class MatrixSorter {
    private final MpiContext context;

    public MatrixSorter(MpiContext context) {
        this.context = context;
    }

    public void sort(int[] matrix, int rows, int cols) throws MPIException {
        Intracomm comm = context.getCommunicator();

        int rank = context.getRank();
        int size = context.getSize();

        int[] counts = new int[size];
        int[] displacements = new int[size];

        int baseCols = cols / size;
        int remainder = cols % size;
        int offset = 0;

        // 1. Расчёт размеров блоков
        for (int i = 0; i < size; i++) {
            int processCols = baseCols + (i < remainder ? 1 : 0);

            counts[i] = processCols * rows;
            displacements[i] = offset;

            offset += counts[i];
        }

        int localCols = counts[rank] / rows;
        int[] localMatrix = new int[counts[rank]];

        // 2. Распределение столбцов
        comm.scatterv(
                rank == 0 ? matrix : new int[0],
                counts, displacements, MPI.INT,
                localMatrix, localMatrix.length, MPI.INT,
                0
        );

        // 3. Локальная сортировка
        int[] localMinima = MatrixUtils.columnMinima(localMatrix, rows);

        sortLocal(localMatrix, localMinima, rows);

        int[] localChanged = new int[1];
        int[] globalChanged = new int[1];

        // 4. Чётно-нечётные циклы обмена
        do {
            localChanged[0] = 0;

            for (int phase = 0; phase < 2; phase++) {
                int partner = getPartner(phase, rank, size);

                if (partner == MPI.PROC_NULL) {
                    continue;
                }

                int partnerCols = counts[partner] / rows;

                if (localCols == 0 || partnerCols == 0) {
                    continue;
                }

                int[] remoteMinima = new int[partnerCols];

                // Обмен минимумами
                comm.sendRecv(
                        localMinima, localCols, MPI.INT, partner, 0,
                        remoteMinima, partnerCols, MPI.INT, partner, 0
                );

                boolean keepSmallest = rank < partner;

                boolean needsExchange = keepSmallest
                        ? localMinima[localCols - 1] > remoteMinima[0]
                        : remoteMinima[partnerCols - 1] > localMinima[0];

                if (!needsExchange) {
                    continue;
                }

                int[] remoteMatrix = new int[counts[partner]];

                // Обмен столбцами
                comm.sendRecv(
                        localMatrix, localMatrix.length, MPI.INT, partner, 1,
                        remoteMatrix, remoteMatrix.length, MPI.INT, partner, 1
                );

                // 5. Слияние и разделение блоков
                compareSplit(
                        localMatrix, localMinima,
                        remoteMatrix, remoteMinima,
                        rows, keepSmallest
                );

                localChanged[0] = 1;
            }

            comm.allReduce(
                    localChanged, globalChanged,
                    1, MPI.INT, MPI.MAX
            );

        } while (globalChanged[0] != 0);

        // 6. Сбор результирующей матрицы
        comm.gatherv(
                localMatrix, localMatrix.length, MPI.INT,
                rank == 0 ? matrix : new int[0],
                counts, displacements, MPI.INT,
                0
        );
    }

    private void compareSplit(
            int[] localMatrix,
            int[] localMinima,
            int[] remoteMatrix,
            int[] remoteMinima,
            int rows,
            boolean keepSmallest
    ) {
        int localCols = localMinima.length;
        int remoteCols = remoteMinima.length;

        int[] resultMatrix = new int[localMatrix.length];
        int[] resultMinima = new int[localCols];

        int step = keepSmallest ? 1 : -1;

        int local = keepSmallest ? 0 : localCols - 1;
        int remote = keepSmallest ? 0 : remoteCols - 1;
        int target = keepSmallest ? 0 : localCols - 1;

        for (int i = 0; i < localCols; i++) {
            boolean localAvailable = local >= 0 && local < localCols;
            boolean remoteAvailable = remote >= 0 && remote < remoteCols;

            boolean takeLocal = localAvailable && (
                    !remoteAvailable || (keepSmallest
                            ? localMinima[local] <= remoteMinima[remote]
                            : localMinima[local] >= remoteMinima[remote])
            );

            if (takeLocal) {
                System.arraycopy(
                        localMatrix, local * rows,
                        resultMatrix, target * rows,
                        rows
                );

                resultMinima[target] = localMinima[local];
                local += step;
            } else {
                System.arraycopy(
                        remoteMatrix, remote * rows,
                        resultMatrix, target * rows,
                        rows
                );

                resultMinima[target] = remoteMinima[remote];
                remote += step;
            }

            target += step;
        }

        System.arraycopy(
                resultMatrix, 0,
                localMatrix, 0,
                localMatrix.length
        );

        System.arraycopy(
                resultMinima, 0,
                localMinima, 0,
                localCols
        );
    }

    private void sortLocal(int[] data, int[] minima, int rows) {
        int cols = minima.length;

        for (int phase = 0; phase < cols; phase++) {
            for (int col = phase % 2; col < cols - 1; col += 2) {
                if (minima[col] > minima[col + 1]) {
                    MatrixUtils.swapColumns(data, rows, col, col + 1);
                    ArrayUtils.swap(minima, col, col + 1);
                }
            }
        }
    }

    private int getPartner(int phase, int rank, int size) {
        int partner = (phase + rank) % 2 == 0 ? rank + 1 : rank - 1;

        return partner >= 0 && partner < size ? partner : MPI.PROC_NULL;
    }
}
