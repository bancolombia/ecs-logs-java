package co.com.bancolombia.ecs.domain.service;

import java.time.Duration;

/**
 * Puerto que define el contrato para un logger no bloqueante con timer.
 * Permite acumular nombres de clases y registrar un log ECS cuando el tiempo expire.
 */
public interface ClassTimerLoggerPort {

    /**
     * Inicia el temporizador no bloqueante.
     */
    void start();

    /**
     * Agrega un nombre de clase al acumulador.
     *
     * @param className nombre de la clase a agregar
     */
    void addClassName(String className);

    /**
     * Cancela el temporizador si está activo.
     */
    void cancel();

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
}

