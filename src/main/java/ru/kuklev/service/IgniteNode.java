package ru.kuklev.service;

import io.micronaut.context.annotation.Value;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Singleton;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteState;
import org.apache.ignite.Ignition;
import org.apache.ignite.IgnitionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.kuklev.configuration.IgniteConfig;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;

import static ru.kuklev.configuration.IgniteConfig.describe;

@Singleton
public class IgniteNode {
    private static final Logger LOGGER = LoggerFactory.getLogger(IgniteNode.class);

    private final IgniteConfig config;
    private final int expectedServers;
    private final Duration topologyTimeout;
    private Ignite ignite;

    public IgniteNode(IgniteConfig config,
                      @Value("${ignite.expected-server-nodes}") int expectedServers,
                      @Value("${ignite.topology-timeout-seconds}") int topologyTimeoutSeconds) {
        if (expectedServers < 1 || topologyTimeoutSeconds < 1) {
            throw new IllegalArgumentException("Число ожидаемых узлов и время ожидания должны быть положительными");
        }
        this.config = config;
        this.expectedServers = expectedServers;
        this.topologyTimeout = Duration.ofSeconds(topologyTimeoutSeconds);
    }

    public synchronized Ignite start(String role) {
        var configuration = config.create(role);
        LOGGER.info("[{}] Запуск серверного узла Apache Ignite на {}",
                configuration.getIgniteInstanceName(), configuration.getLocalHost());
        ignite = Ignition.start(configuration);
        LOGGER.info("[{}] Узел запущен. Серверных узлов: {}", describe(ignite.cluster().localNode()),
                ignite.cluster().forServers().nodes().size());
        return ignite;
    }

    public void awaitTopology(Ignite ignite) throws InterruptedException {
        String local = describe(ignite.cluster().localNode());
        var servers = ignite.cluster().forServers();
        LOGGER.info("[{}] Ожидание {} серверных узлов, не более {} с",
                local, expectedServers, topologyTimeout.toSeconds());
        long deadline = System.nanoTime() + topologyTimeout.toNanos();
        int count;
        while ((count = servers.nodes().size()) < expectedServers) {
            if (System.nanoTime() - deadline >= 0) {
                throw new IllegalStateException("Не сформировалась топология: доступно %d из %d узлов"
                        .formatted(count, expectedServers));
            }
            Thread.sleep(200);
        }
        LOGGER.info("[{}] Топология готова. Серверных узлов: {}", local, count);
    }

    public void awaitStop(Ignite ignite) throws InterruptedException {
        String name = ignite.name();
        CountDownLatch stopped = new CountDownLatch(1);
        IgnitionListener listener = (nodeName, state) -> {
            if (name.equals(nodeName) && state != IgniteState.STARTED) {
                stopped.countDown();
            }
        };
        Ignition.addListener(listener);
        try {
            if (Ignition.state(name) == IgniteState.STARTED) {
                stopped.await();
            }
        } finally {
            Ignition.removeListener(listener);
        }
    }

    @PreDestroy
    synchronized void stop() {
        if (ignite != null) {
            String name = ignite.name();
            ignite.close();
            ignite = null;
            LOGGER.info("[{}] Узел Apache Ignite остановлен", name);
        }
    }
}
