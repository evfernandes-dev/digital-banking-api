package com.digitalbanking.api.service;

import com.digitalbanking.api.dto.ContaRequest;
import com.digitalbanking.api.dto.ContaResponse;
import com.digitalbanking.api.dto.MovimentacaoResponse;
import com.digitalbanking.api.dto.PaginaResponse;
import com.digitalbanking.api.entity.Conta;
import com.digitalbanking.api.entity.Movimentacao;
import com.digitalbanking.api.entity.TipoMovimentacao;
import com.digitalbanking.api.exception.ContaNaoEncontradaException;
import com.digitalbanking.api.exception.SaldoInsuficienteException;
import com.digitalbanking.api.repository.ContaRepository;
import com.digitalbanking.api.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContaService {

    private static final int LIMITE_NUMERO_CONTA = 100_000_000;
    static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;

    public ContaService(ContaRepository contaRepository, MovimentacaoRepository movimentacaoRepository) {
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    @Transactional
    public ContaResponse criar(ContaRequest request) {
        Conta conta = new Conta(gerarNumero(), request.titular().trim());
        return ContaResponse.from(contaRepository.save(conta));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ContaResponse> listar(int pagina, int tamanho) {
        var page = contaRepository.findAll(limitar(pagina, tamanho).withSort(Sort.by("id")));
        return PaginaResponse.de(page, ContaResponse::from);
    }

    @Transactional(readOnly = true)
    public ContaResponse buscarPorId(Long id) {
        return ContaResponse.from(buscarConta(id));
    }

    @Transactional
    public ContaResponse depositar(Long contaId, BigDecimal valor) {
        Conta conta = buscarComBloqueio(contaId);
        conta.setSaldo(conta.getSaldo().add(valor));
        registrar(conta, TipoMovimentacao.DEPOSITO, valor, null);
        return ContaResponse.from(conta);
    }

    @Transactional
    public ContaResponse sacar(Long contaId, BigDecimal valor) {
        Conta conta = buscarComBloqueio(contaId);

        if (conta.getSaldo().compareTo(valor) < 0) {
            throw new SaldoInsuficienteException("Saldo insuficiente para realizar o saque.");
        }

        conta.setSaldo(conta.getSaldo().subtract(valor));
        registrar(conta, TipoMovimentacao.SAQUE, valor, null);
        return ContaResponse.from(conta);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<MovimentacaoResponse> extrato(Long contaId, int pagina, int tamanho) {
        buscarConta(contaId);
        var page = movimentacaoRepository.findByContaIdOrderByCriadaEmDescIdDesc(contaId, limitar(pagina, tamanho));
        return PaginaResponse.de(page, MovimentacaoResponse::from);
    }

    // O teto da página evita que o deslocamento passe do maior int, o que virava erro 500.
    private PageRequest limitar(int pagina, int tamanho) {
        return PageRequest.of(
                Math.clamp(pagina, 0, Integer.MAX_VALUE / TAMANHO_MAXIMO_PAGINA),
                Math.clamp(tamanho, 1, TAMANHO_MAXIMO_PAGINA));
    }

    void registrar(Conta conta, TipoMovimentacao tipo, BigDecimal valor, Long contraparteId) {
        movimentacaoRepository.save(new Movimentacao(conta, tipo, valor, contraparteId));
    }

    Conta buscarComBloqueio(Long id) {
        return buscarOuLancar(contaRepository.findByIdComBloqueio(id), id);
    }

    private Conta buscarConta(Long id) {
        return buscarOuLancar(contaRepository.findById(id), id);
    }

    private Conta buscarOuLancar(Optional<Conta> encontrada, Long id) {
        return encontrada.orElseThrow(() -> new ContaNaoEncontradaException(id));
    }

    // Sorteia de novo se o número já existe; a constraint única do banco continua valendo.
    private String gerarNumero() {
        String numero;
        do {
            numero = String.format("%08d", ThreadLocalRandom.current().nextInt(LIMITE_NUMERO_CONTA));
        } while (contaRepository.existsByNumero(numero));
        return numero;
    }

}
