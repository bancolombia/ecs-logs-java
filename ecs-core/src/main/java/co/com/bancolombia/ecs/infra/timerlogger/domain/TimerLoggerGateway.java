package co.com.bancolombia.ecs.infra.timerlogger.domain;

import co.com.bancolombia.ecs.model.request.LogRequest;

/**
 * Puerto del dominio TimerLogger. Implementado únicamente por los adaptadores internos
 * (reactivo e imperativo) que crea la autoconfiguración de la librería.
 */
public interface TimerLoggerGateway {

    void start(String requestId);

    void setRequestInfo(LogRequest logRequest, String requestId);

    /** Registra la ejecución Clase.metodo asociada a una petición (requestId null = registro global). */
    void addMethod(String requestId, String className, String methodName);

    void cancel(String requestId);

    String getServiceName();
}

