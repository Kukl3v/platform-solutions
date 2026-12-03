package ru.kuklev;

import io.micronaut.configuration.picocli.PicocliRunner;

import mpi.MPI;
import mpi.MPIException;
import ru.kuklev.command.MatrixCommand;

public class Application {

    public static void main(String[] args) throws MPIException {
        String[] mpiArgs = MPI.Init(args);

        int exitCode;
        try {
            exitCode = PicocliRunner.execute(MatrixCommand.class, mpiArgs);
        } finally {
            MPI.Finalize();
        }

        System.exit(exitCode);
    }
}
