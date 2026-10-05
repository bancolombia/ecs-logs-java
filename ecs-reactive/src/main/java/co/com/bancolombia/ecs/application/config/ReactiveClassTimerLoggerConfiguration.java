package co.com.bancolombia.ecs.application.config;

import co.com.bancolombia.ecs.application.usecase.ClassTimerLoggingUseCase;
import co.com.bancolombia.ecs.domain.service.ClassTimerLoggerPort;
import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.logger.ReactiveClassTimerLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.server.WebFilter;

/**
 * Configuración automática para ClassTimerLogger en ambiente reactivo.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnClass(WebFilter.class)
@EnableConfigurationProperties(ReactiveClassTimerLoggerProperties.class)
@RequiredArgsConstructor
public class ReactiveClassTimerLoggerConfiguration {

    private final ReactiveClassTimerLoggerProperties properties;
    private final ServiceProperties serviceProperties;

    @Bean
    @ConditionalOnMissingBean
    public ClassTimerLoggerPort reactiveClassTimerLogger() {
        return new ReactiveClassTimerLogger(
            serviceProperties.getName(),
            properties.getTimeout()
        );
    }

    @Bean
    @ConditionalOnMissingBean
    public ClassTimerLoggingUseCase classTimerLoggingUseCase(ClassTimerLoggerPort classTimerLoggerPort) {
        return new ClassTimerLoggingUseCase(classTimerLoggerPort);
    }
}

