package com.digitalbanking.api.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitalbanking.api.dto.ContaRequest;
import com.digitalbanking.api.dto.MovimentacaoResponse;
import com.digitalbanking.api.entity.TipoMovimentacao;
import com.digitalbanking.api.service.ContaService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

class ExtratoIntegracaoTest extends IntegracaoMySqlTest {

    @Autowired
    private ContaService contaService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void flywayAplicaAsDuasMigracoes() {
        Integer aplicadas = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success = 1 and version in ('1', '2')",
                Integer.class);
        assertThat(aplicadas).isEqualTo(2);
    }

    @Test
    void extratoRegistraCadaOperacaoComSaldoAposMaisRecentePrimeiro() throws Exception {
        Long id = contaService.criar(new ContaRequest("Bruna Lima")).id();
        contaService.depositar(id, new BigDecimal("100.00"));
        contaService.sacar(id, new BigDecimal("30.00"));
        contaService.depositar(id, new BigDecimal("5.50"));

        var extrato = contaService.extrato(id, 0, 20);

        assertThat(extrato.totalItens()).isEqualTo(3);
        assertThat(extrato.itens()).extracting(MovimentacaoResponse::tipo)
                .containsExactly(TipoMovimentacao.DEPOSITO, TipoMovimentacao.SAQUE, TipoMovimentacao.DEPOSITO);
        assertThat(extrato.itens()).extracting(m -> m.saldoApos().toPlainString())
                .containsExactly("75.50", "70.00", "100.00");

        mockMvc.perform(get("/contas/{id}/extrato", id).param("tamanho", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andExpect(jsonPath("$.totalItens").value(3))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void bancoRecusaSaldoNegativoMesmoSemPassarPeloService() {
        Long id = contaService.criar(new ContaRequest("Caio Souza")).id();

        assertThatThrownBy(() -> jdbc.update("update contas set saldo = -1 where id = ?", id))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_conta_saldo_nao_negativo");
    }

}
