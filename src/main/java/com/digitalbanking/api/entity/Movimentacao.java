package com.digitalbanking.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Linha do extrato. Não tem setters: depois de gravada, uma movimentação
 * nunca muda. Correções viram novas movimentações.
 */
@Entity
@Table(name = "movimentacoes")
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    private Conta conta;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private TipoMovimentacao tipo;

    @Column(name = "valor", nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(name = "saldo_apos", nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoApos;

    @Column(name = "contraparte_id")
    private Long contraparteId;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    // Construtor vazio exigido pelo JPA.
    protected Movimentacao() {
    }

    public Movimentacao(Conta conta, TipoMovimentacao tipo, BigDecimal valor, Long contraparteId) {
        this.conta = conta;
        this.tipo = tipo;
        this.valor = valor;
        this.saldoApos = conta.getSaldo();
        this.contraparteId = contraparteId;
    }

    @PrePersist
    void aoGravar() {
        if (criadaEm == null) {
            criadaEm = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Conta getConta() {
        return conta;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public BigDecimal getSaldoApos() {
        return saldoApos;
    }

    public Long getContraparteId() {
        return contraparteId;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

}
