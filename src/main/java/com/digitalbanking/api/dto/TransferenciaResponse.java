package com.digitalbanking.api.dto;

import java.math.BigDecimal;

public record TransferenciaResponse(
        ContaResponse origem,
        ContaResponse destino,
        BigDecimal valor
) {
}
