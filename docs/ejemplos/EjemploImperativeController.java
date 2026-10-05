package co.com.bancolombia.ejemplo.application.controller;

import co.com.bancolombia.ecs.application.usecase.ClassTimerLoggingUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ejemplo de controlador imperativo que utiliza ClassTimerLoggingUseCase.
 *
 * Este ejemplo muestra cómo:
 * 1. Inyectar el use case en el controlador
 * 2. Iniciar el timer al recibir un request
 * 3. Registrar nombres de clases durante el procesamiento
 * 4. El timer automáticamente registrará un log ECS cuando expire (en background)
 */
@Log4j2
@RestController
@RequestMapping("/api/v1/ejemplo")
@RequiredArgsConstructor
public class EjemploImperativeController {

    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;

    /**
     * Endpoint que inicia un procesamiento con timer.
     *
     * Flujo:
     * 1. Recibe el request
     * 2. Inicia el timer (configurado por defecto a 10 segundos)
     * 3. Realiza operaciones registrando las clases visitadas
     * 4. Cuando vence el timer, se registra un log ECS con todas las clases (en thread separado)
     *
     * Ejemplo de request:
     * POST /api/v1/ejemplo/procesar
     * Content-Type: application/json
     *
     * {
     *   "datos": "información a procesar"
     * }
     */
    @PostMapping("/procesar")
    public ResponseEntity<String> procesarConTimer(@RequestBody String datos) {
        log.info("Iniciando procesamiento con timer para datos: {}", datos);

        try {
            // 1. Iniciar el timer no bloqueante (ejecuta en ScheduledThreadPool)
            classTimerLoggingUseCase.initializeTimer();

            // 2. Registrar las clases que participan en el procesamiento
            classTimerLoggingUseCase.registerClassName(
                "co.com.bancolombia.ejemplo.application.controller.EjemploImperativeController");

            // Realizar operación en primera clase de negocio
            String resultado1 = procesarEnPrimeraClase(datos);
            classTimerLoggingUseCase.registerClassName(
                "co.com.bancolombia.ejemplo.domain.service.ProcesadorNegocio");

            // Realizar operación en segunda clase de negocio
            String resultado2 = procesarEnSegundaClase(resultado1);
            classTimerLoggingUseCase.registerClassName(
                "co.com.bancolombia.ejemplo.domain.service.ValidadorNegocio");

            // Persistir resultado
            guardarResultado(resultado2);
            classTimerLoggingUseCase.registerClassName(
                "co.com.bancolombia.ejemplo.infra.persistence.RepositorioDatos");

            log.info("Procesamiento completado. Timer continuará en background");
            return ResponseEntity.ok("Procesamiento completado: " + resultado2);

        } catch (Exception e) {
            log.error("Error en procesamiento: {}", e.getMessage(), e);
            // Cancelar el timer si algo falla
            classTimerLoggingUseCase.cancelTimer();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error en procesamiento");
        }
    }

    /**
     * Endpoint para cancelar el timer manualmente.
     *
     * Ejemplo: cuando se cancela el procesamiento antes de que venza el timer.
     *
     * GET /api/v1/ejemplo/cancelar-timer
     */
    @GetMapping("/cancelar-timer")
    public ResponseEntity<String> cancelarTimer() {
        log.info("Cancelando timer manualmente");
        classTimerLoggingUseCase.cancelTimer();
        return ResponseEntity.ok("Timer cancelado. No se registrará log ECS");
    }

    // Métodos auxiliares simulados
    private String procesarEnPrimeraClase(String datos) {
        log.debug("Procesando en primera clase");
        return "Procesado1: " + datos;
    }

    private String procesarEnSegundaClase(String datos) {
        log.debug("Procesando en segunda clase");
        return "Procesado2: " + datos;
    }

    private void guardarResultado(String resultado) {
        log.debug("Guardando resultado: {}", resultado);
    }
}

