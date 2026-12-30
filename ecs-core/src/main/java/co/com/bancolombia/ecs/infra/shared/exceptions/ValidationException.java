package co.com.bancolombia.ecs.infra.shared.exceptions;

public class ValidationException extends LibraryException {

    public ValidationException(ExceptionCode exceptionCode, Object... args) {
        super(exceptionCode, null, args);
    }

    public ValidationException(ExceptionCode exceptionCode, Throwable cause, Object... args) {
        super(exceptionCode, cause, args);
    }
}

