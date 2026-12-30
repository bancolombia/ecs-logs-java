package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.timerlogger.TimerLoggerImperativeAdapter;
import co.com.bancolombia.ecs.infra.timerlogger.aop.TimerLoggerAdvisorFactory;
import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import org.springframework.aop.Advisor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Role;
import org.springframework.core.env.Environment;

/**
 * Configuración (infra/config) del feature TimerLogger para la librería imperativa.
 * <p>El consumidor solo configura el application.yaml; el timer lo gestiona el WebFilter
 * y las clases se registran por AOP. El adaptador no es reemplazable por el consumidor.</p>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(TimerLoggerProperties.class)
public class ImperativeTimerLoggerConfiguration {

    /** Bean propio solo para que Spring invoque {@code shutdown} del scheduler al cerrar el contexto. */
    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public TimerLoggerImperativeAdapter timerLoggerImperativeAdapter(TimerLoggerProperties properties,
                                                                     ServiceProperties serviceProperties) {
        properties.validateServiceName(serviceProperties.getName());
        return new TimerLoggerImperativeAdapter(serviceProperties.getName(), properties.getTimeout(),
                properties.getDepth());
    }

    @Bean
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public TimerLogger timerLogger(TimerLoggerImperativeAdapter timerLoggerImperativeAdapter) {
        return new TimerLogger(timerLoggerImperativeAdapter);
    }

    /**
     * Advisor AOP que registra automáticamente las clases invocadas.
     * Static + ROLE_INFRASTRUCTURE para que el auto-proxy creator lo detecte antes de crear los beans;
     * por ser static el paquete base se lee del {@link Environment} y no con {@code @Value}.
     */
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnProperty(name = {TimerLoggerProperties.ENABLE_PROPERTY, TimerLoggerProperties.AOP_ENABLE_PROPERTY},
            havingValue = "true")
    public static Advisor timerLoggerClassRegistrarAdvisor(Environment environment,
                                                           ObjectProvider<TimerLogger> timerLogger) {
        TimerLoggerProperties validator = new TimerLoggerProperties();
        validator.setEcsJavaTimerLoggerAopBasePackage(environment.getProperty(
                TimerLoggerProperties.AOP_BASE_PACKAGE_PROPERTY, TimerLoggerProperties.DEFAULT_AOP_BASE_PACKAGE));
        return TimerLoggerAdvisorFactory.create(validator.getAopBasePackage(), timerLogger);
    }
}

