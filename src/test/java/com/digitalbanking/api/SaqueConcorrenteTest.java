package com.digitalbanking.api;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.digitalbanking.api.dto.ContaRequest;
import com.digitalbanking.api.service.ContaService;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SaqueConcorrenteTest {

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
            .withDatabaseName("digital_banking")
            .withInitScript("db/schema.sql");

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Test
    void deveAutorizarApenasUmSaque(
            @Autowired ContaService contas, @Autowired MockMvc mvc) throws Exception {
        Long id = contas.criar(new ContaRequest("Teste")).id();
        contas.depositar(id, new BigDecimal("100.00"));

        var inicio = new CyclicBarrier(2);
        Callable<Integer> sacar = () -> {
            inicio.await(10, SECONDS);
            return mvc.perform(post("/contas/{id}/saque", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"valor\":80}"))
                    .andReturn().getResponse().getStatus();
        };

        try (var executor = Executors.newFixedThreadPool(2)) {
            var primeiro = executor.submit(sacar);
            var segundo = executor.submit(sacar);
            int[] respostas = {primeiro.get(20, SECONDS), segundo.get(20, SECONDS)};
            assertThat(respostas).containsExactlyInAnyOrder(200, 409);
        }

        assertThat(contas.buscarPorId(id).saldo()).isEqualByComparingTo("20.00");
    }
}
