package ru.kuklev;

import io.micronaut.configuration.picocli.MicronautFactory;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.env.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import ru.kuklev.command.MasterCommand;
import ru.kuklev.command.WorkerCommand;

import static org.apache.ignite.IgniteSystemProperties.IGNITE_QUIET;

@Command(name = "app", description = "Распределённая сортировка столбцов матрицы",
        mixinStandardHelpOptions = true, subcommands = {MasterCommand.class, WorkerCommand.class})
public class Application implements Runnable {
    private static final Logger LOGGER = LoggerFactory.getLogger(Application.class);

    public static void main(String[] args) {
        // В режиме quiet Ignite дублирует часть сообщений напрямую в консоль.
        System.setProperty(IGNITE_QUIET, System.getProperty(IGNITE_QUIET, "false"));
        int exitCode;
        ApplicationContext context = ApplicationContext.run(Environment.CLI);
        Thread shutdown = new Thread(context::close, "application-shutdown");
        Runtime.getRuntime().addShutdownHook(shutdown);
        try (context) {
            exitCode = commandLine(context).execute(args);
        } finally {
            try {
                Runtime.getRuntime().removeShutdownHook(shutdown);
            } catch (IllegalStateException ignored) {
                // При остановке JVM зарегистрированный обработчик уже выполняется.
            }
        }
        System.exit(exitCode);
    }

    static CommandLine commandLine(ApplicationContext context) {
        return new CommandLine(new Application(), new MicronautFactory(context))
                .setExecutionExceptionHandler((exception, command, result) -> {
                    LOGGER.error("Ошибка выполнения команды {}", command.getCommandName(), exception);
                    return command.getCommandSpec().exitCodeOnExecutionException();
                });
    }

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }
}
