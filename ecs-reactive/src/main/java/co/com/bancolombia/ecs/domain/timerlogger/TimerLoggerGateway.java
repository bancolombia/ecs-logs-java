package co.com.bancolombia.ecs.domain.timerlogger;

import co.com.bancolombia.ecs.model.request.LogRequest;

import java.time.Duration;
import java.util.UUID;

public interface TimerLoggerGateway {

    public synchronized void start(String requestId) {}

    
    public void addClassName(String className) {
    }

    
    public synchronized void cancel(String requestId) {
       }

    
    public String getServiceName() {
    }

    
    public Duration getTimeout() {
    }

    
    public void setRequestInfo(LogRequest logRequest, String requestId) {
    }
}
