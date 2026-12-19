package com.digitalbanking.api.dto;

import com.digitalbanking.api.entity.Movimentacao;
import com.digitalbanking.api.entity.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.Instant;

public record MovimentacaoResponse(
        Long id,
        TipoMovimentacao tipo,
        BigDecimal valor,
        BigDecimal saldoApos,
        Long contraparteId,
        Instant criadaEm
) {

    public static MovimentacaoResponse from(Movimentacao movimentacao) {
        return new MovimentacaoResponse(
                movimentacao.getId(),
                movimentacao.getTipo(),
                movimentacao.getValor(),
                movimentacao.getSaldoApos(),
                movimentacao.getContraparteId(),
                movimentacao.getCriadaEm()
        );
    }

}
