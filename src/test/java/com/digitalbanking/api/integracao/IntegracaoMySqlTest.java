package com.digitalbanking.api.integracao;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.mysql.MySQLContainer;

/**
 * Base dos testes de integração: sobe um MySQL 8.4 real em container,
 * aplica as migrações do Flyway e valida as entidades com ddl-auto=validate.
 *
 * O container é um singleton iniciado uma vez para toda a suíte (o Ryuk do
 * Testcontainers o remove no fim). Com @Container ele pararia ao fim de cada
 * classe, mas o contexto do Spring fica em cache entre as classes e
 * continuaria apontando para o banco já desligado.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegracaoMySqlTest {

    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    static {
        MYSQL.start();
    }

}
