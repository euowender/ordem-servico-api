package br.com.euowender.ordemservico.excecao;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduz exceções para ProblemDetail (RFC 7807), sempre em application/problem+json.
 * Nunca expõe stack trace nem mensagens internas de infraestrutura.
 */
@RestControllerAdvice
public class TratadorGlobalErros {

    private static final URI TIPO_BASE = URI.create("https://ordem-servico-api/problemas/");

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ProblemDetail> naoEncontrado(RecursoNaoEncontradoException ex, HttpServletRequest req) {
        return problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage(), "nao-encontrado", req);
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ProblemDetail> requisicaoInvalida(RequisicaoInvalidaException ex, HttpServletRequest req) {
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida", ex.getMessage(), "requisicao-invalida", req);
    }

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ProblemDetail> conflito(ConflitoException ex, HttpServletRequest req) {
        return problema(HttpStatus.CONFLICT, "Conflito de regra de negócio", ex.getMessage(), "conflito", req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validacao(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Um ou mais campos estão inválidos; corrija e tente novamente.");
        problema.setTitle("Erro de validação");
        problema.setType(TIPO_BASE.resolve("validacao"));
        problema.setInstance(URI.create(req.getRequestURI()));
        problema.setProperty("campos", campos);
        return ResponseEntity.badRequest()
                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> parametroInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return problema(HttpStatus.BAD_REQUEST, "Parâmetro inválido",
                "O parâmetro '%s' recebeu um valor incompatível: %s".formatted(ex.getName(), ex.getValue()),
                "parametro-invalido", req);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> concorrencia(ObjectOptimisticLockingFailureException ex, HttpServletRequest req) {
        return problema(HttpStatus.CONFLICT, "Conflito de concorrência",
                "O registro foi alterado por outra operação ao mesmo tempo; recarregue e tente novamente.",
                "concorrencia", req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> integridade(DataIntegrityViolationException ex, HttpServletRequest req) {
        return problema(HttpStatus.CONFLICT, "Conflito de integridade",
                "A operação viola uma regra de unicidade ou referência dos dados.", "integridade", req);
    }

    @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
    public ResponseEntity<ProblemDetail> credenciaisInvalidas(
            org.springframework.security.authentication.BadCredentialsException ex, HttpServletRequest req) {
        return problema(HttpStatus.UNAUTHORIZED, "Não autenticado",
                "E-mail ou senha inválidos.", "nao-autenticado", req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> acessoNegado(AccessDeniedException ex, HttpServletRequest req) {
        return problema(HttpStatus.FORBIDDEN, "Acesso negado",
                "Seu papel de acesso não permite esta operação.", "acesso-negado", req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> inesperado(Exception ex, HttpServletRequest req) {
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Ocorreu um erro inesperado; tente novamente em instantes.", "erro-interno", req);
    }

    private ResponseEntity<ProblemDetail> problema(HttpStatus status, String titulo, String detalhe,
                                                   String tipo, HttpServletRequest req) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        problema.setType(TIPO_BASE.resolve(tipo));
        problema.setInstance(URI.create(req.getRequestURI()));
        return ResponseEntity.status(status)
                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }
}
