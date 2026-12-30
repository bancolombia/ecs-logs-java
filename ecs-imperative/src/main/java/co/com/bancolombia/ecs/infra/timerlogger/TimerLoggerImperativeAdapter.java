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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Adaptador imperativo del dominio TimerLogger (ScheduledExecutorService).
 * <p>Uso interno: solo lo crea {@code ImperativeTimerLoggerConfiguration} con valores ya validados
 * por {@code TimerLoggerProperties}; el requestId lo genera siempre el WebFilter.</p>
 */
public class TimerLoggerImperativeAdapter implements TimerLoggerGateway {

    private static final long SHUTDOWN_WAIT_SECONDS = 5;

    private final String serviceName;
    private final Duration timeout;
    private final int depth;
    private final TimerLoggerRequestData globalData;
    private final ScheduledExecutorService executorService;
    private final Map<String, ScheduledFuture<?>> timerTasks = new ConcurrentHashMap<>();
    private final Map<String, TimerLoggerRequestData> dataByRequest = new ConcurrentHashMap<>();

    public TimerLoggerImperativeAdapter(String serviceName, Duration timeout, int depth) {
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
        if (dataByRequest.putIfAbsent(requestId, new TimerLoggerRequestData(requestId, depth)) != null) {
            return;
        }
        globalData.clear();
        timerTasks.put(requestId, executorService.schedule(
                () -> logEcsOnTimeout(requestId), timeout.toMillis(), TimeUnit.MILLISECONDS));
    }

    @Override
    public void addMethod(String requestId, String className, String methodName) {
        TimerLoggerRequestData data = requestId == null ? null : dataByRequest.get(requestId);
        (data != null ? data : globalData).addRegister(className, methodName);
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
        globalData.setRequestInfo(logRequest);
        TimerLoggerRequestData data = dataByRequest.get(requestId);
        if (data != null) {
            data.setRequestInfo(logRequest);
        }
    }

    /** Se ejecuta en el hilo del scheduler: ninguna excepción puede propagarse, se imprime con PrintLog. */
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
        } catch (RuntimeException e) {
            PrintLog.printException(new FeatureException(
                    ConstantTimerLoggerException.TIMER_EXECUTION_ERROR, e, requestId));
        } finally {
            timerTasks.remove(requestId);
            dataByRequest.remove(requestId);
        }
    }

    /** Invocado por Spring al cerrar el contexto (destroyMethod). */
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

