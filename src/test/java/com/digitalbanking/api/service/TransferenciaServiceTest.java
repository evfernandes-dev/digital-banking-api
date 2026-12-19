package com.digitalbanking.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TransferenciaServiceTest {

    @Mock
    private ContaRepository contaRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private TransferenciaService transferenciaService;

    private Conta conta(Long id, String saldo) {
        Conta conta = new Conta(String.format("%08d", id), "Titular " + id);
        ReflectionTestUtils.setField(conta, "id", id);
        conta.setSaldo(new BigDecimal(saldo));
        when(contaRepository.findByIdComBloqueio(id)).thenReturn(Optional.of(conta));
        return conta;
    }

    @Test
    void deveDebitarOrigemCreditarDestinoERegistrarAsDuasPernas() {
        Conta origem = conta(1L, "100.00");
        Conta destino = conta(2L, "10.00");

        TransferenciaResponse response = transferenciaService.transferir(
                new TransferenciaRequest(1L, 2L, new BigDecimal("40.00")));

        assertThat(origem.getSaldo()).isEqualByComparingTo("60.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("50.00");
        assertThat(response.origem().saldo()).isEqualByComparingTo("60.00");
        assertThat(response.destino().saldo()).isEqualByComparingTo("50.00");

        ArgumentCaptor<Movimentacao> captor = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacaoRepository, times(2)).save(captor.capture());
        List<Movimentacao> pernas = captor.getAllValues();
        assertThat(pernas).extracting(Movimentacao::getTipo)
                .containsExactly(TipoMovimentacao.TRANSFERENCIA_ENVIADA, TipoMovimentacao.TRANSFERENCIA_RECEBIDA);
        assertThat(pernas).extracting(Movimentacao::getContraparteId).containsExactly(2L, 1L);
    }

    @Test
    void deveTravarContasNaOrdemCrescenteDeIdMesmoQuandoOrigemEhAMaior() {
        conta(7L, "100.00");
        conta(3L, "0.00");

        transferenciaService.transferir(new TransferenciaRequest(7L, 3L, new BigDecimal("1.00")));

        InOrder ordem = inOrder(contaRepository);
        ordem.verify(contaRepository).findByIdComBloqueio(3L);
        ordem.verify(contaRepository).findByIdComBloqueio(7L);
    }

    @Test
    void deveRecusarTransferenciaParaAMesmaContaSemTravarNada() {
        assertThatThrownBy(() -> transferenciaService.transferir(
                new TransferenciaRequest(1L, 1L, new BigDecimal("1.00"))))
                .isInstanceOf(OperacaoInvalidaException.class);

        verifyNoInteractions(contaRepository, movimentacaoRepository);
    }

    @Test
    void deveRecusarSaldoInsuficienteSemAlterarNenhumaConta() {
        Conta origem = conta(1L, "5.00");
        Conta destino = conta(2L, "0.00");

        assertThatThrownBy(() -> transferenciaService.transferir(
                new TransferenciaRequest(1L, 2L, new BigDecimal("5.01"))))
                .isInstanceOf(SaldoInsuficienteException.class);

        assertThat(origem.getSaldo()).isEqualByComparingTo("5.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("0.00");
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveRetornar404QuandoDestinoNaoExistir() {
        conta(1L, "100.00");
        when(contaRepository.findByIdComBloqueio(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferenciaService.transferir(
                new TransferenciaRequest(1L, 9L, new BigDecimal("1.00"))))
                .isInstanceOf(ContaNaoEncontradaException.class)
                .hasMessageContaining("9");
    }

}
