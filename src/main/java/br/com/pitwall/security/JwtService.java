package br.com.pitwall.security;

import br.com.pitwall.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/** Gera e valida os tokens JWT. A chave vem da variável de ambiente JWT_SECRET. */
@Service
public class JwtService {

    private final SecretKey chave;
    private final long expiracaoMinutos;

    public JwtService(@Value("${pitwall.jwt.secret}") String segredo,
                      @Value("${pitwall.jwt.expiracao-minutos}") long expiracaoMinutos) {
        if (segredo == null || segredo.length() < 32) {
            throw new IllegalStateException("JWT_SECRET ausente ou com menos de 32 caracteres. "
                    + "Crie o arquivo .env na raiz do projeto com: cp .env.example .env");
        }
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.expiracaoMinutos = expiracaoMinutos;
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("email", usuario.getEmail())
                .claim("perfil", usuario.getPerfil())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(expiracaoMinutos, ChronoUnit.MINUTES)))
                .signWith(chave)
                .compact();
    }

    /** Lança exceção se o token for inválido, adulterado ou expirado. */
    public Claims validar(String token) {
        return Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
    }

    public long getExpiracaoMinutos() {
        return expiracaoMinutos;
    }
}
