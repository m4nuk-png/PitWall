package br.com.pitwall.controller;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.time.Instant;
import java.util.Map;

@RestController
@Tag(name = "Sistema")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    @SecurityRequirements
    @Operation(summary = "Verifica se a API e o banco estão no ar (use para 'acordar' o deploy)")
    public ResponseEntity<Map<String, Object>> health() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "UP", "banco", "UP", "horario", Instant.now().toString()));
        } catch (Exception e) {
            return ResponseEntity.status(503).body(Map.of("status", "DOWN", "banco", "DOWN", "horario", Instant.now().toString()));
        }
    }

    @Hidden
    @GetMapping("/")
    public RedirectView raiz() {
        return new RedirectView("/docs");
    }
}
