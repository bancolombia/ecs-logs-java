package co.com.bancolombia.ecs.infra.logger;

import co.com.bancolombia.ecs.domain.service.ClassTimerLoggerPort;
import co.com.bancolombia.ecs.infra.EcsReactiveLogger;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.extern.log4j.Log4j2;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Implementación reactiva del logger con timer no bloqueante.
 * Utiliza Project Reactor para manejar el delay sin bloquear threads.
 */
@Log4j2
public class ReactiveClassTimerLogger implements ClassTimerLoggerPort {

    private final String serviceName;
    private final Duration timeout;
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private volatile Disposable timerSubscription;

    public ReactiveClassTimerLogger(String serviceName, Duration timeout) {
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
    public synchronized void start() {
        // Si ya hay una suscripción activa, no iniciar otra
        if (timerSubscription != null && !timerSubscription.isDisposed()) {
            log.warn("Timer ya está activo para el servicio: " + serviceName);
            return;
        }

        // Limpiar la lista de clases antes de comenzar
        classNames.clear();

        timerSubscription = Mono.delay(timeout)
            .subscribeOn(Schedulers.boundedElastic())
            .flatMap(ignore -> logEcsOnTimeout())
            .onErrorResume(error -> {
                log.error("Error en el timer del clasificador de clases: " + serviceName, error);
                return Mono.empty();
            })
            .subscribe();

        log.debug("Timer iniciado para el servicio: " + serviceName + " con timeout: " + timeout);
    }

    @Override
    public void addClassName(String className) {
        if (className != null && !className.isBlank()) {
            classNames.add(className.trim());
            log.trace("Clase agregada al timer: " + className + " en servicio: " + serviceName);
        }
    }

    @Override
    public synchronized void cancel() {
        if (timerSubscription != null && !timerSubscription.isDisposed()) {
            timerSubscription.dispose();
            log.debug("Timer cancelado para el servicio: " + serviceName);
        }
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

    /**
     * Construye y registra el log ECS cuando el timer expira.
     *
     * @return Mono que completa después de registrar el log
     */
    private Mono<Void> logEcsOnTimeout() {
        String additionalDetails = String.join(" -> ", classNames);

        if (additionalDetails.isBlank()) {
            log.warn("No hay clases registradas al vencer el timeout para: " + serviceName);
            return Mono.empty();
        }

        LogRequest request = new LogRequest();
        request.setConsumer("ClassTimerLogger");
        request.setMethod("TIMER");
        request.setUrl("internal://timer/class-accumulator");
        request.setResponseResult("TIMEOUT");
        request.setResponseCode("200");
        request.setRequestBody(java.util.Map.of("classes", additionalDetails));

        log.info("Registrando log ECS de timeout para servicio: " + serviceName + " con clases: " + additionalDetails);

        return EcsReactiveLogger.build(request, serviceName);
    }
}

