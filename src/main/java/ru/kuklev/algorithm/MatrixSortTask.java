package ru.kuklev.algorithm;

import org.apache.commons.lang3.math.NumberUtils;
import org.apache.ignite.Ignite;
import org.apache.ignite.cluster.ClusterNode;
import org.apache.ignite.compute.ComputeJob;
import org.apache.ignite.compute.ComputeJobAdapter;
import org.apache.ignite.compute.ComputeJobResult;
import org.apache.ignite.compute.ComputeTaskAdapter;
import org.apache.ignite.resources.IgniteInstanceResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serial;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static ru.kuklev.configuration.IgniteConfig.describe;

public class MatrixSortTask extends ComputeTaskAdapter<int[][], int[][]> {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(MatrixSortTask.class);

    @IgniteInstanceResource
    private transient Ignite ignite;

    @Override
    public Map<ComputeJob, ClusterNode> map(List<ClusterNode> subgrid, int[][] matrix) {
        String local = describe(ignite.cluster().localNode());
        int blocks = Math.min(matrix.length, subgrid.size());
        int blockSize = matrix.length / blocks;
        int remainder = matrix.length % blocks;
        LOGGER.info("[{}] Разделение {} столбцов на {} блоков. Доступно узлов: {}",
                local, matrix.length, blocks, subgrid.size());

        Map<ComputeJob, ClusterNode> jobs = new HashMap<>();
        int offset = 0;
        for (int index = 0; index < blocks; index++) {
            ClusterNode node = subgrid.get(index);
            int count = blockSize + (index < remainder ? 1 : 0);
            int[][] block = Arrays.copyOfRange(matrix, offset, offset + count);
            jobs.put(new SortJob(index, block), node);
            LOGGER.info("[{}] Блок {} ({} столбцов) назначен узлу {}",
                    local, index + 1, count, describe(node));
            offset += count;
        }
        return jobs;
    }

    @Override
    public int[][] reduce(List<ComputeJobResult> results) {
        String local = describe(ignite.cluster().localNode());
        LOGGER.info("[{}] Объединение {} отсортированных блоков", local, results.size());
        int[][] merged = null;
        for (ComputeJobResult result : results) {
            SortJob job = result.getJob();
            int[][] block = result.getData();
            LOGGER.info("[{}] Получен блок {} от узла {} ({} столбцов)",
                    local, job.index + 1, describe(result.getNode()), block.length);
            merged = merged == null ? block : merge(merged, block);
        }
        return merged;
    }

    private static int[][] merge(int[][] left, int[][] right) {
        int[][] merged = new int[left.length + right.length][];
        int leftIndex = 0;
        int rightIndex = 0;
        int position = 0;
        while (leftIndex < left.length && rightIndex < right.length) {
            if (NumberUtils.min(left[leftIndex]) <= NumberUtils.min(right[rightIndex])) {
                merged[position++] = left[leftIndex++];
            } else {
                merged[position++] = right[rightIndex++];
            }
        }
        while (leftIndex < left.length) {
            merged[position++] = left[leftIndex++];
        }
        while (rightIndex < right.length) {
            merged[position++] = right[rightIndex++];
        }
        return merged;
    }

    private static class SortJob extends ComputeJobAdapter {
        @Serial
        private static final long serialVersionUID = 1L;

        private final int index;
        private final int[][] block;

        @IgniteInstanceResource
        private transient Ignite ignite;

        SortJob(int index, int[][] block) {
            this.index = index;
            this.block = block;
        }

        @Override
        public int[][] execute() {
            String local = describe(ignite.cluster().localNode());
            LOGGER.info("[{}] Получен блок {} ({} столбцов). Начало локальной сортировки",
                    local, index + 1, block.length);
            Arrays.sort(block, Comparator.comparingInt(NumberUtils::min));
            LOGGER.info("[{}] Локальная сортировка блока {} завершена", local, index + 1);
            return block;
        }
    }
}
