package com.digitalbanking.api.service;

import com.digitalbanking.api.dto.ContaRequest;
import com.digitalbanking.api.dto.ContaResponse;
import com.digitalbanking.api.entity.Conta;
import com.digitalbanking.api.repository.ContaRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Service com as regras de negócio das contas.
@Service
public class ContaService {

    private static final int LIMITE_NUMERO_CONTA = 100_000_000;

    private final ContaRepository contaRepository;

    public ContaService(ContaRepository contaRepository) {
        this.contaRepository = contaRepository;
    }

    @Transactional
    public ContaResponse criar(ContaRequest request) {
        Conta conta = new Conta(gerarNumero(), request.titular().trim());
        return ContaResponse.from(contaRepository.save(conta));
    }

    @Transactional(readOnly = true)
    public List<ContaResponse> listar() {
        return contaRepository.findAll(Sort.by("id")).stream()
                .map(ContaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContaResponse buscarPorId(Long id) {
        return ContaResponse.from(buscarConta(id));
    }

    @Transactional
    public ContaResponse depositar(Long contaId, BigDecimal valor) {
        Conta conta = buscarComBloqueio(contaId);
        conta.setSaldo(conta.getSaldo().add(valor));
        return ContaResponse.from(conta);
    }

    @Transactional
    public ContaResponse sacar(Long contaId, BigDecimal valor) {
        Conta conta = buscarComBloqueio(contaId);

        if (conta.getSaldo().compareTo(valor) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Saldo insuficiente para realizar o saque.");
        }

        conta.setSaldo(conta.getSaldo().subtract(valor));
        return ContaResponse.from(conta);
    }

    private Conta buscarConta(Long id) {
        return buscarOuLancar(contaRepository.findById(id), id);
    }

    private Conta buscarComBloqueio(Long id) {
        return buscarOuLancar(contaRepository.findByIdComBloqueio(id), id);
    }

    private Conta buscarOuLancar(Optional<Conta> encontrada, Long id) {
        return encontrada.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Conta não encontrada: id " + id));
    }

    private String gerarNumero() {
        return String.format("%08d", ThreadLocalRandom.current().nextInt(LIMITE_NUMERO_CONTA));
    }

}
