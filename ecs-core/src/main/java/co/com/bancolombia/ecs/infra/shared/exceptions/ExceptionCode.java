package co.com.bancolombia.ecs.infra.shared.exceptions;

import co.com.bancolombia.ecs.infra.shared.printlogs.LogLevelError;

/**
 * Contrato común de los catálogos de códigos de la librería ECS
 * ({@link ConstantLibraryException} y los catálogos por característica).
 */
public interface ExceptionCode {

    String getCode();

    /** Característica de la librería que origina el evento (ej: TimerLogger). */
    String getFeature();

    LogLevelError getLevel();

    String getMessageTemplate();

    /** Formato estándar: {@code [CODIGO] [CARACTERISTICA] mensaje}. */
    default String format(Object... args) {
        return "[" + getCode() + "] [" + getFeature() + "] " + String.format(getMessageTemplate(), args);
    }
}

