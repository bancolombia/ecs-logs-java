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
import reactor.core.publisher.Mono;

/**
 * Ejemplo de controlador reactivo que utiliza ClassTimerLoggingUseCase.
 *
 * Este ejemplo muestra cómo:
 * 1. Inyectar el use case en el controlador
 * 2. Iniciar el timer al recibir un request
 * 3. Registrar nombres de clases durante el procesamiento
 * 4. El timer automáticamente registrará un log ECS cuando expire
 */
@Log4j2
@RestController
@RequestMapping("/api/v1/ejemplo")
@RequiredArgsConstructor
public class EjemploReactiveController {

    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;

    /**
     * Endpoint que inicia un procesamiento con timer.
     *
     * Flujo:
     * 1. Recibe el request
     * 2. Inicia el timer (configurado por defecto a 10 segundos)
     * 3. Realiza operaciones registrando las clases visitadas
     * 4. Cuando vence el timer, se registra un log ECS con todas las clases
     *
     * Ejemplo de request:
     * POST /api/v1/ejemplo/procesar
     * {
     *   "datos": "información a procesar"
     * }
     */
    @PostMapping("/procesar")
    public Mono<ResponseEntity<String>> procesarConTimer(@RequestBody String datos) {
        log.info("Iniciando procesamiento con timer para datos: {}", datos);

        // 1. Iniciar el timer no bloqueante
        classTimerLoggingUseCase.initializeTimer();

        // 2. Simular procesamiento en múltiples clases
        return Mono.fromCallable(() -> {
            // Registrar cada clase que participa en el procesamiento
            classTimerLoggingUseCase.registerClassName("co.com.bancolombia.ejemplo.application.controller.EjemploReactiveController");

            // Realizar operación en primera clase de negocio
            var resultado1 = procesarEnPrimeraClase(datos);
            classTimerLoggingUseCase.registerClassName("co.com.bancolombia.ejemplo.domain.service.ProcesadorNegocio");

            // Realizar operación en segunda clase de negocio
            var resultado2 = procesarEnSegundaClase(resultado1);
            classTimerLoggingUseCase.registerClassName("co.com.bancolombia.ejemplo.domain.service.ValidadorNegocio");

            // Persistir resultado
            guardarResultado(resultado2);
            classTimerLoggingUseCase.registerClassName("co.com.bancolombia.ejemplo.infra.persistence.RepositorioDatos");

            return resultado2;
        })
        .map(resultado -> ResponseEntity.ok("Procesamiento completado: " + resultado))
        .onErrorResume(error -> {
            log.error("Error en procesamiento: {}", error.getMessage(), error);
            classTimerLoggingUseCase.cancelTimer();
            return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error en procesamiento"));
        });

        // Nota: El timer continuará ejecutándose en background y registrará el log ECS
        // cuando expire, sin bloquear el flujo de la aplicación.
    }

    /**
     * Endpoint para cancelar el timer manualmente (si es necesario).
     *
     * Ejemplo: cuando se cancela el procesamiento antes de que venza el timer.
     */
    @GetMapping("/cancelar-timer")
    public Mono<ResponseEntity<String>> cancelarTimer() {
        log.info("Cancelando timer");
        classTimerLoggingUseCase.cancelTimer();
        return Mono.just(ResponseEntity.ok("Timer cancelado"));
    }

    // Métodos auxiliares simulados
    private String procesarEnPrimeraClase(String datos) {
        return "Procesado1: " + datos;
    }

    private String procesarEnSegundaClase(String datos) {
        return "Procesado2: " + datos;
    }

    private void guardarResultado(String resultado) {
        log.debug("Guardando resultado: {}", resultado);
    }
}

