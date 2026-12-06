package ru.kuklev.service.worker.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/matrix")
public interface MatrixApi {

    @Operation(summary = "Упорядочить столбцы части матрицы по возрастанию их минимумов",
            description = "Запрос и ответ используют column-major (matrix[column][row]). "
                    + "Каждый вложенный массив представляет один непустой столбец. "
                    + "Все столбцы должны иметь одинаковое число строк.")
    @ApiResponse(responseCode = "200", description = "Часть матрицы отсортирована")
    @ApiResponse(responseCode = "400", description = "Ожидается непустая прямоугольная целочисленная матрица")
    @PostMapping(value = "/sort", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    int[][] sort(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(examples = @ExampleObject(name = "Три столбца по две строки",
                            value = "[[5, 3], [8, -2], [4, 1]]")))
            @RequestBody int[][] matrix);
}
