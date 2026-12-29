package co.com.bancolombia.ecs.infra.shared.exceptions;


public class FeatureException extends LibraryException {

    public FeatureException(ExceptionCode exceptionCode, Object... args) {
        super(exceptionCode, null, args);
    }

    public FeatureException(ExceptionCode exceptionCode, Throwable cause, Object... args) {
        super(exceptionCode, cause, args);
    }
}

