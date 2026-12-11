package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsReactiveLogger;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.extern.log4j.Log4j2;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Adaptador reactivo del dominio TimerLogger (timer no bloqueante con Reactor).
 */
@Log4j2
public class TimerLoggerReactiveAdapter implements TimerLoggerGateway {

    private final String serviceName;
    private final Duration timeout;
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private final Map<String, Disposable> timerSubscriptions = new ConcurrentHashMap<>();
    private final Map<String, LogRequest> requestInfoMap = new ConcurrentHashMap<>();
    private volatile LogRequest requestInfo;

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede ser nulo o vacío");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("El timeout debe ser una duración positiva");
        }
        //TODO quitar validaciones que ya estan en el core
        this.serviceName = serviceName;
        this.timeout = timeout;
    }

    @Override
    public synchronized void start(String requestId) {
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        classNames.clear();
        Disposable subscription = Mono.delay(timeout)
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(ignore -> logEcsOnTimeout(timerRequestId))
                .doOnError(error -> log.error("Error en el timer para requestId: {}", timerRequestId, error))
                .onErrorResume(error -> Mono.empty())
                .doFinally(signalType -> {
                    timerSubscriptions.remove(timerRequestId);
                    requestInfoMap.remove(timerRequestId);
                })
                .subscribe();
        timerSubscriptions.put(timerRequestId, subscription);
        log.debug("Timer iniciado para requestId: {} en servicio: {}", timerRequestId, serviceName);
    }

    @Override
    public synchronized void addClassName(String className) {
        if (className != null && !className.isBlank()) {
            String value = className.trim();
            if (classNames.isEmpty() || !classNames.get(classNames.size() - 1).equals(value)) {
                classNames.add(value);
            }
        }
    }

    @Override
    public synchronized void cancel(String requestId) {
        if (requestId == null) {
            return;
        }
        Disposable subscription = timerSubscriptions.remove(requestId);
        if (subscription != null && !subscription.isDisposed()) {
            subscription.dispose();
            log.debug("Timer cancelado para requestId: {}", requestId);
        }
        requestInfoMap.remove(requestId);
        classNames.clear();
    }

    @Override
    public String getServiceName() {
        return serviceName;
    }

    @Override
    public Duration getTimeout() {
        return timeout;
    }

    @Override
    public void setRequestInfo(LogRequest logRequest, String requestId) {
        this.requestInfo = logRequest;
        if (requestId != null && logRequest != null) {
            requestInfoMap.put(requestId, logRequest);
        }
    }

    private Mono<Void> logEcsOnTimeout(String requestId) {
        String additionalDetails = String.join(" -> ", classNames);
        if (additionalDetails.isBlank()) {
            log.warn("No hay clases registradas al vencer el timeout para requestId: {}", requestId);
            return Mono.empty();
        }
        LogRequest request = requestInfoMap.getOrDefault(requestId, this.requestInfo);
        if (request == null) {
            request = new LogRequest();
        }
        request.setResponseCode("500");
        request.setRequestBody(Map.of("classes", additionalDetails));
        return EcsReactiveLogger.build(request, serviceName);
    }
}

