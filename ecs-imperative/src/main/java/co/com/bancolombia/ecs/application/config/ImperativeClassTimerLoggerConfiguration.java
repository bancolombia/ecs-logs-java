package co.com.bancolombia.ecs.application.config;

import co.com.bancolombia.ecs.infra.config.timerlogger.infra.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.config.timerlogger.domain.TimerLoggingUseCase;
import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.logger.ImperativeTimerLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.DispatcherServlet;
/**
 * Configuración automática para ClassTimerLogger en ambiente imperativo.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(DispatcherServlet.class)
@EnableConfigurationProperties(ImperativeClassTimerLoggerProperties.class)
@RequiredArgsConstructor
public class ImperativeClassTimerLoggerConfiguration {

    private final ImperativeClassTimerLoggerProperties properties;
    private final ServiceProperties serviceProperties;

    @Bean
    @ConditionalOnMissingBean
    public TimerLoggerGateway imperativeClassTimerLogger() {
        return new ImperativeTimerLogger(
            serviceProperties.getName(),
            properties.getTimeout()
        );
    }

    @Bean
    @ConditionalOnMissingBean
    public TimerLoggingUseCase classTimerLoggingUseCase(TimerLoggerGateway timerLoggerGateway) {
        return new TimerLoggingUseCase(timerLoggerGateway);
    }
}

