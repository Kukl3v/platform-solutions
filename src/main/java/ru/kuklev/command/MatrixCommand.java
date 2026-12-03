package ru.kuklev.command;

import jakarta.inject.Singleton;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import ru.kuklev.service.MatrixService;
import ru.kuklev.util.MpiContext;

import java.util.concurrent.Callable;

@Command(
        name = "matrix",
        description = "Упорядочивание столбцов матрицы",
        mixinStandardHelpOptions = true
)
@Singleton
public class MatrixCommand implements Callable<Integer> {

    private final MatrixService matrixService;
    private final MpiContext context;

    public MatrixCommand(MatrixService matrixService,
                         MpiContext context) {
        this.matrixService = matrixService;
        this.context = context;
    }

    @Option(names = "--rows", defaultValue = "1000")
    private int rows;

    @Option(names = "--cols", defaultValue = "1000")
    private int columns;

    @Option(names = "--min", defaultValue = "0")
    private int minNum;

    @Option(names = "--max", defaultValue = "10000")
    private int maxNum;

    @Override
    public Integer call() throws Exception {
        context.synchronize();

        matrixService.execute(rows, columns, minNum, maxNum);

        return 0;
    }
}
