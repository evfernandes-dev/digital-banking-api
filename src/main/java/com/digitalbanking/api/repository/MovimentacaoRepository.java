package com.digitalbanking.api.repository;

import com.digitalbanking.api.entity.Movimentacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {

    // Mais recentes primeiro; o id desempata movimentações no mesmo instante.
    Page<Movimentacao> findByContaIdOrderByCriadaEmDescIdDesc(Long contaId, Pageable pageable);

}
