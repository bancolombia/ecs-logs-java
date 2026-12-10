package co.com.bancolombia.ecs.infra.config.timerlogger.domain;

import co.com.bancolombia.ecs.infra.config.timerlogger.infra.TimerLoggerGateway;
import co.com.bancolombia.ecs.model.request.LogRequest;
import lombok.RequiredArgsConstructor;

/**
 * Caso de uso para logging con timer no bloqueante.
 * Orquesta las operaciones de inicio, acumulación y cancelación del timer.
 */
@RequiredArgsConstructor
public class TimerLoggingUseCase {

    private final TimerLoggerGateway timerLoggerGateway;

    /**
     * Establece la información del request para incluir en el log del timer.
     *
     * @param logRequest información del request capturada del WebFilter
     * @param requestId identificador único de la petición
     */
    public void setRequestInfo(LogRequest logRequest, String requestId) {
        timerLoggerGateway.setRequestInfo(logRequest, requestId);
    }

    /**
     * Inicia el temporizador para acumular clases.
     *
     * @param requestId identificador único de la petición
     */
    public void initializeTimer(String requestId) {
        timerLoggerGateway.start(requestId);
    }

    /**
     * Agrega un nombre de clase al registro.
     *
     * @param className nombre de la clase a registrar
     */
    public void registerClassName(String className) {
        if (className == null || className.isBlank()) {
            throw new IllegalArgumentException("El nombre de la clase no puede ser nulo o vacío");
        }
        timerLoggerGateway.addClassName(className);
    }

    /**
     * Cancela el temporizador para una petición específica.
     *
     * @param requestId identificador único de la petición
     */
    public void cancelTimer(String requestId) {
        timerLoggerGateway.cancel(requestId);
    }

    /**
     * Obtiene el nombre del servicio configurado.
     *
     * @return nombre del servicio
     */
    public String getServiceName() {
        return timerLoggerGateway.getServiceName();
    }
}

