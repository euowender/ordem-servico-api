package br.com.euowender.ordemservico.seguranca;

import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/** Emissão e validação de JWT HS256 (assinatura HMAC-SHA256, expiração configurável). */
@Service
public class JwtService {

    private final SecretKey chave;
    private final long expiracaoHoras;
    private final Clock relogio;

    public JwtService(@Value("${app.jwt.secret}") String segredo,
                      @Value("${app.jwt.expiracao-horas:8}") long expiracaoHoras,
                      Clock relogio) {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret deve ter pelo menos 32 bytes");
        }
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.expiracaoHoras = expiracaoHoras;
        this.relogio = relogio;
    }

    public TokenGerado gerar(Usuario usuario) {
        Instant agora = relogio.instant();
        Instant expira = agora.plusSeconds(expiracaoHoras * 3600);
        String token = Jwts.builder()
                .subject(usuario.getEmail())
                .claim("nome", usuario.getNome())
                .claim("papel", usuario.getPapel().name())
                .claim("uid", usuario.getId())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expira))
                .signWith(chave)
                .compact();
        return new TokenGerado(token, LocalDateTime.ofInstant(expira, ZoneId.systemDefault()));
    }

    /** Retorna as claims se o token for íntegro e vigente; lança JwtException caso contrário. */
    public Claims validar(String token) {
        return Jwts.parser()
                .verifyWith(chave)
                .clock(() -> Date.from(relogio.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public UsuarioAutenticado autenticadoDe(Claims claims) {
        Long uid = claims.get("uid", Number.class) == null ? null : claims.get("uid", Number.class).longValue();
        return new UsuarioAutenticado(
                uid,
                claims.getSubject(),
                claims.get("nome", String.class),
                Papel.valueOf(claims.get("papel", String.class)));
    }

    public record TokenGerado(String token, LocalDateTime expiraEm) {
    }
}
