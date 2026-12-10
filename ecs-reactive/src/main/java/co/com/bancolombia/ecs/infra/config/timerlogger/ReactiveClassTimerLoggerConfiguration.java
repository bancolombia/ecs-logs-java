package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.infra.config.timerlogger.infra.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.config.timerlogger.domain.TimerLoggingUseCase;
import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.timerlogger.TimerLoggerReactiveAdapter;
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
    public co.com.bancolombia.ecs.domain.timerlogger.TimerLoggerGateway timerLoggerGateway() {
        return new TimerLoggerReactiveAdapter(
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

