package co.com.bancolombia.ecs.infra.logger;

import co.com.bancolombia.ecs.domain.service.ClassTimerLoggerPort;
import co.com.bancolombia.ecs.infra.EcsImperativeLogger;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.extern.log4j.Log4j2;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Implementación imperativa del logger con timer no bloqueante.
 * Utiliza ScheduledExecutorService para manejar el delay sin bloquear el thread actual.
 */
@Log4j2
public class ImperativeClassTimerLogger implements ClassTimerLoggerPort {

    private final String serviceName;
    private final Duration timeout;
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService executorService;
    private volatile Object timerTask;

    public ImperativeClassTimerLogger(String serviceName, Duration timeout) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede ser nulo o vacío");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("El timeout debe ser una duración positiva");
        }
        this.serviceName = serviceName;
        this.timeout = timeout;
        // Pool de un solo thread para evitar múltiples timers concurrentes
        this.executorService = new ScheduledThreadPoolExecutor(1, r -> {
            Thread t = new Thread(r, "ClassTimerLogger-" + serviceName);
            t.setDaemon(true);
            return t;
        });
    }

    @Override
    public synchronized void start() {
        // Si ya hay una tarea programada, no programar otra
        if (timerTask != null) {
            log.warn("Timer ya está activo para el servicio: " + serviceName);
            return;
        }

        // Limpiar la lista de clases antes de comenzar
        classNames.clear();

        timerTask = executorService.schedule(
            this::logEcsOnTimeout,
            timeout.toMillis(),
            TimeUnit.MILLISECONDS
        );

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
        if (timerTask != null) {
            if (timerTask instanceof java.util.concurrent.Future<?> future) {
                future.cancel(false);
            }
            timerTask = null;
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
     * Este método es ejecutado por el ScheduledExecutorService.
     */
    private void logEcsOnTimeout() {
        try {
            String additionalDetails = String.join(" -> ", classNames);

            if (additionalDetails.isBlank()) {
                log.warn("No hay clases registradas al vencer el timeout para: " + serviceName);
                return;
            }

            LogRequest request = new LogRequest();
            request.setConsumer("ClassTimerLogger");
            request.setMethod("TIMER");
            request.setUrl("internal://timer/class-accumulator");
            request.setResponseResult("TIMEOUT");
            request.setResponseCode("200");
            request.setRequestBody(java.util.Map.of("classes", additionalDetails));

            log.info("Registrando log ECS de timeout para servicio: " + serviceName + " con clases: " + additionalDetails);

            EcsImperativeLogger.build(request, serviceName);
        } catch (Exception e) {
            log.error("Error al registrar log ECS de timeout: " + serviceName, e);
        } finally {
            synchronized (this) {
                timerTask = null;
            }
        }
    }

    /**
     * Detiene el executor service de forma ordenada.
     * Debe ser llamado cuando se libera el recurso.
     */
    public void shutdown() {
        cancel();
        if (!executorService.isShutdown()) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}

