package com.krikbuzz;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class KrikbuzzApplicationTests {

    @Test
    void contextLoads() {
        // Passes if the Spring app starts without errors.
    }
}
