package ru.kuklev.service.coordinator.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.kuklev.service.coordinator.client.MatrixClient;
import ru.kuklev.service.coordinator.dto.MatrixGenerateRequest;
import ru.kuklev.service.coordinator.dto.MatrixSortResponse;
import ru.kuklev.service.coordinator.util.MatrixSorter;
import ru.kuklev.service.coordinator.util.MatrixUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;

@Service
public class MatrixService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MatrixService.class);
    private static final String WORKER_SERVICE_ID = "matrix-worker";

    private final DiscoveryClient discoveryClient;
    private final MatrixClient matrixClient;
    private final ExecutorService workerExecutor;

    public MatrixService(DiscoveryClient discoveryClient, MatrixClient matrixClient, ExecutorService workerExecutor) {
        this.discoveryClient = discoveryClient;
        this.matrixClient = matrixClient;
        this.workerExecutor = workerExecutor;
    }

    public MatrixSortResponse sort(MatrixGenerateRequest request) {
        int[][] original = MatrixUtils.generate(request.rows(), request.columns(), request.minNum(), request.maxNum());
        LOGGER.info("Сгенерирована матрица {} × {}, диапазон [{}, {}]",
                request.rows(), request.columns(), request.minNum(), request.maxNum());

        List<ServiceInstance> workers = List.copyOf(discoveryClient.getInstances(WORKER_SERVICE_ID));
        LOGGER.info("Обнаружены Worker: {}", workers.stream()
                .map(worker -> worker.getInstanceId() + " (" + worker.getUri() + ")")
                .toList());
        if (workers.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "В реестре Eureka нет доступных экземпляров matrix-worker");
        }

        long startedAt = System.nanoTime();
        int nodes = 1 + Math.min(workers.size(), request.columns() - 1);
        List<int[][]> parts = MatrixSorter.split(original, nodes);
        LOGGER.info("Матрица разделена на {} частей", nodes);

        List<CompletableFuture<int[][]>> tasks = new ArrayList<>(nodes - 1);
        for (int i = 1; i < nodes; i++) {
            ServiceInstance worker = workers.get(i - 1);
            int[][] part = parts.get(i);
            LOGGER.info("Worker {} ({}): часть {}, {} столбцов",
                    worker.getInstanceId(), worker.getUri(), i + 1, part.length);
            tasks.add(CompletableFuture.supplyAsync(() -> sortRemotely(worker, part), workerExecutor));
        }

        LOGGER.info("Coordinator: локальная сортировка части 1, {} столбцов", parts.getFirst().length);
        MatrixSorter.sort(parts.getFirst());

        try {
            CompletableFuture.allOf(tasks.toArray(CompletableFuture<?>[]::new)).join();
            for (int i = 0; i < tasks.size(); i++) {
                parts.set(i + 1, tasks.get(i).join());
            }
        } catch (CompletionException exception) {
            if (exception.getCause() instanceof ResponseStatusException workerFailure) {
                throw workerFailure;
            }
            throw exception;
        }

        LOGGER.info("Начато слияние {} отсортированных частей", nodes);
        int[][] sorted = MatrixSorter.mergeAll(parts);
        double elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000.0;
        LOGGER.info("Слияние завершено. Время распределённой сортировки: {} мс", elapsedMillis);

        boolean correct = MatrixUtils.isCorrect(original, sorted);
        LOGGER.info("Результат проверки корректности сортировки: {}", correct);
        return new MatrixSortResponse(request.rows(), request.columns(), nodes, elapsedMillis, correct,
                MatrixUtils.preview(original), MatrixUtils.preview(sorted));
    }

    private int[][] sortRemotely(ServiceInstance worker, int[][] part) {
        LOGGER.info("Запуск удалённой сортировки на Worker {}", worker.getInstanceId());
        int[][] sorted;
        try {
            sorted = matrixClient.sort(new DefaultUriBuilderFactory(worker.getUri().toString()), part);
        } catch (RestClientException exception) {
            LOGGER.warn("Сбой запроса к Worker {} ({}): {}",
                    worker.getInstanceId(), worker.getUri(), exception.toString());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Не удалось выполнить сортировку на Worker " + worker.getInstanceId(), exception);
        }

        int rows = part[0].length;
        if (sorted == null || sorted.length != part.length
                || Arrays.stream(sorted).anyMatch(column -> column == null || column.length != rows)) {
            LOGGER.warn("Worker {} вернул часть матрицы неверного размера", worker.getInstanceId());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Worker " + worker.getInstanceId() + " вернул некорректную часть матрицы");
        }

        LOGGER.info("Получен результат от Worker {}: {} столбцов", worker.getInstanceId(), sorted.length);
        return sorted;
    }
}
