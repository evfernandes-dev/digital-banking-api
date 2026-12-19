package com.digitalbanking.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitalbanking.api.dto.ContaResponse;
import com.digitalbanking.api.dto.TransferenciaResponse;
import com.digitalbanking.api.exception.OperacaoInvalidaException;
import com.digitalbanking.api.exception.SaldoInsuficienteException;
import com.digitalbanking.api.service.TransferenciaService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TransferenciaController.class)
class TransferenciaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferenciaService transferenciaService;

    private static final String CORPO = """
            {"origemId":1,"destinoId":2,"valor":25.00}
            """;

    @Test
    void deveTransferirRetornando200ComOsDoisSaldos() throws Exception {
        when(transferenciaService.transferir(any())).thenReturn(new TransferenciaResponse(
                new ContaResponse(1L, "00000001", "Ana", new BigDecimal("75.00")),
                new ContaResponse(2L, "00000002", "Bia", new BigDecimal("25.00")),
                new BigDecimal("25.00")));

        mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origem.saldo").value(75.00))
                .andExpect(jsonPath("$.destino.saldo").value(25.00));
    }

    @Test
    void deveRetornar400QuandoFaltarDestino() throws Exception {
        mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"origemId":1,"valor":10.00}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A conta de destino é obrigatória."));

        verifyNoInteractions(transferenciaService);
    }

    @Test
    void deveRetornar409ComSaldoInsuficiente() throws Exception {
        when(transferenciaService.transferir(any()))
                .thenThrow(new SaldoInsuficienteException("Saldo insuficiente para realizar a transferência."));

        mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRetornar422ParaAMesmaConta() throws Exception {
        when(transferenciaService.transferir(any()))
                .thenThrow(new OperacaoInvalidaException("A conta de origem e a de destino devem ser diferentes."));

        mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isUnprocessableContent());
    }

}
