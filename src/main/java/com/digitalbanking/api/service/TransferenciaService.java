package com.digitalbanking.api.service;

import com.digitalbanking.api.dto.ContaResponse;
import com.digitalbanking.api.dto.TransferenciaRequest;
import com.digitalbanking.api.dto.TransferenciaResponse;
import com.digitalbanking.api.entity.Conta;
import com.digitalbanking.api.entity.Movimentacao;
import com.digitalbanking.api.entity.TipoMovimentacao;
import com.digitalbanking.api.exception.ContaNaoEncontradaException;
import com.digitalbanking.api.exception.OperacaoInvalidaException;
import com.digitalbanking.api.exception.SaldoInsuficienteException;
import com.digitalbanking.api.repository.ContaRepository;
import com.digitalbanking.api.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferenciaService {

    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;

    public TransferenciaService(ContaRepository contaRepository, MovimentacaoRepository movimentacaoRepository) {
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    /**
     * Debita a origem e credita o destino na mesma transação.
     *
     * As duas contas são travadas com SELECT ... FOR UPDATE sempre na ordem
     * crescente de id. Se A transfere para B enquanto B transfere para A,
     * as duas transações pedem primeiro o lock da menor conta, então uma
     * espera a outra em vez de cada uma segurar um lock e esperar o outro
     * (deadlock).
     */
    @Transactional
    public TransferenciaResponse transferir(TransferenciaRequest request) {
        Long origemId = request.origemId();
        Long destinoId = request.destinoId();
        BigDecimal valor = request.valor();

        if (origemId.equals(destinoId)) {
            throw new OperacaoInvalidaException("A conta de origem e a de destino devem ser diferentes.");
        }

        Conta primeira = travar(Math.min(origemId, destinoId));
        Conta segunda = travar(Math.max(origemId, destinoId));
        Conta origem = primeira.getId().equals(origemId) ? primeira : segunda;
        Conta destino = origem == primeira ? segunda : primeira;

        if (origem.getSaldo().compareTo(valor) < 0) {
            throw new SaldoInsuficienteException("Saldo insuficiente para realizar a transferência.");
        }

        origem.setSaldo(origem.getSaldo().subtract(valor));
        destino.setSaldo(destino.getSaldo().add(valor));

        movimentacaoRepository.save(new Movimentacao(origem, TipoMovimentacao.TRANSFERENCIA_ENVIADA, valor, destino.getId()));
        movimentacaoRepository.save(new Movimentacao(destino, TipoMovimentacao.TRANSFERENCIA_RECEBIDA, valor, origem.getId()));

        return new TransferenciaResponse(ContaResponse.from(origem), ContaResponse.from(destino), valor);
    }

    private Conta travar(Long id) {
        return contaRepository.findByIdComBloqueio(id).orElseThrow(() -> new ContaNaoEncontradaException(id));
    }

}
