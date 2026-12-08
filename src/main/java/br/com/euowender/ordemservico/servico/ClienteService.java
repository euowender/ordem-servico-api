package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.Cliente;
import br.com.euowender.ordemservico.dominio.TipoCliente;
import br.com.euowender.ordemservico.dto.ClienteRequest;
import br.com.euowender.ordemservico.dto.ClienteResponse;
import br.com.euowender.ordemservico.dto.PaginaDTO;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.excecao.RecursoNaoEncontradoException;
import br.com.euowender.ordemservico.excecao.RequisicaoInvalidaException;
import br.com.euowender.ordemservico.repositorio.ClienteRepository;
import br.com.euowender.ordemservico.validacao.DocumentoUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ClienteService {

    private final ClienteRepository clientes;
    private final Clock relogio;

    public ClienteService(ClienteRepository clientes, Clock relogio) {
        this.clientes = clientes;
        this.relogio = relogio;
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest requisicao) {
        String documento = validarDocumento(requisicao);
        if (clientes.existsByDocumento(documento)) {
            throw new ConflitoException("Já existe um cliente com este documento");
        }
        var cliente = new Cliente(requisicao.nome().trim(), requisicao.tipo(), documento,
                vazioParaNulo(requisicao.email()), vazioParaNulo(requisicao.telefone()),
                vazioParaNulo(requisicao.endereco()), LocalDateTime.now(relogio));
        return ClienteResponse.de(clientes.save(cliente));
    }

    @Transactional
    public ClienteResponse atualizar(Long id, ClienteRequest requisicao) {
        var cliente = buscarEntidade(id);
        String documento = validarDocumento(requisicao);
        if (!documento.equals(cliente.getDocumento()) && clientes.existsByDocumento(documento)) {
            throw new ConflitoException("Já existe outro cliente com este documento");
        }
        // documento/tipo são identidade do cliente: não mudam após o cadastro
        cliente.atualizar(requisicao.nome().trim(), vazioParaNulo(requisicao.email()),
                vazioParaNulo(requisicao.telefone()), vazioParaNulo(requisicao.endereco()));
        return ClienteResponse.de(cliente);
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(Long id) {
        return ClienteResponse.de(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public PaginaDTO<ClienteResponse> listar(String nome, String documento, Pageable pageable) {
        String doc = documento == null ? null : DocumentoUtil.somenteDigitos(documento);
        return PaginaDTO.de(clientes.buscar(nome, doc, pageable).map(ClienteResponse::de));
    }

    @Transactional(readOnly = true)
    public Cliente buscarEntidade(Long id) {
        return clientes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", id));
    }

    /** Confere dígitos verificadores e coerência tipo × tamanho do documento. */
    private String validarDocumento(ClienteRequest requisicao) {
        String documento = DocumentoUtil.somenteDigitos(requisicao.documento());
        boolean tamanhoOk = requisicao.tipo() == TipoCliente.PF
                ? documento.length() == 11
                : documento.length() == 14;
        if (!tamanhoOk) {
            throw new RequisicaoInvalidaException(requisicao.tipo() == TipoCliente.PF
                    ? "Cliente PF deve informar um CPF com 11 dígitos"
                    : "Cliente PJ deve informar um CNPJ com 14 dígitos");
        }
        if (!DocumentoUtil.documentoValido(documento)) {
            throw new RequisicaoInvalidaException("Documento com dígito verificador inválido");
        }
        return documento;
    }

    private String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
