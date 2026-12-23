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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador reactivo del dominio TimerLogger (timer no bloqueante con Reactor).
 * Los datos de cada petición se aíslan en un {@link TimerLoggerRequestData} acotado por la profundidad.
 */
public class TimerLoggerReactiveAdapter implements TimerLoggerGateway {

    public static final int DEFAULT_DEPTH = 4;

    private final String serviceName;
    private final Duration timeout;
    private final int depth;
    /** Registro global (fallback cuando no hay requestId en el contexto). */
    private final TimerLoggerRequestData globalData;
    private final Map<String, TimerLoggerRequestData> dataByRequest = new ConcurrentHashMap<>();
    private final Map<String, Disposable> timerSubscriptions = new ConcurrentHashMap<>();

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout) {
        this(serviceName, timeout, DEFAULT_DEPTH);
    }

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout, int depth) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede ser nulo o vacío");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("El timeout debe ser una duración positiva");
        }
        this.serviceName = serviceName;
        this.timeout = timeout;
        this.depth = depth;
        this.globalData = new TimerLoggerRequestData(null, depth);
    }

    @Override
    public void start(String requestId) {
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        if (dataByRequest.putIfAbsent(timerRequestId, new TimerLoggerRequestData(timerRequestId, depth)) != null) {
            return;
        }
        globalData.clear();
        Disposable subscription = Mono.delay(timeout, Schedulers.boundedElastic())
                .flatMap(ignore -> logEcsOnTimeout(timerRequestId))
                .onErrorResume(error -> {
                    PrintLog.printException(new FeatureException(
                            ConstantTimerLoggerException.TIMER_EXECUTION_ERROR, error, timerRequestId));
                    return Mono.empty();
                })
                .doFinally(signalType -> release(timerRequestId))
                .subscribe();
        timerSubscriptions.put(timerRequestId, subscription);
    }

    @Override
    public void addClassName(String className) {
        globalData.addRegister(className);
    }

    @Override
    public void addClassName(String requestId, String className) {
        TimerLoggerRequestData data = requestId == null ? null : dataByRequest.get(requestId);
        (data != null ? data : globalData).addRegister(className);
    }

    @Override
    public void cancel(String requestId) {
        if (requestId == null) {
            return;
        }
        Disposable subscription = timerSubscriptions.get(requestId);
        if (subscription != null && !subscription.isDisposed()) {
            subscription.dispose();
        }
        release(requestId);
    }

    @Override
    public String getServiceName() {
        return serviceName;
    }

    @Override
    public Duration getTimeout() {
        return timeout;
    }

    public int getDepth() {
        return depth;
    }

    @Override
    public void setRequestInfo(LogRequest logRequest, String requestId) {
        globalData.setRequestInfo(logRequest);
        TimerLoggerRequestData data = requestId == null ? null : dataByRequest.get(requestId);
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
        request.setResponseCode("500");
        request.setRequestBody(Map.of("classes", source.toTrace()));
        return EcsReactiveLogger.build(request, serviceName);
    }
}

