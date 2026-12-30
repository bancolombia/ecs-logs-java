package co.com.bancolombia.ecs.infra.shared.exceptions;

public class ValidationException extends LibraryException {

    public ValidationException(ExceptionCode exceptionCode, Object... args) {
        super(exceptionCode, null, args);
    }

}

