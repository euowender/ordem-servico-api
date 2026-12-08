package br.com.euowender.ordemservico.seguranca;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lê o cabeçalho Authorization: Bearer &lt;token&gt;, valida o JWT e popula o
 * SecurityContext com o papel do usuário. Token ausente deixa a requisição seguir
 * anônima (a autorização decide); token presente mas inválido/expirado → 401 ProblemDetail.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecalho == null || !cabecalho.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }
        String token = cabecalho.substring("Bearer ".length()).trim();
        try {
            UsuarioAutenticado usuario = jwtService.autenticadoDe(jwtService.validar(token));
            var autenticacao = new UsernamePasswordAuthenticationToken(
                    usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.papel().name())));
            SecurityContextHolder.getContext().setAuthentication(autenticacao);
            chain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            ProblemasHttp.escrever(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Não autenticado", "Token inválido ou expirado; faça login novamente.",
                    "nao-autenticado", request.getRequestURI());
        }
    }
}
