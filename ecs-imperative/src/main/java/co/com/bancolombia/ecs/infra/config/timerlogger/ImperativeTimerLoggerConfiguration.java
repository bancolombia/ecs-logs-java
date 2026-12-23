package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.timerlogger.TimerLoggerImperativeAdapter;
import co.com.bancolombia.ecs.infra.timerlogger.aop.TimerLoggerAdvisorFactory;
import org.springframework.aop.Advisor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Role;
import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Configuración (infra/config) del feature TimerLogger para la librería imperativa.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(TimerLoggerProperties.class)
public class ImperativeTimerLoggerConfiguration {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public TimerLoggerGateway timerLoggerGateway(TimerLoggerProperties properties,
                                                 ServiceProperties serviceProperties) {
        properties.validateServiceName(serviceProperties.getName());
        return new TimerLoggerImperativeAdapter(serviceProperties.getName(), properties.getTimeout(),
                properties.getDepth());
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public TimerLogger timerLogger(TimerLoggerGateway timerLoggerGateway) {
        return new TimerLogger(timerLoggerGateway);
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnProperty(name = {TimerLoggerProperties.ENABLE_PROPERTY, TimerLoggerProperties.AOP_ENABLE_PROPERTY},
            havingValue = "true")
    public static Advisor timerLoggerClassRegistrarAdvisor(
            @org.springframework.beans.factory.annotation.Value("${" + TimerLoggerProperties.AOP_BASE_PACKAGE_PROPERTY
                    + ":" + TimerLoggerProperties.DEFAULT_AOP_BASE_PACKAGE + "}") String basePackage,
            ObjectProvider<TimerLogger> timerLogger) {
        TimerLoggerProperties validator = new TimerLoggerProperties();
        validator.setEcsJavaTimerLoggerAopBasePackage(basePackage);
        return TimerLoggerAdvisorFactory.create(validator.getAopBasePackage(), timerLogger);
    }
}

