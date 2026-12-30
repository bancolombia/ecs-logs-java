package co.com.bancolombia.ecs.infra.timerlogger.application;

import co.com.bancolombia.ecs.infra.shared.exceptions.ConstantLibraryException;
import co.com.bancolombia.ecs.infra.shared.exceptions.FeatureException;
import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;
import co.com.bancolombia.ecs.infra.shared.printlogs.PrintLog;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.timerlogger.domain.value.TimerLoggerRequestId;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.RequiredArgsConstructor;

import java.util.function.Consumer;

@RequiredArgsConstructor
public class TimerLogger {

    public static final String CONTEXT_KEY_REQUEST_ID = "ecs-timer-logger-request-id";

    private final TimerLoggerGateway timerLoggerGateway;

    public void initializeTimer(String requestId) {
        execute(requestId, timerLoggerGateway::start);
    }

    public void setRequestInfo(LogRequest logRequest, String requestId) {
        execute(requestId, id -> timerLoggerGateway.setRequestInfo(logRequest, id));
    }

    public void registerClassName(String requestId, String className) {
        registerMethod(requestId, className, null);
    }

    public void registerMethod(String requestId, String className, String methodName) {
        if (className == null || className.isBlank()) {
            PrintLog.printException(new ValidationException(ConstantLibraryException.INVALID_CLASS_NAME, requestId));
            return;
        }
        execute(requestId, id -> timerLoggerGateway.addMethod(id, className, methodName));
    }

    public void cancelTimer(String requestId) {
        execute(requestId, timerLoggerGateway::cancel);
    }

    public String getServiceName() {
        return timerLoggerGateway.getServiceName();
    }

    private static void execute(String rawRequestId, Consumer<String> action) {
        String requestId;
        try {
            requestId = TimerLoggerRequestId.of(rawRequestId).value();
        } catch (ValidationException e) {
            PrintLog.printException(e);
            return;
        }
        try {
            action.accept(requestId);
        } catch (RuntimeException e) {
            PrintLog.printException(new FeatureException(
                    ConstantLibraryException.TIMER_EXECUTION_ERROR, e, requestId));
        }
    }
}

