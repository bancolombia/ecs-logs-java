package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsImperativeLogger;
import co.com.bancolombia.ecs.infra.config.timerlogger.ConstantTimerLoggerException;
import co.com.bancolombia.ecs.infra.shared.exceptions.FeatureException;
import co.com.bancolombia.ecs.infra.shared.printlogs.PrintLog;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerRequestData;
import co.com.bancolombia.ecs.model.request.LogRequest;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Adaptador imperativo del dominio TimerLogger (ScheduledExecutorService).
 * Los datos de cada petición se aíslan en un {@link TimerLoggerRequestData} acotado por la profundidad.
 */
public class TimerLoggerImperativeAdapter implements TimerLoggerGateway {

    public static final int DEFAULT_DEPTH = 4;

    private final String serviceName;
    private final Duration timeout;
    private final int depth;
    private final TimerLoggerRequestData globalData;
    private final ScheduledExecutorService executorService;
    private final Map<String, ScheduledFuture<?>> timerTasks = new ConcurrentHashMap<>();
    private final Map<String, TimerLoggerRequestData> dataByRequest = new ConcurrentHashMap<>();

    public TimerLoggerImperativeAdapter(String serviceName, Duration timeout) {
        this(serviceName, timeout, DEFAULT_DEPTH);
    }

    public TimerLoggerImperativeAdapter(String serviceName, Duration timeout, int depth) {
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
        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(1, r -> {
            Thread t = new Thread(r, "TimerLogger-" + serviceName);
            t.setDaemon(true);
            return t;
        });
        executor.setRemoveOnCancelPolicy(true);
        this.executorService = executor;
    }

    @Override
    public void start(String requestId) {
        String timerRequestId = requestId != null ? requestId : UUID.randomUUID().toString();
        if (dataByRequest.putIfAbsent(timerRequestId, new TimerLoggerRequestData(timerRequestId, depth)) != null) {
            return;
        }
        globalData.clear();
        timerTasks.put(timerRequestId, executorService.schedule(
                () -> logEcsOnTimeout(timerRequestId), timeout.toMillis(), TimeUnit.MILLISECONDS));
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
        ScheduledFuture<?> future = timerTasks.remove(requestId);
        if (future != null && !future.isDone()) {
            future.cancel(false);
        }
        dataByRequest.remove(requestId);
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

    private void logEcsOnTimeout(String requestId) {
        try {
            TimerLoggerRequestData data = dataByRequest.get(requestId);
            TimerLoggerRequestData source = data != null && !data.isEmpty() ? data : globalData;
            if (source.isEmpty()) {
                PrintLog.print(ConstantTimerLoggerException.NO_CLASSES_REGISTERED, requestId);
                return;
            }
            LogRequest request = data != null && data.getRequestInfo() != null
                    ? data.getRequestInfo() : globalData.getRequestInfo();
            if (request == null) {
                request = new LogRequest();
            }
            request.setResponseResult("TIMEOUT");
            request.setResponseCode("500");
            request.setRequestBody(Map.of("classes", source.toTrace()));
            EcsImperativeLogger.build(request, serviceName);
        } catch (Exception e) {
            PrintLog.printException(new FeatureException(
                    ConstantTimerLoggerException.TIMER_EXECUTION_ERROR, e, requestId));
        } finally {
            timerTasks.remove(requestId);
            dataByRequest.remove(requestId);
        }
    }

    public void shutdown() {
        timerTasks.values().forEach(f -> f.cancel(false));
        timerTasks.clear();
        dataByRequest.clear();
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

