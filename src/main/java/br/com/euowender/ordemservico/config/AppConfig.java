package br.com.euowender.ordemservico.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /** Relógio injetável: facilita testes determinísticos de SLA e expiração. */
    @Bean
    public Clock relogio() {
        return Clock.systemDefaultZone();
    }
}
