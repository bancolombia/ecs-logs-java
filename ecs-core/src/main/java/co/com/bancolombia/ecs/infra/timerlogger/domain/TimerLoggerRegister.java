package co.com.bancolombia.ecs.infra.timerlogger.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Registro inmutable de una clase invocada durante una petición.
 */
@Getter
@ToString
@RequiredArgsConstructor
public class TimerLoggerRegister {
    private final String requestId;
    private final String className;
    private final String methodName;
    private final LocalDateTime executionWhen;

    public static TimerLoggerRegister of(String requestId, String className) {
        return new TimerLoggerRegister(requestId, className, null, LocalDateTime.now());
    }
}

