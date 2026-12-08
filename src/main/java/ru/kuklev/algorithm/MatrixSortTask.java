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
import java.util.LinkedHashMap;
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
        ClusterNode local = ignite.cluster().localNode();
        List<ClusterNode> nodes = subgrid.stream()
                .sorted(Comparator.comparing((ClusterNode node) -> !local.id().equals(node.id()))
                        .thenComparingLong(ClusterNode::order))
                .toList();
        int blocks = Math.min(matrix.length, nodes.size());
        LOGGER.info("[{}] Разделение {} столбцов на {} блоков. Доступно узлов: {}",
                describe(local), matrix.length, blocks, nodes.size());

        Map<ComputeJob, ClusterNode> jobs = new LinkedHashMap<>();
        int offset = 0;
        for (int index = 0; index < blocks; index++) {
            ClusterNode node = nodes.get(index);
            int count = matrix.length / blocks + (index < matrix.length % blocks ? 1 : 0);
            int[][] block = Arrays.copyOfRange(matrix, offset, offset + count);
            jobs.put(new SortJob(index, block), node);
            LOGGER.info("[{}] Блок {} ({} столбцов) назначен узлу {}",
                    describe(local), index + 1, count, describe(node));
            offset += count;
        }
        return jobs;
    }

    @Override
    public int[][] reduce(List<ComputeJobResult> results) {
        String local = describe(ignite.cluster().localNode());
        int[][][] blocks = new int[results.size()][][];
        for (ComputeJobResult result : results) {
            SortJob job = result.getJob();
            int[][] block = result.getData();
            blocks[job.index] = block;
            LOGGER.info("[{}] Получен блок {} от узла {} ({} столбцов)",
                    local, job.index + 1, describe(result.getNode()), block.length);
        }

        LOGGER.info("[{}] Объединение {} отсортированных блоков", local, blocks.length);
        int[][] merged = blocks[0];
        for (int index = 1; index < blocks.length; index++) {
            merged = merge(merged, blocks[index]);
        }
        return merged;
    }

    private static int[][] merge(int[][] left, int[][] right) {
        int[][] merged = new int[left.length + right.length][];
        int first = 0;
        int second = 0;
        while (first < left.length && second < right.length) {
            int position = first + second;
            if (NumberUtils.min(left[first]) <= NumberUtils.min(right[second])) {
                merged[position] = left[first++];
            } else {
                merged[position] = right[second++];
            }
        }
        int position = first + second;
        int leftRemaining = left.length - first;
        System.arraycopy(left, first, merged, position, leftRemaining);
        System.arraycopy(right, second, merged, position + leftRemaining, right.length - second);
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
