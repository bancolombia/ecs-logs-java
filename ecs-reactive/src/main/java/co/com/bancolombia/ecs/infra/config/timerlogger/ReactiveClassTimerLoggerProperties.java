package co.com.bancolombia.ecs.infra.config.timerlogger;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Propiedades de configuración para el ClassTimerLogger reactivo.
 *
 * Ejemplo de uso en application.yml:
 *
 * ecs:
 *   class-timer-logger:
 *     timeout: 5s
 */
@Data
@ConfigurationProperties(prefix = "ecs.class-timer-logger")
public class ReactiveClassTimerLoggerProperties {

    /**
     * Timeout del timer antes de registrar el log ECS.
     * Por defecto: 10 segundos.
     */
    private Duration timeout = Duration.ofSeconds(10);
}

