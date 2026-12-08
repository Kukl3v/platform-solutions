package ru.kuklev.configuration;

import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import org.apache.ignite.cluster.ClusterNode;
import org.apache.ignite.configuration.DataRegionConfiguration;
import org.apache.ignite.configuration.DataStorageConfiguration;
import org.apache.ignite.configuration.IgniteConfiguration;
import org.apache.ignite.configuration.SystemDataRegionConfiguration;
import org.apache.ignite.logger.slf4j.Slf4jLogger;
import org.apache.ignite.spi.communication.tcp.TcpCommunicationSpi;
import org.apache.ignite.spi.discovery.tcp.TcpDiscoverySpi;
import org.apache.ignite.spi.discovery.tcp.ipfinder.vm.TcpDiscoveryVmIpFinder;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Singleton
public class IgniteConfig {
    private static final String NODE_NAME = "matrix.node-name";
    private static final long MIB = 1024L * 1024;

    private final List<String> discoveryAddresses;
    private final String localAddress;
    private final int discoveryPort;
    private final int communicationPort;

    public IgniteConfig(@Value("${ignite.discovery-addresses}") List<String> discoveryAddresses,
                        @Value("${ignite.local-address}") String localAddress,
                        @Value("${ignite.discovery-port}") int discoveryPort,
                        @Value("${ignite.communication-port}") int communicationPort) {
        this.discoveryAddresses = discoveryAddresses;
        this.localAddress = localAddress;
        this.discoveryPort = discoveryPort;
        this.communicationPort = communicationPort;
    }

    public IgniteConfiguration create(String role) {
        String name = role + "-" + discoveryPort;
        var discovery = new TcpDiscoverySpi()
                .setIpFinder(new TcpDiscoveryVmIpFinder().setAddresses(discoveryAddresses))
                .setLocalPort(discoveryPort)
                .setLocalPortRange(0);
        var communication = new TcpCommunicationSpi()
                .setLocalPort(communicationPort)
                .setLocalPortRange(0);
        var storage = new DataStorageConfiguration()
                .setDefaultDataRegionConfiguration(new DataRegionConfiguration()
                        .setInitialSize(32 * MIB)
                        .setMaxSize(64 * MIB))
                .setSystemDataRegionConfiguration(new SystemDataRegionConfiguration()
                        .setInitialSize(16 * MIB)
                        .setMaxSize(32 * MIB));

        return new IgniteConfiguration()
                .setIgniteInstanceName(name)
                .setWorkDirectory(Path.of("ignite", "work", name).toAbsolutePath().toString())
                .setUserAttributes(Map.of(NODE_NAME, name))
                .setLocalHost(localAddress)
                .setDiscoverySpi(discovery)
                .setCommunicationSpi(communication)
                .setDataStorageConfiguration(storage)
                .setClientConnectorConfiguration(null)
                .setConnectorConfiguration(null)
                .setGridLogger(new Slf4jLogger())
                .setPublicThreadPoolSize(2)
                .setSystemThreadPoolSize(4)
                .setStripedPoolSize(4);
    }

    public static String describe(ClusterNode node) {
        return node.attribute(NODE_NAME) + " (" + node.id() + ")";
    }

}
