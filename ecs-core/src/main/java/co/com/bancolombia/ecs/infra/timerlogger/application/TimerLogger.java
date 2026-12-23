package co.com.bancolombia.ecs.infra.timerlogger.application;

import co.com.bancolombia.ecs.infra.config.timerlogger.ConstantTimerLoggerException;
import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.RequiredArgsConstructor;

/**
 * Caso de uso del dominio TimerLogger (infraestructura ECS-CORE).
 * Orquesta inicio, acumulación de clases y cancelación del timer.
 */
@RequiredArgsConstructor
public class TimerLogger {

    /** Clave del Reactor Context donde viaja el requestId del timer. */
    public static final String CONTEXT_KEY_REQUEST_ID = "ecs-timer-logger-request-id";

    private final TimerLoggerGateway timerLoggerGateway;

    public void registerClassName(String requestId, String className) {
        validateClassName(requestId, className);
        if (requestId == null || requestId.isBlank()) {
            timerLoggerGateway.addClassName(className);
        } else {
            timerLoggerGateway.addClassName(requestId, className);
        }
    }

    public void setRequestInfo(LogRequest logRequest, String requestId) {
        timerLoggerGateway.setRequestInfo(logRequest, requestId);
    }

    public void initializeTimer(String requestId) {
        timerLoggerGateway.start(requestId);
    }

    public void registerClassName(String className) {
        if (className == null || className.isBlank()) {
            throw new IllegalArgumentException("El nombre de la clase no puede ser nulo o vacío");
        }
        timerLoggerGateway.addClassName(className);
    }

    public void cancelTimer(String requestId) {
        timerLoggerGateway.cancel(requestId);
    }

    public String getServiceName() {
        return timerLoggerGateway.getServiceName();
    }

    private static void validateClassName(String requestId, String className) {
        if (className == null || className.isBlank()) {
            throw new ValidationException(ConstantTimerLoggerException.INVALID_CLASS_NAME, requestId);
        }
    }

}

