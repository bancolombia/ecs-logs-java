package co.com.bancolombia.ecs.infra.timerlogger.application;

import co.com.bancolombia.ecs.infra.config.timerlogger.ConstantTimerLoggerException;
import co.com.bancolombia.ecs.infra.shared.exceptions.FeatureException;
import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;
import co.com.bancolombia.ecs.infra.shared.printlogs.PrintLog;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.RequiredArgsConstructor;

/**
 * Caso de uso del dominio TimerLogger (infraestructura ECS-CORE).
 * <p>Solo lo instancia la autoconfiguración de la librería y lo consumen el WebFilter,
 * el interceptor AOP y {@code ReactiveTimerLoggerHandler} (alternativa manual a AOP).</p>
 * <p>Es la única frontera del feature: los errores en tiempo de ejecución <b>no detienen</b> la
 * aplicación ni el flujo de negocio; se imprimen con {@link PrintLog} y se descartan.
 * Los errores de configuración se validan antes, en {@code TimerLoggerProperties} (fail-fast).</p>
 */
@RequiredArgsConstructor
public class TimerLogger {

    /** Clave del Reactor Context donde viaja el requestId del timer. */
    public static final String CONTEXT_KEY_REQUEST_ID = "ecs-timer-logger-request-id";

    private final TimerLoggerGateway timerLoggerGateway;

    public void initializeTimer(String requestId) {
        safely(requestId, () -> timerLoggerGateway.start(requestId));
    }

    public void setRequestInfo(LogRequest logRequest, String requestId) {
        safely(requestId, () -> timerLoggerGateway.setRequestInfo(logRequest, requestId));
    }

    public void registerClassName(String requestId, String className) {
        registerMethod(requestId, className, null);
    }

    /** Registra la ejecución Clase.metodo; el timestamp se asigna en el dominio. */
    public void registerMethod(String requestId, String className, String methodName) {
        if (className == null || className.isBlank()) {
            PrintLog.printException(new ValidationException(ConstantTimerLoggerException.INVALID_CLASS_NAME, requestId));
            return;
        }
        String id = requestId == null || requestId.isBlank() ? null : requestId;
        safely(id, () -> timerLoggerGateway.addMethod(id, className, methodName));
    }

    public void cancelTimer(String requestId) {
        safely(requestId, () -> timerLoggerGateway.cancel(requestId));
    }

    public String getServiceName() {
        return timerLoggerGateway.getServiceName();
    }

    private static void safely(String requestId, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            PrintLog.printException(new FeatureException(
                    ConstantTimerLoggerException.TIMER_EXECUTION_ERROR, e, requestId));
        }
    }
}

