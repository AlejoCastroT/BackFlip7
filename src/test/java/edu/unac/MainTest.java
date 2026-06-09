package edu.unac;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class MainTest {

    @Test
    void mainStartsTheApplicationContextWithoutThrowing() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () ->
                assertDoesNotThrow(() -> Main.main(new String[]{
                        "--spring.main.web-application-type=none",
                        "--spring.main.banner-mode=off"
                }))
        );
    }
}
