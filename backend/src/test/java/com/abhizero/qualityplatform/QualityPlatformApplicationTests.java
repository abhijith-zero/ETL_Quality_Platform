package com.abhizero.qualityplatform;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// The context needs a live Postgres (Flyway migrations use jsonb, which H2
// can't emulate), so this only runs where the docker-compose Postgres is up.
@Disabled("Requires the docker-compose Postgres on localhost:5432")
@SpringBootTest
class QualityPlatformApplicationTests {

    @Test
    void contextLoads() {
    }
}
