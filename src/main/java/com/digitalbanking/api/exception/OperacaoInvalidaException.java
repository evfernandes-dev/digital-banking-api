package com.digitalbanking.api.exception;

/**
 * Regra de negócio violada por uma requisição bem formada
 * (por exemplo, transferir para a própria conta).
 */
public class OperacaoInvalidaException extends RuntimeException {

    public OperacaoInvalidaException(String mensagem) {
        super(mensagem);
    }

}
