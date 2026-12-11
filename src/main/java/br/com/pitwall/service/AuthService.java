package br.com.pitwall.service;

import br.com.pitwall.dto.AuthDto.CadastroRequest;
import br.com.pitwall.dto.AuthDto.LoginRequest;
import br.com.pitwall.dto.AuthDto.LoginResponse;
import br.com.pitwall.exception.ApiException;
import br.com.pitwall.model.Usuario;
import br.com.pitwall.repository.UsuarioRepository;
import br.com.pitwall.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import static br.com.pitwall.dto.AuthDto.normalizarEmail;

/** Cadastro, login e consulta do usuário autenticado. */
@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder senhas, JwtService jwt) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.jwt = jwt;
    }

    /** O cadastro público sempre cria ENGENHEIRO; o ADMIN vem das variáveis de ambiente. */
    public Usuario cadastrar(CadastroRequest dados) {
        String email = normalizarEmail(dados.email());
        if (usuarios.existsByEmail(email)) {
            throw ApiException.conflito("Já existe um usuário com este e-mail");
        }
        return usuarios.save(new Usuario(dados.nome().trim(), email, senhas.encode(dados.senha()), "ENGENHEIRO"));
    }

    /** Mesma mensagem para e-mail inexistente e senha errada (não revela quais e-mails existem). */
    public LoginResponse login(LoginRequest dados) {
        Usuario usuario = usuarios.findByEmail(normalizarEmail(dados.email()))
                .filter(u -> senhas.matches(dados.senha(), u.getSenhaHash()))
                .orElseThrow(() -> ApiException.naoAutenticado("E-mail ou senha incorretos"));
        return new LoginResponse(jwt.gerarToken(usuario), "Bearer", jwt.getExpiracaoMinutos() + "m", jwt.getExpiracaoMinutos(), usuario);
    }

    public Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> ApiException.naoAutenticado("Usuário do token não existe mais"));
    }

    /** Cria o ADMIN inicial se ainda não existir. Retorna true se criou. */
    public boolean garantirAdmin(String nome, String email, String senha) {
        if (email == null || email.isBlank() || senha == null || senha.isBlank()) return false;
        String emailNormalizado = normalizarEmail(email);
        if (usuarios.existsByEmail(emailNormalizado)) return false;
        usuarios.save(new Usuario(nome, emailNormalizado, senhas.encode(senha), "ADMIN"));
        return true;
    }
}
