package com.hacisimsek.inventoryservice;

import com.hacisimsek.inventory.InventoryServiceApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
	classes = InventoryServiceApplication.class,
	webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
class InventoryServiceApplicationTests {

	@Test
	void contextLoads() {
		// This test verifies that the Spring application context loads successfully
		// External services (MongoDB, Kafka, Eureka) are disabled via test profile
	}

}
