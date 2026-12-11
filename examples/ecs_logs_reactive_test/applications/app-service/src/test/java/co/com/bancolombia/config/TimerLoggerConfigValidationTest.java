package co.com.bancolombia.config;

import co.com.bancolombia.ecs.infra.config.timerlogger.TimerLoggerProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Valida en tiempo de build (gradle test/build) el dominio de valores del feature TimerLogger.
 * Si un parámetro no es admitido, el build falla con el código conocido (ECS-TL-00X).
 */
class TimerLoggerConfigValidationTest {

    @Test
    void timerLoggerPropertiesMustBeValid() throws Exception {
        var environment = new StandardEnvironment();
        new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yaml"))
                .forEach(environment.getPropertySources()::addLast);

        TimerLoggerProperties properties = Binder.get(environment)
                .bindOrCreate(TimerLoggerProperties.PREFIX, TimerLoggerProperties.class);

        assertDoesNotThrow(properties::afterPropertiesSet);
        assertDoesNotThrow(() -> properties.validateServiceName(environment.getProperty("spring.application.name")));
    }
}

