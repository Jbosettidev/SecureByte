package com.example.demo.exception;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tratamento global de exceções para toda a API: padroniza status HTTP, mensagem e caminho.
 * <p>
 * {@code @RestControllerAdvice} aplica estes handlers a controllers {@code @RestController}.
 * A ordem importa quando vários handlers poderiam casar; aqui tipos específicos vêm antes do
 * {@link Exception} genérico (500).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    /** Recurso não encontrado: resposta 404 com {@link ApiResponse}. */
    @ExceptionHandler({
            ResourceNotFoundException.class,
            EntityNotFoundException.class,
            NoSuchElementException.class
    })
    public ResponseEntity<ApiResponse> handleResourceNotFoundException(
            RuntimeException ex,
            HttpServletRequest request) {

        log.debug("Recurso não encontrado em {}", request.getRequestURI());

        ApiResponse response = new ApiResponse(
                HttpStatus.NOT_FOUND.value(),
                "Recurso não encontrado",
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    /**
     * Falha de validação Bean Validation ({@code @Valid}): 400 com lista de {@link ErrorDetail}
     * por campo.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> handleValidationExceptions(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        log.debug("Validação recusada em {}", request.getRequestURI());

        // Converte BindingResult em lista de campo + mensagem
        List<ErrorDetail> errors = ex.getBindingResult().getAllErrors().stream()
                .map(error -> {
                    String fieldName = (error instanceof FieldError) ? ((FieldError) error).getField() : error.getObjectName();
                    String errorMessage = error.getDefaultMessage();
                    return new ErrorDetail(fieldName, errorMessage);
                })
                .collect(Collectors.toList());

        ApiResponse response = new ApiResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Erro de validação nos campos enviados",
                request.getRequestURI(),
                errors
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /** JSON ilegível, parâmetro obrigatório ausente ou tipo de path incompatível: 400. */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiResponse> handleBadRequestExceptions(
            Exception ex,
            HttpServletRequest request) {

        log.debug("Requisição malformada em {}", request.getRequestURI());

        ApiResponse response = new ApiResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Requisição inválida ou malformada",
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /** Regra de negócio violada (e-mail repetido, senha errada...): 400 com a mensagem para a tela mostrar. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {

        ApiResponse response = new ApiResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /** Tentou mexer em dados de outro usuário: 403 (antes caía no handler genérico e virava 500). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request) {

        ApiResponse response = new ApiResponse(
                HttpStatus.FORBIDDEN.value(),
                "Acesso não autorizado",
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String mensagem = status.is4xxClientError() ? ex.getReason() : "Ocorreu um erro interno no servidor";
        ApiResponse response = new ApiResponse(status.value(), mensagem, request.getRequestURI());
        return ResponseEntity.status(status).body(response);
    }

    /** Upload maior que o limite do application.properties (foto de perfil): 413 com mensagem para a tela. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse> handleUploadGrande(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request) {
        ApiResponse response = new ApiResponse(
                HttpStatus.PAYLOAD_TOO_LARGE.value(),
                "A imagem deve ter no máximo 2 MB",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        ApiResponse response = new ApiResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Dados inválidos ou conflitantes",
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /** Qualquer outra exceção não tratada: 500 com mensagem genérica ao cliente. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        log.error("Erro interno em {} ({})", request.getRequestURI(), ex.getClass().getSimpleName());

        ApiResponse response = new ApiResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Ocorreu um erro interno no servidor. Por favor, tente novamente mais tarde.",
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
