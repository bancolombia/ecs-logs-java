package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsReactiveLogger;
import co.com.bancolombia.ecs.infra.config.timerlogger.ConstantTimerLoggerException;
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
    private final TimerLoggerRequestData globalData;
    private final Map<String, TimerLoggerRequestData> dataByRequest = new ConcurrentHashMap<>();
    private final Map<String, Disposable> timerSubscriptions = new ConcurrentHashMap<>();

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout, int depth) {
        this.serviceName = serviceName;
        this.timeout = timeout;
        this.depth = depth;
        this.globalData = new TimerLoggerRequestData(null, depth);
    }

    @Override
    public void start(String requestId) {
        if (dataByRequest.putIfAbsent(requestId, new TimerLoggerRequestData(requestId, depth)) != null) {
            return;
        }
        globalData.clear();
        Disposable subscription = Mono.delay(timeout, Schedulers.boundedElastic())
                .flatMap(ignore -> logEcsOnTimeout(requestId))
                .onErrorResume(error -> {
                    // Se ejecuta fuera del flujo de la petición: se imprime y no se propaga
                    PrintLog.printException(new FeatureException(
                            ConstantTimerLoggerException.TIMER_EXECUTION_ERROR, error, requestId));
                    return Mono.empty();
                })
                .doFinally(signalType -> release(requestId))
                .subscribe();
        timerSubscriptions.put(requestId, subscription);
    }

    @Override
    public void addMethod(String requestId, String className, String methodName) {
        TimerLoggerRequestData data = requestId == null ? null : dataByRequest.get(requestId);
        (data != null ? data : globalData).addRegister(className, methodName);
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
        globalData.setRequestInfo(logRequest);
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
        TimerLoggerRequestData source = data != null && !data.isEmpty() ? data : globalData;
        if (source.isEmpty()) {
            PrintLog.print(ConstantTimerLoggerException.NO_CLASSES_REGISTERED, requestId);
            return Mono.empty();
        }
        LogRequest request = data != null && data.getRequestInfo() != null
                ? data.getRequestInfo() : globalData.getRequestInfo();
        if (request == null) {
            request = new LogRequest();
        }
        request.setResponseResult("TIMEOUT");
        request.setResponseCode("500");
        request.setRequestBody(Map.of("classes", source.toTrace()));
        return EcsReactiveLogger.build(request, serviceName);
    }
}

