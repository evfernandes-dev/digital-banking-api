package com.digitalbanking.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ContaServiceTest {

    @Mock
    private ContaRepository contaRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private ContaService contaService;

    private Conta contaComSaldo(Long id, String numero, String saldo) {
        Conta conta = new Conta(numero, "Ana Silva");
        ReflectionTestUtils.setField(conta, "id", id);
        conta.setSaldo(new BigDecimal(saldo));
        return conta;
    }

    @Test
    void deveCriarContaComSaldoZero() {
        when(contaRepository.save(any(Conta.class))).thenAnswer(invocation -> {
            Conta conta = invocation.getArgument(0);
            ReflectionTestUtils.setField(conta, "id", 5L);
            return conta;
        });

        ContaResponse response = contaService.criar(new ContaRequest("Ana Silva"));

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.numero()).hasSize(8);
        assertThat(response.titular()).isEqualTo("Ana Silva");
        assertThat(response.saldo()).isEqualByComparingTo("0.00");
    }

    @Test
    void deveSortearOutroNumeroQuandoJaExistir() {
        when(contaRepository.existsByNumero(anyString())).thenReturn(true, false);
        when(contaRepository.save(any(Conta.class))).thenAnswer(inv -> inv.getArgument(0));

        ContaResponse response = contaService.criar(new ContaRequest("Ana Silva"));

        ArgumentCaptor<String> sorteados = ArgumentCaptor.forClass(String.class);
        verify(contaRepository, times(2)).existsByNumero(sorteados.capture());
        assertThat(response.numero()).isEqualTo(sorteados.getAllValues().getLast());
    }

    @Test
    void deveListarContasPaginadasOrdenadasPorId() {
        when(contaRepository.findAll(PageRequest.of(1, 2, Sort.by("id")))).thenAnswer(inv -> new PageImpl<>(
                List.of(contaComSaldo(3L, "00000003", "10.00")), inv.getArgument(0), 3));

        PaginaResponse<ContaResponse> pagina = contaService.listar(1, 2);

        assertThat(pagina.itens()).extracting(ContaResponse::id).containsExactly(3L);
        assertThat(pagina.totalItens()).isEqualTo(3);
        assertThat(pagina.totalPaginas()).isEqualTo(2);
    }

    @Test
    void deveLimitarPaginaETamanhoDaListaDeContas() {
        when(contaRepository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<Conta>(List.of(), inv.getArgument(0), 0));

        assertThat(contaService.listar(-1, 5000).tamanho()).isEqualTo(ContaService.TAMANHO_MAXIMO_PAGINA);

        PaginaResponse<ContaResponse> ultima = contaService.listar(Integer.MAX_VALUE, 5000);
        assertThat((long) ultima.pagina() * ultima.tamanho()).isLessThanOrEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void deveBuscarContaPorId() {
        when(contaRepository.findById(1L)).thenReturn(Optional.of(contaComSaldo(1L, "00000001", "100.00")));

        ContaResponse response = contaService.buscarPorId(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.saldo()).isEqualByComparingTo("100.00");
    }

    @Test
    void deveLancarExcecaoQuandoContaNaoExistir() {
        when(contaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.buscarPorId(99L))
                .isInstanceOf(ContaNaoEncontradaException.class);
    }

    @Test
    void deveDepositarSomandoAoSaldo() {
        Conta conta = contaComSaldo(1L, "00000001", "100.00");
        when(contaRepository.findByIdComBloqueio(1L)).thenReturn(Optional.of(conta));

        ContaResponse response = contaService.depositar(1L, new BigDecimal("50.00"));

        assertThat(response.saldo()).isEqualByComparingTo("150.00");
        Movimentacao registrada = capturarMovimentacao();
        assertThat(registrada.getTipo()).isEqualTo(TipoMovimentacao.DEPOSITO);
        assertThat(registrada.getValor()).isEqualByComparingTo("50.00");
        assertThat(registrada.getSaldoApos()).isEqualByComparingTo("150.00");
    }

    @Test
    void deveSacarSubtraindoDoSaldo() {
        Conta conta = contaComSaldo(1L, "00000001", "100.00");
        when(contaRepository.findByIdComBloqueio(1L)).thenReturn(Optional.of(conta));

        ContaResponse response = contaService.sacar(1L, new BigDecimal("40.00"));

        assertThat(response.saldo()).isEqualByComparingTo("60.00");
        Movimentacao registrada = capturarMovimentacao();
        assertThat(registrada.getTipo()).isEqualTo(TipoMovimentacao.SAQUE);
        assertThat(registrada.getSaldoApos()).isEqualByComparingTo("60.00");
    }

    @Test
    void deveRejeitarSaqueComSaldoInsuficiente() {
        Conta conta = contaComSaldo(1L, "00000001", "10.00");
        when(contaRepository.findByIdComBloqueio(1L)).thenReturn(Optional.of(conta));

        assertThatThrownBy(() -> contaService.sacar(1L, new BigDecimal("50.00")))
                .isInstanceOf(SaldoInsuficienteException.class);

        assertThat(conta.getSaldo()).isEqualByComparingTo("10.00");
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveLimitarTamanhoDaPaginaDoExtrato() {
        when(contaRepository.findById(1L)).thenReturn(Optional.of(contaComSaldo(1L, "00000001", "0.00")));
        when(movimentacaoRepository.findByContaIdOrderByCriadaEmDescIdDesc(eq(1L), any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<Movimentacao>(List.of(), inv.getArgument(1), 0));

        PaginaResponse<MovimentacaoResponse> pagina = contaService.extrato(1L, -3, 5000);

        assertThat(pagina.pagina()).isZero();
        assertThat(pagina.tamanho()).isEqualTo(ContaService.TAMANHO_MAXIMO_PAGINA);
    }

    @Test
    void deveRetornar404NoExtratoDeContaInexistente() {
        when(contaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.extrato(99L, 0, 20))
                .isInstanceOf(ContaNaoEncontradaException.class);
        verify(movimentacaoRepository, never()).findByContaIdOrderByCriadaEmDescIdDesc(anyLong(), any());
    }

    private Movimentacao capturarMovimentacao() {
        ArgumentCaptor<Movimentacao> captor = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacaoRepository).save(captor.capture());
        return captor.getValue();
    }

}
