package com.adoptar.shared.exception;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce las excepciones a respuestas HTTP con un formato único: ProblemDetail
 * (RFC 9457, antes RFC 7807). Así ningún controller tiene que armar errores a mano.
 * <p>
 * Extender {@link ResponseEntityExceptionHandler} hace que los errores propios de
 * Spring MVC (por ejemplo, un {@code @Valid} que falla) salgan con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ReglaDeNegocioException.class)
    ProblemDetail manejarReglaDeNegocio(ReglaDeNegocioException ex) {
        return problema(HttpStatus.CONFLICT, "Regla de negocio violada", ex.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ProblemDetail manejarNoEncontrado(RecursoNoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    ProblemDetail manejarAccesoDenegado(AccesoDenegadoException ex) {
        return problema(HttpStatus.FORBIDDEN, "Acceso denegado", ex.getMessage());
    }

    /**
     * Un {@code @Valid} que falla: además del 400, devuelve qué campo está mal y por qué, para que el
     * front lo muestre al lado de cada campo. Ejemplo: {@code "errores": [{"campo": "email", "mensaje": "..."}]}.
     * El mensaje sale en el idioma del navegador (encabezado Accept-Language).
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<Map<String, String>> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of(
                        "campo", error.getField(),
                        "mensaje", Objects.requireNonNullElse(error.getDefaultMessage(), "dato inválido")))
                .toList();
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Datos inválidos", "Hay datos para revisar");
        problema.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(problema);
    }

    private static ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
