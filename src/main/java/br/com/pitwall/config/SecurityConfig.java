package br.com.pitwall.config;

import br.com.pitwall.exception.GlobalExceptionHandler;
import br.com.pitwall.security.JwtFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Regras de segurança:
 * - rotas públicas: cadastro, login, /health e Swagger;
 * - todas as outras exigem token JWT (sem token -> 401);
 * - o perfil exigido em cada operação fica no controller com @PreAuthorize (perfil errado -> 403).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http, JwtFilter jwtFilter, ObjectMapper json) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {}) // usa o bean corsConfigurationSource abaixo
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/cadastro", "/api/auth/login").permitAll()
                        .requestMatchers("/", "/health", "/docs", "/docs/**", "/swagger-ui/**", "/openapi.json/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> {
                            Object erroToken = req.getAttribute("erroToken");
                            escrever(json, res, HttpStatus.UNAUTHORIZED,
                                    erroToken != null ? erroToken.toString() : "Token de acesso ausente ou inválido", req.getRequestURI());
                        })
                        .accessDeniedHandler((req, res, ex) -> escrever(json, res, HttpStatus.FORBIDDEN,
                                "Seu perfil não tem permissão para esta operação", req.getRequestURI())))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /**
     * CORS: libera o front-end (Next.js) a chamar a API pelo navegador.
     * Em desenvolvimento aceita qualquer porta de localhost/127.0.0.1 (ex.: 3000 e 3001).
     * Para o front publicado, informe a URL em CORS_ORIGINS (separe várias por vírgula).
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${pitwall.cors-origins:}") String origensExtras) {
        List<String> origens = new ArrayList<>(List.of("http://localhost:*", "http://127.0.0.1:*"));
        Arrays.stream(origensExtras.split(",")).map(String::trim).filter(o -> !o.isEmpty()).forEach(origens::add);

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(origens);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setExposedHeaders(List.of("Location"));
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        fonte.registerCorsConfiguration("/**", config);
        return fonte;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static void escrever(ObjectMapper json, HttpServletResponse res, HttpStatus status, String mensagem, String caminho)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        json.writeValue(res.getOutputStream(), GlobalExceptionHandler.corpo(status, mensagem, caminho, null));
    }
}
