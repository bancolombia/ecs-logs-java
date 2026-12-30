package co.com.bancolombia.ecs.infra.timerlogger.domain;

import co.com.bancolombia.ecs.model.request.LogRequest;


public interface TimerLoggerGateway {

    void start(String requestId);

    void setRequestInfo(LogRequest logRequest, String requestId);

    void addMethod(String requestId, String className, String methodName);

    void cancel(String requestId);

    String getServiceName();
}

