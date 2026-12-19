package com.digitalbanking.api.integracao;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/**
 * Base dos testes de integração: sobe um MySQL 8.4 real em container,
 * aplica as migrações do Flyway e valida as entidades com ddl-auto=validate.
 * O container é estático e compartilhado entre as classes que herdam daqui.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
abstract class IntegracaoMySqlTest {

    @Container
    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

}
