package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsImperativeLogger;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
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
 * Adaptador imperativo del dominio TimerLogger (ScheduledExecutorService).
 */
@Log4j2
public class TimerLoggerImperativeAdapter implements TimerLoggerGateway {

    private final String serviceName;
    private final Duration timeout;
    private final List<String> classNames = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService executorService;
    private final Map<String, ScheduledFuture<?>> timerTasks = new ConcurrentHashMap<>();
    private final Map<String, LogRequest> requestInfoMap = new ConcurrentHashMap<>();
    private volatile LogRequest requestInfo;

    public TimerLoggerImperativeAdapter(String serviceName, Duration timeout) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede ser nulo o vacío");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("El timeout debe ser una duración positiva");
        }
        this.serviceName = serviceName;
        this.timeout = timeout;
        this.executorService = new ScheduledThreadPoolExecutor(1, r -> {
            Thread t = new Thread(r, "TimerLogger-" + serviceName);
            t.setDaemon(true);
            return t;
        });
    }

    @Override
    public synchronized void start(String requestId) {
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        if (timerTasks.containsKey(timerRequestId)) {
            return;
        }
        classNames.clear();
        timerTasks.put(timerRequestId, executorService.schedule(
                () -> logEcsOnTimeout(timerRequestId), timeout.toMillis(), TimeUnit.MILLISECONDS));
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
        ScheduledFuture<?> future = timerTasks.remove(requestId);
        if (future != null && !future.isDone()) {
            future.cancel(false);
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

    private void logEcsOnTimeout(String requestId) {
        try {
            String additionalDetails = String.join(" -> ", classNames);
            if (additionalDetails.isBlank()) {
                log.warn("No hay clases registradas al vencer el timeout para requestId: {}", requestId);
                return;
            }
            LogRequest request = requestInfoMap.getOrDefault(requestId, this.requestInfo);
            if (request == null) {
                request = new LogRequest();
            }
            request.setResponseResult("TIMEOUT");
            request.setResponseCode("500");
            request.setRequestBody(Map.of("classes", additionalDetails));
            EcsImperativeLogger.build(request, serviceName);
        } catch (Exception e) {
            log.error("Error al registrar log ECS de timeout para requestId: {}", requestId, e);
        } finally {
            timerTasks.remove(requestId);
            requestInfoMap.remove(requestId);
        }
    }

    public void shutdown() {
        timerTasks.values().forEach(f -> f.cancel(false));
        timerTasks.clear();
        requestInfoMap.clear();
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

