package co.com.bancolombia.ecs.infra.timerlogger.application;

import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.RequiredArgsConstructor;

/**
 * Caso de uso del dominio TimerLogger (infraestructura ECS-CORE).
 * Orquesta inicio, acumulación de clases y cancelación del timer.
 */
@RequiredArgsConstructor
public class TimerLogger {

    private final TimerLoggerGateway timerLoggerGateway;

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
}

