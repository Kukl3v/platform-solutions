package ru.kuklev.util;

import jakarta.inject.Singleton;
import mpi.Intracomm;
import mpi.MPI;
import mpi.MPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

@Singleton
public class MpiContext {

    private final Intracomm communicator;
    private final int rank;
    private final int size;
    private final String processorName;

    private static final Logger LOGGER = LoggerFactory.getLogger(MpiContext.class);

    public MpiContext() throws MPIException {
        communicator = MPI.COMM_WORLD;
        rank = communicator.getRank();
        size = communicator.getSize();
        processorName = MPI.getProcessorName();

        MDC.put("rank", String.valueOf(rank));
        MDC.put("size", String.valueOf(size));
        MDC.put("node", processorName);
        LOGGER.info("MPI инициализирован. Роль: {}", isMaster() ? "MASTER" : "WORKER");
    }

    public boolean isMaster() {
        return rank == 0;
    }

    public Intracomm getCommunicator() {
        return communicator;
    }

    public int getRank() {
        return rank;
    }

    public int getSize() {
        return size;
    }

    public String getProcessorName() {
        return processorName;
    }

    public void synchronize() throws MPIException {
        LOGGER.info("Ожидание MPI-процессов...");

        communicator.barrier();

        if (isMaster()) {
            LOGGER.info("Все MPI-процессы успешно синхронизированы. Количество процессов: {}", size);
        }
    }
}
