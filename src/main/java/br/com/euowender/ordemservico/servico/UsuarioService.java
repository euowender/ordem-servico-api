package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Usuario;
import br.com.euowender.ordemservico.dto.UsuarioRequest;
import br.com.euowender.ordemservico.dto.UsuarioResponse;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.excecao.RecursoNaoEncontradoException;
import br.com.euowender.ordemservico.repositorio.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final Clock relogio;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, Clock relogio) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.relogio = relogio;
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest requisicao) {
        String email = requisicao.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ConflitoException("Já existe um usuário com o e-mail " + email);
        }
        var usuario = new Usuario(requisicao.nome().trim(), email,
                passwordEncoder.encode(requisicao.senha()), requisicao.papel(), LocalDateTime.now(relogio));
        return UsuarioResponse.de(usuarios.save(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTecnicosAtivos() {
        return usuarios.findByPapelAndAtivoTrue(Papel.TECNICO).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public UsuarioResponse alternarAtivo(Long id, boolean ativo) {
        var usuario = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
        usuario.setAtivo(ativo);
        return UsuarioResponse.de(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarEntidade(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
    }
}
