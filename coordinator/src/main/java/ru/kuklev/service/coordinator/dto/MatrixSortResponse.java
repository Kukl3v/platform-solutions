package ru.kuklev.service.coordinator.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record MatrixSortResponse(
        int rows,
        int columns,
        @Schema(description = "Количество участвовавших узлов, включая Coordinator")
        int nodes,
        @Schema(description = "Время распределённой сортировки в миллисекундах")
        double elapsedMillis,
        @Schema(description = "Столбцы упорядочены по минимумам и сохранены без изменений")
        boolean correct,
        @Schema(description = "Верхний левый фрагмент исходной матрицы по строкам")
        int[][] originalPreview,
        @Schema(description = "Верхний левый фрагмент отсортированной матрицы по строкам")
        int[][] sortedPreview) {
}
