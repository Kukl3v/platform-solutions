package ru.kuklev;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.env.Environment;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationTest {
    @Test
    void showsSubcommandsInHelp() {
        try (ApplicationContext context = ApplicationContext.run(Environment.CLI, Environment.TEST)) {
            var output = new StringWriter();
            var command = Application.commandLine(context).setOut(new PrintWriter(output));

            assertEquals(0, command.execute("--help"));
            assertTrue(output.toString().contains("master"));
            assertTrue(output.toString().contains("worker"));
        }
    }

    @Test
    void rejectsInvalidArgumentsBeforeStartingIgnite() {
        try (ApplicationContext context = ApplicationContext.run(Environment.CLI, Environment.TEST)) {
            var command = Application.commandLine(context);

            assertEquals(2, command.execute("master", "--rows=0"));
            assertEquals(2, command.execute("master", "--cols=0"));
            assertEquals(2, command.execute("master", "--min=10", "--max=2"));
        }
    }
}
