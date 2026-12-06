package ru.kuklev.service.coordinator.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import ru.kuklev.service.coordinator.client.MatrixClient;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration(proxyBeanMethods = false)
public class HttpClientConfig {

    @Bean
    MatrixClient matrixClient(RestClient.Builder builder,
                              @Value("${matrix.worker.connect-timeout}") Duration connectTimeout,
                              @Value("${matrix.worker.read-timeout}") Duration readTimeout) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);

        var adapter = RestClientAdapter.create(builder.requestFactory(requestFactory).build());
        return HttpServiceProxyFactory.builderFor(adapter).build().createClient(MatrixClient.class);
    }

    @Bean(destroyMethod = "close")
    ExecutorService workerExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
