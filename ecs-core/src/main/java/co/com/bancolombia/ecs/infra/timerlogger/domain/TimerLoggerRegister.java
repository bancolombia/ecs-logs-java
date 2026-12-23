package co.com.bancolombia.ecs.infra.timerlogger.domain;


import java.time.LocalDateTime;

public class TimerLoggerRegister {
    String requestId;
    String className;
    String methodName;
    LocalDateTime executionWhen;

    @Override
    public String toString() {
        return "TimerLoggerRegister{" +
                "requestId='" + requestId + '\'' +
                ", className='" + className + '\'' +
                ", methodName='" + methodName + '\'' +
                ", executionWhen=" + executionWhen +
                '}';
    }
}
