package com.digitalbanking.api.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitalbanking.api.dto.ContaRequest;
import com.digitalbanking.api.dto.MovimentacaoResponse;
import com.digitalbanking.api.entity.TipoMovimentacao;
import com.digitalbanking.api.service.ContaService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class TransferenciaIntegracaoTest extends IntegracaoMySqlTest {

    @Autowired
    private ContaService contaService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void transferenciaPelaApiMoveOSaldoEApareceNosDoisExtratos() throws Exception {
        Long ana = contaService.criar(new ContaRequest("Ana")).id();
        Long bia = contaService.criar(new ContaRequest("Bia")).id();
        contaService.depositar(ana, new BigDecimal("80.00"));

        mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"origemId\":%d,\"destinoId\":%d,\"valor\":30.00}".formatted(ana, bia)))
                .andExpect(status().isOk());

        assertThat(contaService.buscarPorId(ana).saldo()).isEqualByComparingTo("50.00");
        assertThat(contaService.buscarPorId(bia).saldo()).isEqualByComparingTo("30.00");

        MovimentacaoResponse enviada = contaService.extrato(ana, 0, 1).itens().getFirst();
        MovimentacaoResponse recebida = contaService.extrato(bia, 0, 1).itens().getFirst();
        assertThat(enviada.tipo()).isEqualTo(TipoMovimentacao.TRANSFERENCIA_ENVIADA);
        assertThat(enviada.contraparteId()).isEqualTo(bia);
        assertThat(recebida.tipo()).isEqualTo(TipoMovimentacao.TRANSFERENCIA_RECEBIDA);
        assertThat(recebida.contraparteId()).isEqualTo(ana);
    }

    @Test
    void transferenciaRecusadaNaoDeixaRastroNoBanco() throws Exception {
        Long ana = contaService.criar(new ContaRequest("Ana")).id();
        Long bia = contaService.criar(new ContaRequest("Bia")).id();
        contaService.depositar(ana, new BigDecimal("10.00"));

        mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"origemId\":%d,\"destinoId\":%d,\"valor\":10.01}".formatted(ana, bia)))
                .andExpect(status().isConflict());

        assertThat(contaService.buscarPorId(ana).saldo()).isEqualByComparingTo("10.00");
        assertThat(contaService.extrato(bia, 0, 20).totalItens()).isZero();
    }

}
