package com.nmb.bancassurance.customers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"app.config.sync.permissions.enabled=false",
		"app.config.sync.relationship.enabled=false",
		"spring.kafka.listener.auto-startup=false"
})
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class BancassuranceCustomersServiceApplicationTests {

	@Test
	void contextLoads() {
		// This test checks if the Spring application context loads successfully.
	}

}
