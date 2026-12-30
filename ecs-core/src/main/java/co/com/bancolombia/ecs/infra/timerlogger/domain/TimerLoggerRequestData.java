package co.com.bancolombia.ecs.infra.timerlogger.domain;

import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.Getter;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Datos de la característica TimerLogger para una petición: información del request
 * y los métodos ejecutados (clase.método + timestamp), limitados por la profundidad configurada.
 * <p>
 * depth &gt; 0: se almacenan como máximo {@code depth} registros (memoria acotada).<br>
 * depth = 0 (configurado como 0000): se registra hasta el final de la petición.
 * <p>
 * Formato de salida (ordenado por timestamp):
 * <pre>{"1798128000000001":"CreateDelegateV2UseCase.createDelegateValidations",
 *  "1798128000000002":"CreateDelegateV2UseCase.validateDelegateRequest"}</pre>
 */
public class TimerLoggerRequestData {

    public static final int UNLIMITED_DEPTH = 0;

    @Getter
    private final String requestId;
    @Getter
    private final int depth;
    private final List<TimerLoggerRegister> registers = new ArrayList<>();
    private long lastTimestamp;
    @Getter
    private volatile LogRequest requestInfo;

    /** depth ya validado por TimerLoggerProperties (0..9999). */
    public TimerLoggerRequestData(String requestId, int depth) {
        this.requestId = requestId;
        this.depth = depth;
    }

    public void setRequestInfo(LogRequest requestInfo) {
        this.requestInfo = requestInfo;
    }

    /**
     * Agrega la ejecución clase.método si no supera la profundidad y no repite la última registrada.
     * className ya validado por el caso de uso TimerLogger.
     * @return true si se almacenó.
     */
    public synchronized boolean addRegister(String className, String methodName) {
        if (isFull()) {
            return false;
        }
        if (!registers.isEmpty() && registers.get(registers.size() - 1).isSameExecution(className, methodName)) {
            return false;
        }
        return registers.add(TimerLoggerRegister.of(className, methodName, nextTimestamp()));
    }

    public synchronized boolean isFull() {
        return depth != UNLIMITED_DEPTH && registers.size() >= depth;
    }

    public synchronized boolean isEmpty() {
        return registers.isEmpty();
    }

    public synchronized List<TimerLoggerRegister> getRegisters() {
        return List.copyOf(registers);
    }

    /**
     * Estructura ordenada por timestamp (clave) con {@code Clase.metodo} (valor).
     * Se construye solo al imprimir el log para no mantener estructuras adicionales en memoria.
     */
    public synchronized Map<String, String> toTraceMap() {
        Map<String, String> trace = new LinkedHashMap<>();
        registers.forEach(r -> trace.put(String.valueOf(r.getTimestamp()), r.toTraceValue()));
        return trace;
    }

    /** Representación JSON ordenada: {"timestamp":"Clase.metodo",...}. */
    public synchronized String toTrace() {
        return toTraceMap().entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\":\"" + escape(e.getValue()) + "\"")
                .collect(Collectors.joining(",", "{", "}"));
    }

    public synchronized void clear() {
        registers.clear();
        lastTimestamp = 0;
        requestInfo = null;
    }

    /** Epoch en microsegundos; si coincide con el anterior se incrementa para mantener unicidad y orden. */
    private long nextTimestamp() {
        long now = ChronoUnit.MICROS.between(Instant.EPOCH, Instant.now());
        lastTimestamp = Math.max(now, lastTimestamp + 1);
        return lastTimestamp;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}

