package ru.kuklev.service.coordinator.client;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.util.UriBuilderFactory;

@HttpExchange(url = "/api/matrix", contentType = "application/json", accept = "application/json")
public interface MatrixClient {

    @PostExchange("/sort")
    int[][] sort(UriBuilderFactory workerAddress, @RequestBody int[][] matrix);
}
