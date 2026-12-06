package ru.kuklev.service.worker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "eureka.client.enabled=false")
class WorkerApplicationTests {

	@Test
	void contextLoads() {
	}

}
