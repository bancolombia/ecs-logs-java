package co.com.bancolombia.ecs.infra.logger;

import co.com.bancolombia.ecs.infra.config.timerlogger.infra.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.EcsImperativeLogger;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.extern.log4j.Log4j2;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Implementación imperativa del logger con timer no bloqueante.
 * Utiliza ScheduledExecutorService para manejar el delay sin bloquear el thread actual.
 * Soporta múltiples timers concurrentes con identificación por requestId.
 */
@Log4j2
public class ImperativeTimerLogger implements TimerLoggerGateway {

    private final String serviceName;
    private final Duration timeout;
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService executorService;
    private final Map<String, ScheduledFuture<?>> timerTasks = new ConcurrentHashMap<>();      // ← Map por requestId
    private final Map<String, LogRequest> requestInfoMap = new ConcurrentHashMap<>();          // ← Map por requestId
    private volatile String currentRequestId;                                                   // ← Track actual
    private volatile LogRequest requestInfo;                                                    // ← Para backward compatibility

    public ImperativeTimerLogger(String serviceName, Duration timeout) {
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
    public synchronized void start(String requestId) {
        // Usar el requestId proporcionado o generar uno nuevo
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        this.currentRequestId = timerRequestId;

        // Si ya hay una tarea programada para este requestId, no programar otra
        if (timerTasks.containsKey(timerRequestId)) {
            log.warn("Timer ya está activo para requestId: " + timerRequestId + " en servicio: " + serviceName);
            return;
        }

        // Limpiar la lista de clases antes de comenzar
        classNames.clear();

        // Programar la tarea para este requestId específico
        ScheduledFuture<?> future = executorService.schedule(
            () -> logEcsOnTimeout(timerRequestId),
            timeout.toMillis(),
            TimeUnit.MILLISECONDS
        );

        timerTasks.put(timerRequestId, future);

        log.debug("Timer iniciado para requestId: " + timerRequestId + " en servicio: " + serviceName + " con timeout: " + timeout);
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
            ScheduledFuture<?> future = timerTasks.get(requestId);

            if (future != null && !future.isCancelled() && !future.isDone()) {
                future.cancel(false);
                log.debug("Timer cancelado para requestId: " + requestId + " en servicio: " + serviceName);
            }

            // Limpiar tareas y datos de esta petición
            timerTasks.remove(requestId);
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

//    @Override
//    public void setRequestInfo(LogRequest logRequest) {
//        this.requestInfo = logRequest;
//        if (currentRequestId != null) {
//            requestInfoMap.put(currentRequestId, logRequest);
//        }
//    }

    /**
     * Construye y registra el log ECS cuando el timer expira.
     * Este método es ejecutado por el ScheduledExecutorService.
     *
     * @param requestId identificador único de la petición
     */
    private void logEcsOnTimeout(String requestId) {
        try {
            String additionalDetails = String.join(" -> ", classNames);

            if (additionalDetails.isBlank()) {
                log.warn("No hay clases registradas al vencer el timeout para requestId: " + requestId + " en servicio: " + serviceName);
                return;
            }

            // Usar la información del request capturada para este requestId, o crear una nueva
            LogRequest request = requestInfoMap.getOrDefault(requestId, this.requestInfo);
            if (request == null) {
                request = new LogRequest();
            }

            // Loguear información del request capturado
            log.debug("RequestInfo capturado - RequestId: " + requestId);
            log.debug("RequestInfo capturado - MessageId: " + (request.getMessageId() != null ? request.getMessageId() : "NULL"));
            log.debug("RequestInfo capturado - URL: " + (request.getUrl() != null ? request.getUrl() : "NULL"));
            log.debug("RequestInfo capturado - Método: " + (request.getMethod() != null ? request.getMethod() : "NULL"));

            // Actualizar con información específica del timer
            request.setConsumer("ClassTimerLogger");
            request.setMethod("TIMER");
            request.setUrl("internal://timer/class-accumulator");
            request.setResponseResult("TIMEOUT");
            request.setResponseCode("500");
            request.setRequestBody(java.util.Map.of("classes", additionalDetails));

            log.info("========== TIMER LOG (RequestId: " + requestId + ") ==========");
            log.info("Servicio: " + serviceName);
            log.info("MessageId: " + request.getMessageId());
            log.info("URL: " + request.getUrl());
            log.info("Método: " + request.getMethod());
            log.info("Clases: " + additionalDetails);
            log.info("==============================");

            EcsImperativeLogger.build(request, serviceName);
        } catch (Exception e) {
            log.error("Error al registrar log ECS de timeout para requestId: " + requestId + " en servicio: " + serviceName, e);
        } finally {
            // Limpiar recursos cuando el timer finaliza
            timerTasks.remove(requestId);
            requestInfoMap.remove(requestId);
        }
    }

    /**
     * Detiene el executor service de forma ordenada.
     * Debe ser llamado cuando se libera el recurso.
     */
    public void shutdown() {
        // Cancelar todos los timers activos
        timerTasks.forEach((requestId, future) -> {
            if (future != null && !future.isCancelled() && !future.isDone()) {
                future.cancel(false);
                log.debug("Timer cancelado para requestId: " + requestId + " durante shutdown");
            }
        });
        timerTasks.clear();
        requestInfoMap.clear();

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

