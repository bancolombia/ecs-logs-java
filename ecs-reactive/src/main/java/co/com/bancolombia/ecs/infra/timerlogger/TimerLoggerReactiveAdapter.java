package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsReactiveLogger;
import co.com.bancolombia.ecs.infra.shared.exceptions.ConstantLibraryException;
import co.com.bancolombia.ecs.infra.shared.exceptions.FeatureException;
import co.com.bancolombia.ecs.infra.shared.printlogs.PrintLog;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerRequestData;
import co.com.bancolombia.ecs.model.request.LogRequest;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador reactivo del dominio TimerLogger (Mono.delay).
 * <p>Uso interno: solo lo crea {@code ReactiveTimerLoggerConfiguration} con valores ya validados
 * por {@code TimerLoggerProperties}; el requestId lo genera siempre el WebFilter.</p>
 */
public class TimerLoggerReactiveAdapter implements TimerLoggerGateway {

    private final String serviceName;
    private final Duration timeout;
    private final int depth;
    private final Map<String, TimerLoggerRequestData> dataByRequest = new ConcurrentHashMap<>();
    private final Map<String, Disposable> timerSubscriptions = new ConcurrentHashMap<>();

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout, int depth) {
        this.serviceName = serviceName;
        this.timeout = timeout;
        this.depth = depth;
    }

    /** requestId ya validado por el dominio (TimerLoggerRequestId) en el caso de uso. */
    @Override
    public void start(String requestId) {
        if (dataByRequest.putIfAbsent(requestId, new TimerLoggerRequestData(requestId, depth)) != null) {
            return;
        }
        Disposable subscription = Mono.delay(timeout, Schedulers.boundedElastic())
                .flatMap(ignore -> logEcsOnTimeout(requestId))
                .onErrorResume(error -> {
                    PrintLog.printException(new FeatureException(
                            ConstantLibraryException.TIMER_EXECUTION_ERROR, error, requestId));
                    return Mono.empty();
                })
                .doFinally(signalType -> release(requestId))
                .subscribe();
        timerSubscriptions.put(requestId, subscription);
    }

    @Override
    public void addMethod(String requestId, String className, String methodName) {
        TimerLoggerRequestData data = dataByRequest.get(requestId);
        if (data != null) {
            data.addRegister(className, methodName);
        }
    }

    @Override
    public void cancel(String requestId) {
        Disposable subscription = timerSubscriptions.get(requestId);
        if (subscription != null) {
            subscription.dispose();
        }
        release(requestId);
    }

    @Override
    public String getServiceName() {
        return serviceName;
    }

    @Override
    public void setRequestInfo(LogRequest logRequest, String requestId) {
        TimerLoggerRequestData data = dataByRequest.get(requestId);
        if (data != null) {
            data.setRequestInfo(logRequest);
        }
    }

    private void release(String requestId) {
        timerSubscriptions.remove(requestId);
        dataByRequest.remove(requestId);
    }

    private Mono<Void> logEcsOnTimeout(String requestId) {
        TimerLoggerRequestData data = dataByRequest.get(requestId);
        if (data == null || data.isEmpty()) {
            PrintLog.print(ConstantLibraryException.NO_CLASSES_REGISTERED, requestId);
            return Mono.empty();
        }
        LogRequest request = data.getRequestInfo() != null ? data.getRequestInfo() : new LogRequest();
        request.setResponseResult("TIMEOUT");
        request.setResponseCode("500");
        request.setRequestBody(Map.of("classes", data.toTrace()));
        return EcsReactiveLogger.build(request, serviceName);
    }
}

