package co.com.bancolombia.ecs.infra.timerlogger.domain;

import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Datos de la característica TimerLogger para una petición: información del request
 * y las clases registradas, limitadas por la profundidad configurada.
 * <p>
 * depth &gt; 0: se almacenan como máximo {@code depth} registros (memoria acotada).<br>
 * depth = 0 (configurado como 0000): se registra hasta el final de la petición.
 */
public class TimerLoggerRequestData {

    public static final int UNLIMITED_DEPTH = 0;
    private static final String SEPARATOR = " -> ";

    @Getter
    private final String requestId;
    @Getter
    private final int depth;
    private final List<TimerLoggerRegister> registers = new ArrayList<>();
    @Getter
    private volatile LogRequest requestInfo;

    public TimerLoggerRequestData(String requestId, int depth) {
        if (depth < 0) {
            throw new IllegalArgumentException("La profundidad no puede ser negativa");
        }
        this.requestId = requestId;
        this.depth = depth;
    }

    public void setRequestInfo(LogRequest requestInfo) {
        this.requestInfo = requestInfo;
    }

    /**
     * Agrega la clase si no supera la profundidad y no repite la última registrada.
     * @return true si se almacenó.
     */
    public synchronized boolean addRegister(String className) {
        if (className == null || className.isBlank() || isFull()) {
            return false;
        }
        String value = className.trim();
        if (!registers.isEmpty() && registers.get(registers.size() - 1).getClassName().equals(value)) {
            return false;
        }
        return registers.add(TimerLoggerRegister.of(requestId, value));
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


    public synchronized String toTrace() {
        //TODO [0:{timestamp:10,package,clase1.metodo},]
        //TODO [timestamp:10|usecase.delegateexception.management.create.delegate|CreateDelegateV2UseCase.createDelegateValidations]
        // La impresion debe salir en el orden del timestamp, garantizar el orden (clave el timestamp y el texto como valor)


        //TODO {"100000001":"CreateDelegateV2UseCase.createDelegateValidations",
        //      "1798128000":"CreateDelegateV2UseCase.validateDelegateRequest",
        //      "1798128001":"CreateDelegateV2UseCase.validateOptionalIdentity",
        //      "1798128002":"CreateDelegateV2UseCase.validateExistAidInNaturalPersonOrJuridicPerson"}
        // etiquetas de json para garantizar el orden
        // solo se debe hacer al momento de imprimir el log para no llenarnos de estructuras
        return registers.stream().map(TimerLoggerRegister::getClassName).collect(Collectors.joining(SEPARATOR));
    }

    public synchronized void clear() {
        registers.clear();
        requestInfo = null;
    }
}

