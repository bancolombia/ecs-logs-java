package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.config.timerlogger.infra.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.EcsReactiveLogger;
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
 * Implementación reactiva del logger con timer no bloqueante.
 * Utiliza Project Reactor para manejar el delay sin bloquear threads.
 * Soporta múltiples timers concurrentes con identificación por requestId.
 */
@Log4j2
public class TimerLoggerReactiveAdapter implements TimerLoggerGateway {

    private final String serviceName;
    private final Duration timeout;
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private final Map<String, Disposable> timerSubscriptions = new ConcurrentHashMap<>();
    private final Map<String, LogRequest> requestInfoMap = new ConcurrentHashMap<>();
    private volatile String currentRequestId;
    private volatile LogRequest requestInfo;

    public TimerLoggerReactiveAdapter(String serviceName, Duration timeout) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede ser nulo o vacío");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("El timeout debe ser una duración positiva");
        }
        this.serviceName = serviceName;
        this.timeout = timeout;
    }

    @Override
    public synchronized void start(String requestId) {
        // Usar el requestId proporcionado por el WebFilter
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        this.currentRequestId = timerRequestId;

        // Limpiar la lista de clases para esta petición
        classNames.clear();

        log.debug("Timer iniciando para requestId: " + timerRequestId + " en servicio: " + serviceName + " con timeout: " + timeout);

        // Crear subscription única para esta petición
        Disposable subscription = Mono.delay(timeout)
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(ignore -> logEcsOnTimeout(timerRequestId))
                .doOnSuccess(unused -> log.debug("Timer completado exitosamente para requestId: " + timerRequestId + " en servicio: " + serviceName))
                .doOnError(error -> log.error("Error en el timer para requestId: " + timerRequestId + " del clasificador de clases: " + serviceName, error))
                .onErrorResume(error -> Mono.empty())
                .doFinally(signalType -> {
                    // Limpiar recursos cuando el timer finaliza
                    timerSubscriptions.remove(timerRequestId);
                    requestInfoMap.remove(timerRequestId);
                })
                .subscribe();

        // Guardar subscription con su requestId
        timerSubscriptions.put(timerRequestId, subscription);

        log.debug("Timer iniciado para requestId: " + timerRequestId + " en servicio: " + serviceName);
    }

    @Override
    public void addClassName(String className) {
        if (className != null && !className.isBlank()) {
            classNames.add(className.trim());
            log.trace("Clase agregada al timer: " + className + " en servicio: " + serviceName);
        }
    }

    @Override
    public synchronized void cancel(String requestId) {
        if (requestId != null) {
            Disposable subscription = timerSubscriptions.get(requestId);

            if (subscription != null && !subscription.isDisposed()) {
                subscription.dispose();
                log.debug("Timer cancelado para requestId: " + requestId + " en servicio: " + serviceName);
            }

            // Limpiar subscripciones y datos de esta petición
            timerSubscriptions.remove(requestId);
            requestInfoMap.remove(requestId);
            classNames.clear();
        }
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
        this.requestInfo = logRequest;  // Para backward compatibility
        if (requestId != null) {
            // Guardar en el map asociado al requestId
            requestInfoMap.put(requestId, logRequest);
        }
    }

    /**
     * Construye y registra el log ECS cuando el timer expira.
     *
     * @param requestId Identificador único de la petición
     * @return Mono que completa después de registrar el log
     */
    private Mono<Void> logEcsOnTimeout(String requestId) {
        String additionalDetails = String.join(" -> ", classNames);

        if (additionalDetails.isBlank()) {
            log.warn("No hay clases registradas al vencer el timeout para requestId: " + requestId + " en servicio: " + serviceName);
            return Mono.empty();
        }

        LogRequest request = requestInfoMap.getOrDefault(requestId, this.requestInfo);
        if (request == null) {
            request = new LogRequest();
        }
        request.setResponseCode("500");
        request.setRequestBody(java.util.Map.of("classes", additionalDetails));

        return EcsReactiveLogger.build(request, serviceName)
                .doOnError(error -> log.error("Error al construir log ECS en timeout para requestId: " + requestId, error));
    }
}