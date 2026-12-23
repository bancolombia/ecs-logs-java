package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;

/**
 * Error de validación del dominio de valores de un parámetro del TimerLogger.
 * Detiene el arranque (fail-fast) y el build cuando se valida en pruebas.
 */
public class TimerLoggerConfigException extends ValidationException {

    public TimerLoggerConfigException(ConstantTimerLoggerException constant, Object... args) {
        super(constant, args);
    }

    public ConstantTimerLoggerException getConstant() {
        return (ConstantTimerLoggerException) getExceptionCode();
    }
}

