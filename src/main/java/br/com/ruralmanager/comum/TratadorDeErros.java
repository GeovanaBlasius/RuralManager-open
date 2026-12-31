package br.com.ruralmanager.comum;

import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Converte excecoes em respostas padronizadas (RFC 7807). Erros inesperados
 * viram uma mensagem generica: o detalhe vai para o log, nunca para o cliente.
 */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage());
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    ProblemDetail regra(RegraDeNegocioException e) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio", e.getMessage());
    }

    @ExceptionHandler(AcessoProibidoException.class)
    ProblemDetail proibido(AcessoProibidoException e) {
        return problema(HttpStatus.FORBIDDEN, "Acesso negado", e.getMessage());
    }

    @ExceptionHandler(ServicoIndisponivelException.class)
    ProblemDetail indisponivel(ServicoIndisponivelException e) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Serviço indisponível", e.getMessage());
    }

    @ExceptionHandler(PropriedadeSemAcessoException.class)
    ProblemDetail propriedadeSemAcesso(PropriedadeSemAcessoException e) {
        ProblemDetail p = problema(HttpStatus.NOT_FOUND, "Propriedade não encontrada", e.getMessage());
        p.setProperty("codigo", "PROPRIEDADE_SEM_ACESSO");
        return p;
    }

    @ExceptionHandler(EmailNaoVerificadoException.class)
    ProblemDetail emailNaoVerificado(EmailNaoVerificadoException e) {
        ProblemDetail p = problema(HttpStatus.FORBIDDEN, "E-mail não confirmado", e.getMessage());
        p.setProperty("codigo", "EMAIL_NAO_VERIFICADO");
        return p;
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credenciais(BadCredentialsException e) {
        return problema(HttpStatus.UNAUTHORIZED, "Não autorizado", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Corrija os campos indicados.");
        p.setProperty("campos", campos);
        return p;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail restricao(ConstraintViolationException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Parâmetros inválidos.");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail corpoIlegivel(Exception e) {
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida", "Não foi possível interpretar a requisição.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integridade(DataIntegrityViolationException e) {
        // So o nome da constraint vai para o log: a mensagem do banco repete os valores (ex.: o CPF duplicado).
        log.warn("Violacao de integridade: {}", nomeDaConstraint(e));
        return problema(HttpStatus.CONFLICT, "Conflito",
                "A operação conflita com dados existentes (registro duplicado ou ainda em uso).");
    }

    /** Endereco que nao existe: 404 curto, sem pilha no log (antes caia no 500 abaixo). */
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ProblemDetail naoExiste(Exception e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", "Esse endereço não existe.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        log.error("Erro inesperado", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Ocorreu um erro inesperado. Tente novamente em instantes.");
    }

    static String nomeDaConstraint(DataIntegrityViolationException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof org.hibernate.exception.ConstraintViolationException c && c.getConstraintName() != null) {
                return c.getConstraintName();
            }
        }
        return "(sem nome)";
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detalhe);
        p.setTitle(titulo);
        p.setType(URI.create("about:blank"));
        return p;
    }
}
