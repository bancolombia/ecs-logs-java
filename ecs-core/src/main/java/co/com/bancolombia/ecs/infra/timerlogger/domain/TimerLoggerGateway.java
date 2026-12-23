package co.com.bancolombia.ecs.infra.timerlogger.domain;

import co.com.bancolombia.ecs.model.request.LogRequest;

import java.time.Duration;

public interface TimerLoggerGateway {

    void setRequestInfo(LogRequest logRequest, String requestId);

    Duration getTimeout();

    String getServiceName();

    void cancel(String requestId);

    void addClassName(String className);

    /** Registra la clase asociada a una petición concreta. Por defecto delega en el registro global. */
    default void addClassName(String requestId, String className) {
        addClassName(className);
    }

    void start(String requestId);
}
