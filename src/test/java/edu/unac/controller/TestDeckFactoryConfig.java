package edu.unac.controller;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
class TestDeckFactoryConfig {

    @Bean
    TestDeckFactory deckFactory() {
        return new TestDeckFactory();
    }
}
