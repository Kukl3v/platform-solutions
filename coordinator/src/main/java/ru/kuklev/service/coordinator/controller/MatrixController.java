package ru.kuklev.service.coordinator.controller;

import org.springframework.web.bind.annotation.RestController;
import ru.kuklev.service.coordinator.dto.MatrixGenerateRequest;
import ru.kuklev.service.coordinator.dto.MatrixSortResponse;
import ru.kuklev.service.coordinator.service.MatrixService;

@RestController
public class MatrixController implements MatrixApi {
    private final MatrixService matrixService;

    public MatrixController(MatrixService matrixService) {
        this.matrixService = matrixService;
    }

    @Override
    public MatrixSortResponse sort(MatrixGenerateRequest request) {
        return matrixService.sort(request);
    }
}
