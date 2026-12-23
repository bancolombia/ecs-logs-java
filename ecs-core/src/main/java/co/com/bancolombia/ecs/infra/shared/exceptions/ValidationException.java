package co.com.bancolombia.ecs.infra.shared.exceptions;

/**
 * Error de validación del dominio de valores (configuración). Se lanza en el arranque
 * (fail-fast) y detiene la aplicación / el build cuando se valida en pruebas.
 */
public class ValidationException extends LibraryException {

    public ValidationException(ExceptionCode exceptionCode, Object... args) {
        super(exceptionCode, null, args);
    }
}

