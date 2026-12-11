package br.com.pitwall.dto;

import br.com.pitwall.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Objetos de entrada e saída da autenticação. */
public final class AuthDto {

    private AuthDto() {}

    public record CadastroRequest(
            @NotBlank(message = "Campo obrigatório") @Size(min = 2, max = 80, message = "Use de 2 a 80 caracteres") String nome,
            @NotBlank(message = "Campo obrigatório") @Email(message = "E-mail inválido") @Size(max = 120) String email,
            @NotBlank(message = "Campo obrigatório") @Size(min = 8, max = 72, message = "A senha deve ter pelo menos 8 caracteres") String senha) {}

    public record LoginRequest(
            @NotBlank(message = "Campo obrigatório") @Email(message = "E-mail inválido") String email,
            @NotBlank(message = "Informe a senha") String senha) {}

    public record LoginResponse(String token, String tipo, String expiraEm, long expiraEmMinutos, Usuario usuario) {}

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }
}
