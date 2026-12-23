package co.com.bancolombia.ecs.infra.shared.exceptions;

/**
 * Falla de una característica en tiempo de ejecución (ej: error del timer).
 * No debe detener la aplicación: se registra con {@code PrintLog.printException}.
 */
public class FeatureException extends LibraryException {

    public FeatureException(ExceptionCode exceptionCode, Object... args) {
        super(exceptionCode, null, args);
    }

    public FeatureException(ExceptionCode exceptionCode, Throwable cause, Object... args) {
        super(exceptionCode, cause, args);
    }
}

