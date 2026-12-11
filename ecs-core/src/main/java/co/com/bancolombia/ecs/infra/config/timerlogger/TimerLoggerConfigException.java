package co.com.bancolombia.ecs.infra.config.timerlogger;

import lombok.Getter;

/**
 * Excepción lanzada cuando un parámetro del TimerLogger tiene un valor fuera de su dominio.
 * Detiene el arranque (fail-fast) y el build cuando se valida en pruebas.
 */
@Getter
public class TimerLoggerConfigException extends IllegalStateException {

    private final transient ConstantTimerLoggerException constant;

    public TimerLoggerConfigException(ConstantTimerLoggerException constant, Object... args) {
        super(constant.format(args));
        this.constant = constant;
    }

    public String getCode() {
        return constant.getCode();
    }
}

