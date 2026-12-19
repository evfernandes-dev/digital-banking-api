-- Extrato imutável: cada alteração de saldo gera uma linha aqui.
-- saldo_apos guarda o saldo da conta logo depois da operação, então o
-- extrato pode ser conferido linha a linha sem recalcular tudo.
CREATE TABLE movimentacoes (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    conta_id        BIGINT        NOT NULL,
    tipo            VARCHAR(30)   NOT NULL,
    valor           DECIMAL(19,2) NOT NULL,
    saldo_apos      DECIMAL(19,2) NOT NULL,
    contraparte_id  BIGINT        NULL,
    criada_em       DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_movimentacao_conta FOREIGN KEY (conta_id) REFERENCES contas (id),
    CONSTRAINT fk_movimentacao_contraparte FOREIGN KEY (contraparte_id) REFERENCES contas (id),
    CONSTRAINT ck_movimentacao_valor_positivo CHECK (valor > 0),
    INDEX idx_movimentacao_conta_data (conta_id, criada_em, id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- Segunda barreira contra saldo negativo, além da regra no service.
ALTER TABLE contas
    ADD CONSTRAINT ck_conta_saldo_nao_negativo CHECK (saldo >= 0);
