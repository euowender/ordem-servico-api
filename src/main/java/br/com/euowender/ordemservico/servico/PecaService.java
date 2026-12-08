package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.Peca;
import br.com.euowender.ordemservico.dto.PaginaDTO;
import br.com.euowender.ordemservico.dto.PecaRequest;
import br.com.euowender.ordemservico.dto.PecaResponse;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.excecao.RecursoNaoEncontradoException;
import br.com.euowender.ordemservico.repositorio.PecaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class PecaService {

    private final PecaRepository pecas;
    private final Clock relogio;

    public PecaService(PecaRepository pecas, Clock relogio) {
        this.pecas = pecas;
        this.relogio = relogio;
    }

    @Transactional
    public PecaResponse criar(PecaRequest requisicao) {
        String codigo = requisicao.codigo().trim().toUpperCase();
        if (pecas.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflitoException("Já existe uma peça com o código " + codigo);
        }
        var peca = new Peca(codigo, requisicao.nome().trim(),
                requisicao.preco().setScale(2, RoundingMode.HALF_UP), requisicao.estoque(),
                LocalDateTime.now(relogio));
        return PecaResponse.de(pecas.save(peca));
    }

    @Transactional
    public PecaResponse atualizar(Long id, PecaRequest requisicao) {
        var peca = buscarEntidade(id);
        peca.atualizar(requisicao.nome().trim(),
                requisicao.preco().setScale(2, RoundingMode.HALF_UP), requisicao.estoque());
        return PecaResponse.de(peca);
    }

    @Transactional(readOnly = true)
    public PecaResponse buscar(Long id) {
        return PecaResponse.de(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public PaginaDTO<PecaResponse> listar(String termo, boolean somenteComEstoque, Pageable pageable) {
        return PaginaDTO.de(pecas.buscar(termo, somenteComEstoque, pageable).map(PecaResponse::de));
    }

    @Transactional(readOnly = true)
    public Peca buscarEntidade(Long id) {
        return pecas.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Peça", id));
    }
}
