package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.TipoCliente;
import br.com.euowender.ordemservico.dto.ClienteRequest;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.excecao.RequisicaoInvalidaException;
import br.com.euowender.ordemservico.repositorio.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClienteServiceTest {

    @Mock ClienteRepository clientes;

    ClienteService servico;

    @BeforeEach
    void preparar() {
        servico = new ClienteService(clientes,
                Clock.fixed(Instant.parse("2026-12-08T13:00:00Z"), ZoneId.of("America/Sao_Paulo")));
    }

    @Test
    void criaClientePfNormalizandoDocumento() {
        when(clientes.existsByDocumento("52998224725")).thenReturn(false);
        when(clientes.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var resposta = servico.criar(new ClienteRequest("Maria", TipoCliente.PF,
                "529.982.247-25", "maria@exemplo.com", "11999990001", null));

        assertThat(resposta.documento()).isEqualTo("52998224725");
        assertThat(resposta.documentoFormatado()).isEqualTo("529.982.247-25");
    }

    @Test
    void criaClientePjComCnpj() {
        when(clientes.existsByDocumento("11222333000181")).thenReturn(false);
        when(clientes.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var resposta = servico.criar(new ClienteRequest("Empresa", TipoCliente.PJ,
                "11.222.333/0001-81", null, null, null));

        assertThat(resposta.documentoFormatado()).isEqualTo("11.222.333/0001-81");
    }

    @Test
    void pfComCnpjFalha() {
        assertThatThrownBy(() -> servico.criar(new ClienteRequest("Maria", TipoCliente.PF,
                "11222333000181", null, null, null)))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("CPF");
    }

    @Test
    void pjComCpfFalha() {
        assertThatThrownBy(() -> servico.criar(new ClienteRequest("Empresa", TipoCliente.PJ,
                "52998224725", null, null, null)))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("CNPJ");
    }

    @Test
    void documentoComDigitoInvalidoFalha() {
        assertThatThrownBy(() -> servico.criar(new ClienteRequest("Maria", TipoCliente.PF,
                "52998224724", null, null, null)))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("dígito verificador");
    }

    @Test
    void documentoDuplicadoFalha() {
        when(clientes.existsByDocumento("52998224725")).thenReturn(true);
        assertThatThrownBy(() -> servico.criar(new ClienteRequest("Maria", TipoCliente.PF,
                "52998224725", null, null, null)))
                .isInstanceOf(ConflitoException.class);
    }
}
