package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dto.PecaRequest;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.repositorio.PecaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PecaServiceTest {

    @Mock PecaRepository pecas;

    PecaService servico;

    @BeforeEach
    void preparar() {
        servico = new PecaService(pecas,
                Clock.fixed(Instant.parse("2026-12-08T13:00:00Z"), ZoneId.of("America/Sao_Paulo")));
    }

    @Test
    void criaPecaNormalizandoCodigoEPreco() {
        when(pecas.existsByCodigoIgnoreCase("SSD-512")).thenReturn(false);
        when(pecas.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var resposta = servico.criar(new PecaRequest("ssd-512", "SSD 512GB",
                new BigDecimal("289.999"), 5));

        assertThat(resposta.codigo()).isEqualTo("SSD-512");
        assertThat(resposta.preco()).isEqualByComparingTo("290.00");
        assertThat(resposta.estoque()).isEqualTo(5);
    }

    @Test
    void codigoDuplicadoFalha() {
        when(pecas.existsByCodigoIgnoreCase("SSD-512")).thenReturn(true);
        assertThatThrownBy(() -> servico.criar(new PecaRequest("SSD-512", "SSD",
                new BigDecimal("10.00"), 1)))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void baixaEDevolucaoDeEstoque() {
        var peca = new br.com.euowender.ordemservico.dominio.Peca("X", "Peça X",
                new BigDecimal("10.00"), 2, java.time.LocalDateTime.now());
        assertThat(peca.baixarEstoque(3)).isFalse();
        assertThat(peca.getEstoque()).isEqualTo(2);
        assertThat(peca.baixarEstoque(2)).isTrue();
        assertThat(peca.getEstoque()).isZero();
        peca.devolverEstoque(1);
        assertThat(peca.getEstoque()).isEqualTo(1);
    }
}
