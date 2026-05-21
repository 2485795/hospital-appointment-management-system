package com.cts.hams.as;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
		"eureka.client.enabled=false",
		"spring.cloud.discovery.enabled=false"
})
class AppointmentSchedulingModuleApplicationTests {

	@Test
	void contextLoads() {
		// Verifies full Spring context loads with H2 in-memory DB
	}
}
