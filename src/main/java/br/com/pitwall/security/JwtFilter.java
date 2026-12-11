package br.com.pitwall.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lê o cabeçalho "Authorization: Bearer <token>" e, se o token for válido,
 * registra o usuário e o perfil (ROLE_ADMIN ou ROLE_ENGENHEIRO) na requisição.
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cabecalho = request.getHeader("Authorization");
        if (cabecalho != null && cabecalho.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.validar(cabecalho.substring(7));
                UsuarioLogado usuario = new UsuarioLogado(
                        Long.valueOf(claims.getSubject()), claims.get("email", String.class), claims.get("perfil", String.class));
                var autenticacao = new UsernamePasswordAuthenticationToken(
                        usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.perfil())));
                SecurityContextHolder.getContext().setAuthentication(autenticacao);
            } catch (JwtException | IllegalArgumentException e) {
                // Token inválido: segue sem usuário e o Spring Security responde 401.
                request.setAttribute("erroToken", e instanceof io.jsonwebtoken.ExpiredJwtException ? "Token expirado" : "Token inválido");
            }
        }
        chain.doFilter(request, response);
    }

    /** Dados do usuário extraídos do token. */
    public record UsuarioLogado(Long id, String email, String perfil) {}
}
