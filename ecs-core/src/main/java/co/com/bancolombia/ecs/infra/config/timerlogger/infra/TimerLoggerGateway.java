package co.com.bancolombia.ecs.infra.config.timerlogger.infra;

import java.time.Duration;
import co.com.bancolombia.ecs.model.request.LogRequest;

/**
 * Puerto que define el contrato para un logger no bloqueante con timer.
 * Permite acumular nombres de clases y registrar un log ECS cuando el tiempo expire.
 */
public interface TimerLoggerGateway {

    /**
     * Inicia el temporizador no bloqueante para una petición específica.
     *
     * @param requestId identificador único de la petición
     */
    void start(String requestId);

    /**
     * Agrega un nombre de clase al acumulador.
     *
     * @param className nombre de la clase a agregar
     */
    void addClassName(String className);

    /**
     * Cancela el temporizador si está activo para una petición específica.
     *
     * @param requestId identificador único de la petición
     */
    void cancel(String requestId);

    /**
     * Obtiene el nombre del servicio.
     *
     * @return nombre del servicio
     */
    String getServiceName();

    /**
     * Obtiene el timeout configurado.
     *
     * @return duración del timeout
     */
    Duration getTimeout();

    /**
     * Establece la información del request para incluir en el log ECS.
     * Esta información será utilizada cuando el timer expire.
     *
     * @param logRequest información del request capturada del WebFilter
     * @param requestId identificador único de la petición
     */
    void setRequestInfo(LogRequest logRequest, String requestId);
}

