package ru.kuklev.service.coordinator.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.kuklev.service.coordinator.dto.MatrixGenerateRequest;
import ru.kuklev.service.coordinator.dto.MatrixSortResponse;

@RequestMapping("/api/matrix")
public interface MatrixApi {

    @Operation(summary = "Упорядочить столбцы матрицы по возрастанию их минимумов",
            description = "Генерирует матрицу и распределяет сортировку между Coordinator и "
                    + "обнаруженными Worker. Возвращает время, результат проверки и фрагменты до 10 × 10.")
    @ApiResponse(responseCode = "200", description = "Сортировка завершена")
    @ApiResponse(responseCode = "400", description = "Некорректные параметры генерации")
    @ApiResponse(responseCode = "502", description = "Ошибка запроса к Worker или некорректный ответ")
    @ApiResponse(responseCode = "503", description = "В Eureka нет доступных экземпляров matrix-worker")
    @PostMapping(value = "/sort", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    MatrixSortResponse sort(@Valid @RequestBody MatrixGenerateRequest request);
}
