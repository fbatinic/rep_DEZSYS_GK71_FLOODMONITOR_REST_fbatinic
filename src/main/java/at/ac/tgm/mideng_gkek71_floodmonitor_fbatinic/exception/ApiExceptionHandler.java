package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.exception;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleStatus(
            ResponseStatusException ex,
            HttpServletRequest request) {

        String message = ex.getReason() == null
                ? "Die Anfrage konnte nicht verarbeitet werden."
                : ex.getReason();

        return createError(ex.getStatusCode(), message, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleInvalidParameter(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        return createError(
                HttpStatus.BAD_REQUEST,
                "Ungültiger Wert für Parameter '" + ex.getName() + "'.",
                request
        );
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentNotValidException.class
    })
    public ResponseEntity<ApiError> handleInvalidBody(
            Exception ex,
            HttpServletRequest request) {

        return createError(
                HttpStatus.BAD_REQUEST,
                "Die Eingabedaten sind ungültig.",
                request
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {

        return createError(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Der angeforderte Medientyp wird nicht unterstützt.",
                request
        );
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiError> handleNotAcceptable(
            HttpMediaTypeNotAcceptableException ex,
            HttpServletRequest request) {

        return createError(
                HttpStatus.NOT_ACCEPTABLE,
                "Das angeforderte Antwortformat wird nicht unterstützt.",
                request
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleUnknownPath(
            NoResourceFoundException ex,
            HttpServletRequest request) {

        return createError(
                HttpStatus.NOT_FOUND,
                "Der angeforderte Pfad wurde nicht gefunden.",
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpectedError(
            Exception ex,
            HttpServletRequest request) {

        return createError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Interner Serverfehler.",
                request
        );
    }

    private ResponseEntity<ApiError> createError(
            HttpStatusCode status,
            String message,
            HttpServletRequest request) {

        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        String errorName = knownStatus == null
                ? "Error"
                : knownStatus.getReasonPhrase();

        ApiError body = new ApiError(
                Instant.now(),
                status.value(),
                errorName,
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(body);
    }
}