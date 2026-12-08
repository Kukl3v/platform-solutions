package ru.kuklev.command;

import io.micronaut.context.annotation.Prototype;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.ExitCode;
import ru.kuklev.service.IgniteNode;

import java.util.concurrent.Callable;

import static ru.kuklev.configuration.IgniteConfig.describe;

@Prototype
@Command(name = "worker", description = "Запустить вычислительный узел и ожидать задания",
        mixinStandardHelpOptions = true)
public class WorkerCommand implements Callable<Integer> {
    private static final Logger LOGGER = LoggerFactory.getLogger(WorkerCommand.class);

    private final IgniteNode node;

    public WorkerCommand(IgniteNode node) {
        this.node = node;
    }

    @Override
    public Integer call() throws InterruptedException {
        var ignite = node.start("worker");
        LOGGER.info("[{}] Ожидание вычислительных заданий", describe(ignite.cluster().localNode()));
        node.awaitStop(ignite);
        return ExitCode.OK;
    }
}
