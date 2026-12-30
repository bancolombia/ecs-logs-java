package co.com.bancolombia.ecs.infra.timerlogger;

import co.com.bancolombia.ecs.infra.EcsImperativeLogger;
import co.com.bancolombia.ecs.infra.shared.exceptions.ConstantLibraryException;
import co.com.bancolombia.ecs.infra.shared.exceptions.FeatureException;
import co.com.bancolombia.ecs.infra.shared.printlogs.PrintLog;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerRequestData;
import co.com.bancolombia.ecs.model.request.LogRequest;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;


public class TimerLoggerImperativeAdapter implements TimerLoggerGateway {

    private static final long SHUTDOWN_WAIT_SECONDS = 5;

    private final String serviceName;
    private final Duration timeout;
    private final int depth;
    private final ScheduledExecutorService executorService;
    private final Map<String, ScheduledFuture<?>> timerTasks = new ConcurrentHashMap<>();
    private final Map<String, TimerLoggerRequestData> dataByRequest = new ConcurrentHashMap<>();

    public TimerLoggerImperativeAdapter(String serviceName, Duration timeout, int depth) {
        this.serviceName = serviceName;
        this.timeout = timeout;
        this.depth = depth;
        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(1, r -> {
            Thread t = new Thread(r, "TimerLogger-" + serviceName);
            t.setDaemon(true);
            return t;
        });
        executor.setRemoveOnCancelPolicy(true);
        this.executorService = executor;
    }

    /** requestId ya validado por el dominio (TimerLoggerRequestId) en el caso de uso. */
    @Override
    public void start(String requestId) {
        if (dataByRequest.putIfAbsent(requestId, new TimerLoggerRequestData(requestId, depth)) != null) {
            return;
        }
        timerTasks.put(requestId, executorService.schedule(
                () -> logEcsOnTimeout(requestId), timeout.toMillis(), TimeUnit.MILLISECONDS));
    }

    @Override
    public void addMethod(String requestId, String className, String methodName) {
        TimerLoggerRequestData data = dataByRequest.get(requestId);
        if (data != null) {
            data.addRegister(className, methodName);
        }
    }

    @Override
    public void cancel(String requestId) {
        ScheduledFuture<?> future = timerTasks.remove(requestId);
        if (future != null) {
            future.cancel(false);
        }
        dataByRequest.remove(requestId);
    }

    @Override
    public String getServiceName() {
        return serviceName;
    }

    @Override
    public void setRequestInfo(LogRequest logRequest, String requestId) {
        TimerLoggerRequestData data = dataByRequest.get(requestId);
        if (data != null) {
            data.setRequestInfo(logRequest);
        }
    }

    private void logEcsOnTimeout(String requestId) {
        try {
            TimerLoggerRequestData data = dataByRequest.get(requestId);
            if (data == null || data.isEmpty()) {
                PrintLog.print(ConstantLibraryException.NO_CLASSES_REGISTERED, requestId);
                return;
            }
            LogRequest request = data.getRequestInfo() != null ? data.getRequestInfo() : new LogRequest();
            request.setResponseResult("TIMEOUT");
            request.setResponseCode("500");
            request.setRequestBody(Map.of("classes", data.toTrace()));
            EcsImperativeLogger.build(request, serviceName);
        } catch (RuntimeException e) {
            PrintLog.printException(new FeatureException(
                    ConstantLibraryException.TIMER_EXECUTION_ERROR, e, requestId));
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
            if (!executorService.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

