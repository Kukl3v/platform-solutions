package ru.kuklev.service;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.env.Environment;
import org.apache.commons.lang3.math.NumberUtils;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MatrixSorterTest {
    @Test
    void sortsUnevenBlocksWithTiesAndHandlesFewerColumnsThanNodes() throws IOException {
        int[] ports = availablePorts();
        String addresses = "127.0.0.1:" + ports[0] + ",127.0.0.1:" + ports[1];
        try (ApplicationContext master = context(addresses, ports[0], ports[2]);
             ApplicationContext worker = context(addresses, ports[1], ports[3])) {
            var ignite = master.getBean(IgniteNode.class).start("master");
            worker.getBean(IgniteNode.class).start("worker");
            assertEquals(2, ignite.cluster().forServers().nodes().size());

            MatrixSorter sorter = master.getBean(MatrixSorter.class);
            int[][] matrix = {{4, 7}, {9, -1}, {6, 8}, {-1, 3}, {5, 2}};
            int[][] original = {{4, 7}, {9, -1}, {6, 8}, {-1, 3}, {5, 2}};

            int[][] sorted = sorter.sort(ignite, matrix);
            assertArrayEquals(new int[]{-1, -1, 2, 4, 6}, Arrays.stream(sorted).mapToInt(NumberUtils::min).toArray());
            assertEquals(Arrays.stream(original).map(Arrays::toString).sorted().toList(),
                    Arrays.stream(sorted).map(Arrays::toString).sorted().toList());
            assertArrayEquals(original, matrix);
            assertArrayEquals(new int[][]{{2, -3}}, sorter.sort(ignite, new int[][]{{2, -3}}));
        }
    }

    private static ApplicationContext context(String addresses, int discoveryPort, int communicationPort) {
        return ApplicationContext.run(Map.of(
                "ignite.discovery-addresses", addresses,
                "ignite.local-address", "127.0.0.1",
                "ignite.discovery-port", discoveryPort,
                "ignite.communication-port", communicationPort
        ), Environment.TEST);
    }

    private static int[] availablePorts() throws IOException {
        try (ServerSocket first = new ServerSocket(0); ServerSocket second = new ServerSocket(0);
             ServerSocket third = new ServerSocket(0); ServerSocket fourth = new ServerSocket(0)) {
            return new int[]{first.getLocalPort(), second.getLocalPort(), third.getLocalPort(), fourth.getLocalPort()};
        }
    }
}
