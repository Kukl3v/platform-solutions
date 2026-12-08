package ru.kuklev.command;

import io.micronaut.context.annotation.Prototype;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.ExitCode;
import picocli.CommandLine.Option;
import ru.kuklev.service.IgniteNode;
import ru.kuklev.service.MatrixSorter;
import ru.kuklev.util.MatrixGenerator;
import ru.kuklev.util.MatrixUtils;

import java.util.concurrent.Callable;

import static ru.kuklev.configuration.IgniteConfig.describe;

@Prototype
@Command(name = "master", description = "Сгенерировать и распределённо отсортировать матрицу",
        mixinStandardHelpOptions = true)
public class MasterCommand implements Callable<Integer> {
    private static final Logger LOGGER = LoggerFactory.getLogger(MasterCommand.class);

    private final IgniteNode node;
    private final MatrixGenerator generator;
    private final MatrixSorter sorter;

    @Option(names = "--rows", defaultValue = "2000", description = "Количество строк (по умолчанию: ${DEFAULT-VALUE})")
    private int rows;
    @Option(names = "--cols", defaultValue = "2000", description = "Количество столбцов (по умолчанию: ${DEFAULT-VALUE})")
    private int columns;
    @Option(names = "--min", defaultValue = "0", description = "Минимальное значение (по умолчанию: ${DEFAULT-VALUE})")
    private int minNum;
    @Option(names = "--max", defaultValue = "10000", description = "Максимальное значение (по умолчанию: ${DEFAULT-VALUE})")
    private int maxNum;

    public MasterCommand(IgniteNode node, MatrixGenerator generator, MatrixSorter sorter) {
        this.node = node;
        this.generator = generator;
        this.sorter = sorter;
    }

    @Override
    public Integer call() throws InterruptedException {
        if (rows < 1 || columns < 1 || minNum > maxNum) {
            LOGGER.error("Задайте положительные --rows и --cols и диапазон с --min не больше --max");
            return ExitCode.USAGE;
        }

        var ignite = node.start("master");
        node.awaitTopology(ignite);
        String local = describe(ignite.cluster().localNode());

        LOGGER.info("[{}] Генерация матрицы {} × {}. Диапазон [{}, {}]", local, rows, columns, minNum, maxNum);
        int[][] matrix = generator.generate(rows, columns, minNum, maxNum);
        LOGGER.info("[{}] Фрагмент исходной матрицы\n{}", local, MatrixUtils.formatPartial(matrix));

        LOGGER.info("[{}] Начало распределённой сортировки", local);
        long start = System.nanoTime();
        int[][] sorted = sorter.sort(ignite, matrix);
        double elapsedMillis = (System.nanoTime() - start) / 1_000_000.0;
        LOGGER.info("[{}] Сортировка завершена за {} мс", local, String.format("%.3f", elapsedMillis));
        LOGGER.info("[{}] Фрагмент отсортированной матрицы\n{}", local, MatrixUtils.formatPartial(sorted));
        return ExitCode.OK;
    }
}
