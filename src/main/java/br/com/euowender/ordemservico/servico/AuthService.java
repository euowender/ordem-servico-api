package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dto.LoginRequest;
import br.com.euowender.ordemservico.dto.LoginResponse;
import br.com.euowender.ordemservico.repositorio.UsuarioRepository;
import br.com.euowender.ordemservico.seguranca.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Autentica por e-mail/senha (BCrypt). E-mail inexistente, senha errada e
     * usuário inativo produzem a mesma resposta 401, sem revelar qual parte falhou.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest requisicao) {
        var usuario = usuarios.findByEmailIgnoreCase(requisicao.email().trim())
                .filter(u -> u.isAtivo() && passwordEncoder.matches(requisicao.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new BadCredentialsException("credenciais inválidas"));
        var token = jwtService.gerar(usuario);
        return new LoginResponse(token.token(), "Bearer", token.expiraEm(),
                new LoginResponse.UsuarioResumo(usuario.getId(), usuario.getNome(),
                        usuario.getEmail(), usuario.getPapel()));
    }
}
