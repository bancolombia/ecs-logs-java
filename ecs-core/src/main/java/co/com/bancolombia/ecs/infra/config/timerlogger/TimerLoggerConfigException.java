package co.com.bancolombia.ecs.infra.config.timerlogger;

import lombok.Getter;

/**
 * Excepción lanzada cuando un parámetro del TimerLogger tiene un valor fuera de su dominio.
 * Detiene el arranque (fail-fast) y el build cuando se valida en pruebas.
 */
@Getter
public class TimerLoggerConfigException extends IllegalStateException {

    //TODO cambiar el extends a la clase que armamos y para que en el constructor se pueda pasar los levels de locs codigos de error
    private final transient ConstantTimerLoggerException constant;

    public TimerLoggerConfigException(ConstantTimerLoggerException constant, Object... args) {
        super(constant.format(args));
        this.constant = constant;
    }

    public String getCode() {
        return constant.getCode();
    }
}

