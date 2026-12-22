package com.company.project.discovery;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * FILE ROLE: Smoke test verifying discovery-server context boots cleanly without networking.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
            "eureka.client.register-with-eureka=false",
            "eureka.client.fetch-registry=false"
        })
class DiscoveryServerApplicationTest {

    @Test
    void contextLoads() {
    }
}
