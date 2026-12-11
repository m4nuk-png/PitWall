package br.com.pitwall.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;

/**
 * Tratamento global de exceções: toda falha vira um JSON no mesmo formato
 * ({@link ErroResponse}) e com o status HTTP correto, nunca um "erro 500" genérico.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Erros de negócio lançados pelos services (404, 409...). */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErroResponse> negocio(ApiException e, HttpServletRequest req) {
        return resposta(e.getStatus(), e.getMessage(), req, null);
    }

    /** Falhas de validação do corpo (@Valid) -> 400 com a lista de campos. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException e, HttpServletRequest req) {
        List<ErroResponse.CampoInvalido> campos = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new ErroResponse.CampoInvalido(f.getField(), f.getDefaultMessage()))
                .toList();
        return resposta(HttpStatus.BAD_REQUEST, "Dados inválidos", req, campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> jsonInvalido(HttpMessageNotReadableException e, HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST, "JSON malformado ou com tipo de dado inválido", req, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> parametroInvalido(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST, "Parâmetro '" + e.getName() + "' com valor inválido", req, null);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ErroResponse> ordenacaoInvalida(PropertyReferenceException e, HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST, "Campo de ordenação inválido: " + e.getPropertyName(), req, null);
    }

    /** Perfil sem permissão (@PreAuthorize) -> 403. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponse> semPermissao(AccessDeniedException e, HttpServletRequest req) {
        return resposta(HttpStatus.FORBIDDEN, "Seu perfil não tem permissão para esta operação", req, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroResponse> rotaInexistente(NoResourceFoundException e, HttpServletRequest req) {
        return resposta(HttpStatus.NOT_FOUND, "Rota " + req.getMethod() + " " + req.getRequestURI() + " não existe", req, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponse> metodo(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return resposta(HttpStatus.METHOD_NOT_ALLOWED, "Método " + e.getMethod() + " não suportado nesta rota", req, null);
    }

    /** Restrições do PostgreSQL (UNIQUE, FK, CHECK) traduzidas para HTTP. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> integridade(DataIntegrityViolationException e, HttpServletRequest req) {
        String sqlState = null;
        String detalhe = "";
        Throwable causa = e;
        while (causa != null) {
            if (causa instanceof SQLException sql) { // erro original do PostgreSQL (SQLSTATE)
                sqlState = sql.getSQLState();
                detalhe = String.valueOf(sql.getMessage());
                break;
            }
            causa = causa.getCause();
        }
        if ("23505".equals(sqlState)) {
            return resposta(HttpStatus.CONFLICT, "Registro duplicado: já existe um registro com estes dados", req, null);
        }
        if ("23503".equals(sqlState) && detalhe.contains("still referenced")) {
            return resposta(HttpStatus.CONFLICT, "Não é possível excluir: existem registros vinculados a este item", req, null);
        }
        if ("23503".equals(sqlState)) {
            return resposta(HttpStatus.BAD_REQUEST, "Referência inexistente: verifique os IDs informados", req, null);
        }
        return resposta(HttpStatus.BAD_REQUEST, "Valor fora das regras permitidas pelo banco", req, null);
    }

    /** Qualquer outro erro: 500 sem expor detalhes internos. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> inesperado(Exception e, HttpServletRequest req) {
        log.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno inesperado. Tente novamente mais tarde.", req, null);
    }

    public static ErroResponse corpo(HttpStatus status, String mensagem, String caminho, List<ErroResponse.CampoInvalido> detalhes) {
        return new ErroResponse(status.value(), status.getReasonPhrase(), mensagem, caminho, Instant.now(), detalhes);
    }

    private ResponseEntity<ErroResponse> resposta(HttpStatus status, String mensagem, HttpServletRequest req,
                                                  List<ErroResponse.CampoInvalido> detalhes) {
        String caminho = req.getRequestURI() + (req.getQueryString() != null ? "?" + req.getQueryString() : "");
        return ResponseEntity.status(status).body(corpo(status, mensagem, caminho, detalhes));
    }
}
