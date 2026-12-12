package com.example.comedores;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Prueba de humo: verifica que el contexto de Spring arranca. Necesita MySQL encendido
 * (docker compose up -d) porque usa la configuracion de application.properties.
 */
@SpringBootTest
class ComedoresApplicationTests {

    @Test
    void contextLoads() {
    }
}
