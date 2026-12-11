package br.com.pitwall.controller;

import br.com.pitwall.dto.AuthDto.CadastroRequest;
import br.com.pitwall.dto.AuthDto.LoginRequest;
import br.com.pitwall.dto.AuthDto.LoginResponse;
import br.com.pitwall.model.Usuario;
import br.com.pitwall.security.JwtFilter.UsuarioLogado;
import br.com.pitwall.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Cadastra um usuário com perfil ENGENHEIRO")
    public Usuario cadastrar(@Valid @RequestBody CadastroRequest dados) {
        return authService.cadastrar(dados);
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Autentica e devolve o token JWT")
    public LoginResponse login(@Valid @RequestBody LoginRequest dados) {
        return authService.login(dados);
    }

    @GetMapping("/me")
    @Operation(summary = "Dados do usuário dono do token (rota protegida)")
    public Usuario me(@AuthenticationPrincipal UsuarioLogado usuario) {
        return authService.buscar(usuario.id());
    }
}
