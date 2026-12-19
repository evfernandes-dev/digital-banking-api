package com.digitalbanking.api.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import com.digitalbanking.api.dto.ContaRequest;
import com.digitalbanking.api.dto.TransferenciaRequest;
import com.digitalbanking.api.exception.SaldoInsuficienteException;
import com.digitalbanking.api.service.ContaService;
import com.digitalbanking.api.service.TransferenciaService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Dispara operações de verdade ao mesmo tempo contra o MySQL. Todas as
 * threads esperam um sinal de largada para maximizar a disputa pelos locks.
 */
class ConcorrenciaIntegracaoTest extends IntegracaoMySqlTest {

    @Autowired
    private ContaService contaService;

    @Autowired
    private TransferenciaService transferenciaService;

    @Test
    void saquesSimultaneosNuncaDeixamOSaldoNegativo() throws Exception {
        Long conta = contaService.criar(new ContaRequest("Concorrência")).id();
        contaService.depositar(conta, new BigDecimal("100.00"));

        // 10 saques de 20,00 sobre 100,00: exatamente 5 podem passar.
        List<Resultado> resultados = disparar(10, i -> () -> contaService.sacar(conta, new BigDecimal("20.00")));

        assertThat(resultados).filteredOn(r -> r == Resultado.OK).hasSize(5);
        assertThat(resultados).filteredOn(r -> r == Resultado.SALDO_INSUFICIENTE).hasSize(5);
        assertThat(contaService.buscarPorId(conta).saldo()).isEqualByComparingTo("0.00");
        assertThat(contaService.extrato(conta, 0, 100).totalItens()).isEqualTo(1 + 5);
    }

    @Test
    void transferenciasCruzadasNaoTravamNemCriamDinheiro() throws Exception {
        Long a = contaService.criar(new ContaRequest("Conta A")).id();
        Long b = contaService.criar(new ContaRequest("Conta B")).id();
        contaService.depositar(a, new BigDecimal("100.00"));
        contaService.depositar(b, new BigDecimal("100.00"));

        // 20 transferências A -> B e 20 B -> A ao mesmo tempo. Sem a ordem
        // fixa de locks, o MySQL abortaria parte delas por deadlock.
        List<Resultado> resultados = disparar(40, i -> () -> i % 2 == 0
                ? transferenciaService.transferir(new TransferenciaRequest(a, b, new BigDecimal("1.00")))
                : transferenciaService.transferir(new TransferenciaRequest(b, a, new BigDecimal("1.00"))));

        assertThat(resultados).containsOnly(Resultado.OK);
        BigDecimal saldoA = contaService.buscarPorId(a).saldo();
        BigDecimal saldoB = contaService.buscarPorId(b).saldo();
        assertThat(saldoA.add(saldoB)).isEqualByComparingTo("200.00");
        assertThat(saldoA).isEqualByComparingTo("100.00");
        assertThat(contaService.extrato(a, 0, 100).totalItens()).isEqualTo(1 + 40);
    }

    private enum Resultado { OK, SALDO_INSUFICIENTE }

    private interface Tarefa {
        Callable<Object> para(int indice);
    }

    private List<Resultado> disparar(int quantidade, Tarefa tarefa) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(quantidade);
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Resultado>> futuros = new ArrayList<>();
            for (int i = 0; i < quantidade; i++) {
                Callable<Object> operacao = tarefa.para(i);
                futuros.add(pool.submit(() -> {
                    largada.await();
                    try {
                        operacao.call();
                        return Resultado.OK;
                    } catch (SaldoInsuficienteException e) {
                        return Resultado.SALDO_INSUFICIENTE;
                    }
                }));
            }
            largada.countDown();
            List<Resultado> resultados = new ArrayList<>();
            for (Future<Resultado> futuro : futuros) {
                // Qualquer outra exceção (deadlock, timeout de lock) falha o teste aqui.
                resultados.add(futuro.get(60, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            pool.shutdownNow();
        }
    }

}
