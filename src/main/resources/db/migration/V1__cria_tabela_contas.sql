-- Valor monetário sempre em DECIMAL(19,2).
CREATE TABLE contas (
    id       BIGINT        NOT NULL AUTO_INCREMENT,
    numero   VARCHAR(20)   NOT NULL,
    titular  VARCHAR(120)  NOT NULL,
    saldo    DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (id),
    CONSTRAINT uk_conta_numero UNIQUE (numero)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
