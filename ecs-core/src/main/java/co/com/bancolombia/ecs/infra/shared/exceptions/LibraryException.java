package co.com.bancolombia.ecs.infra.shared.exceptions;

import co.com.bancolombia.ecs.infra.shared.printlogs.LogLevelError;
import lombok.Getter;

/**
 * Raíz de las excepciones de la librería ECS. Toda excepción lleva un código conocido.
 */
@Getter
public abstract class LibraryException extends RuntimeException {

    private final transient ExceptionCode exceptionCode;

    protected LibraryException(ExceptionCode exceptionCode, Throwable cause, Object... args) {
        super(exceptionCode.format(args), cause);
        this.exceptionCode = exceptionCode;
    }

    public String getCode() {
        return exceptionCode.getCode();
    }

    public String getFeature() {
        return exceptionCode.getFeature();
    }

    public LogLevelError getLevel() {
        return exceptionCode.getLevel();
    }
}

