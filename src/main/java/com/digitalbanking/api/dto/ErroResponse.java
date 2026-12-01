package com.digitalbanking.api.dto;

public record ErroResponse(
        int status,
        String mensagem
) {
}
