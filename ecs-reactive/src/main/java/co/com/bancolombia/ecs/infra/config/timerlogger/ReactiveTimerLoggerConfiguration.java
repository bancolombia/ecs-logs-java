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

    @Bean
    @ConditionalOnProperty(name = TimerLoggerProperties.ENABLE_PROPERTY, havingValue = "true")
    public ReactiveTimerLoggerHandler reactiveTimerLoggerHandler(TimerLogger timerLogger) {
        return new ReactiveTimerLoggerHandler(timerLogger);
    }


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

