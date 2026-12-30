package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.application.timerlogger.ReactiveTimerLoggerHandler;
import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.timerlogger.TimerLoggerReactiveAdapter;
import co.com.bancolombia.ecs.infra.timerlogger.aop.TimerLoggerAdvisorFactory;
import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import org.springframework.aop.Advisor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Role;
import org.springframework.core.env.Environment;

/**
 * Configuración (infra/config) del feature TimerLogger para la librería reactiva.
 * <p>El consumidor solo configura el application.yaml. El timer lo gestiona el WebFilter y las clases
 * se registran por AOP ({@code ecs_java_enable_timer_logger_aop: true}) o, como alternativa manual,
 * inyectando {@link ReactiveTimerLoggerHandler}. El adaptador no es reemplazable por el consumidor.</p>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@EnableConfigurationProperties(TimerLoggerProperties.class)
public class ReactiveTimerLoggerConfiguration {

    @Bean
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public TimerLogger timerLogger(TimerLoggerProperties properties, ServiceProperties serviceProperties) {
        properties.validateServiceName(serviceProperties.getName());
        return new TimerLogger(new TimerLoggerReactiveAdapter(serviceProperties.getName(),
                properties.getTimeout(), properties.getDepth()));
    }

    /** Alternativa manual a AOP para registrar clases dentro de pipelines Reactor. */
    @Bean
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public ReactiveTimerLoggerHandler reactiveTimerLoggerHandler(TimerLogger timerLogger) {
        return new ReactiveTimerLoggerHandler(timerLogger);
    }

    /**
     * Advisor AOP que registra automáticamente las clases invocadas (handler -> use case -> adapter).
     * Static + ROLE_INFRASTRUCTURE para que el auto-proxy creator lo detecte antes de crear los beans.
     */
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnProperty(name = {TimerLoggerProperties.ENABLE_PROPERTY, TimerLoggerProperties.AOP_ENABLE_PROPERTY},
            havingValue = "true")
    public static Advisor timerLoggerClassRegistrarAdvisor(
            @Value("${" + TimerLoggerProperties.AOP_BASE_PACKAGE_PROPERTY
                    + ":" + TimerLoggerProperties.DEFAULT_AOP_BASE_PACKAGE + "}") String basePackage,
            ObjectProvider<TimerLogger> timerLogger) {
        TimerLoggerProperties validator = new TimerLoggerProperties();
        validator.setEcsJavaTimerLoggerAopBasePackage(basePackage);
        return TimerLoggerAdvisorFactory.create(validator.getAopBasePackage(), timerLogger);
    }
}

