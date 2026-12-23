package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsReactiveLogger;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerRegister;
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
 * Las clases se acumulan por requestId para aislar peticiones concurrentes.
 */
@Log4j2
public class TimerLoggerReactiveAdapter implements TimerLoggerGateway {

    //TODO parametro de profundidad de 4 pod default y si se requiere hasta el final seria 000 es decir infinito
    private final String serviceName;
    private final Duration timeout;
    /** Registro global (fallback cuando no hay requestId en el contexto). */
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private final Map<String, List<TimerLoggerRegister>> classNamesByRequest = new ConcurrentHashMap<>();
    private final Map<String, Disposable> timerSubscriptions = new ConcurrentHashMap<>();
    private final Map<String, LogRequest> requestInfoMap = new ConcurrentHashMap<>();
    private volatile LogRequest requestInfo;

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout) {
        this.serviceName = serviceName;
        this.timeout = timeout;
    }

    @Override
    public synchronized void start(String requestId) {
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        classNames.clear();
        classNamesByRequest.put(timerRequestId, new CopyOnWriteArrayList<>());
        Disposable subscription = Mono.delay(timeout)
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(ignore -> logEcsOnTimeout(timerRequestId))
                .doOnError(error -> log.error("Error en el timer para requestId: {}", timerRequestId, error))
                .onErrorResume(error -> Mono.empty())
                .doFinally(signalType -> {
                    timerSubscriptions.remove(timerRequestId);
                    requestInfoMap.remove(timerRequestId);
                    classNamesByRequest.remove(timerRequestId);
                })
                .subscribe();
        timerSubscriptions.put(timerRequestId, subscription);
    }

    @Override
    public synchronized void addClassName(String className) {
        appendIfNotLast(classNames, className);
    }

    @Override
    public void addClassName(String requestId, String className) {
        List<String> names = requestId == null ? null : classNamesByRequest.get(requestId);
        if (names == null) {
            addClassName(className);
            return;
        }
        synchronized (names) {
            appendIfNotLast(names, className);
        }
    }

    private static void appendIfNotLast(List<String> names, String className) {
        if (className != null && !className.isBlank()) {
            String value = className.trim();
            if (names.isEmpty() || !names.get(names.size() - 1).equals(value)) {
                names.add(value);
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
        }
        requestInfoMap.remove(requestId);
        classNamesByRequest.remove(requestId);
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
        List<String> requestClasses = classNamesByRequest.get(requestId);
        List<String> source = requestClasses != null && !requestClasses.isEmpty() ? requestClasses : classNames;
        String additionalDetails = String.join(" -> ", source);
        if (additionalDetails.isBlank()) {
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

