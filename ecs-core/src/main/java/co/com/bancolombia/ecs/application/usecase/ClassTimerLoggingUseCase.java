package co.com.bancolombia.ecs.application.usecase;

import co.com.bancolombia.ecs.domain.service.ClassTimerLoggerPort;
import lombok.RequiredArgsConstructor;

/**
 * Caso de uso para logging con timer no bloqueante.
 * Orquesta las operaciones de inicio, acumulación y cancelación del timer.
 */
@RequiredArgsConstructor
public class ClassTimerLoggingUseCase {

    private final ClassTimerLoggerPort classTimerLoggerPort;

    /**
     * Inicia el temporizador para acumular clases.
     */
    public void initializeTimer() {
        classTimerLoggerPort.start();
    }

    /**
     * Agrega un nombre de clase al registro.
     *
     * @param className nombre de la clase a registrar
     */
    public void registerClassName(String className) {
        System.out.println("Registrando clase: " + className);
        if (className == null || className.isBlank()) {
            throw new IllegalArgumentException("El nombre de la clase no puede ser nulo o vacío");
        }
        classTimerLoggerPort.addClassName(className);
    }

    /**
     * Cancela el temporizador.
     */
    public void cancelTimer() {
        classTimerLoggerPort.cancel();
    }

    /**
     * Obtiene el nombre del servicio configurado.
     *
     * @return nombre del servicio
     */
    public String getServiceName() {
        return classTimerLoggerPort.getServiceName();
    }
}

