package co.com.bancolombia.ecs.infra.timerlogger.aop;

import co.com.bancolombia.ecs.infra.config.timerlogger.TimerLoggerProperties;
import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import org.springframework.aop.Advisor;
import org.springframework.aop.aspectj.AspectJExpressionPointcut;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Construye el Advisor AOP del TimerLogger a partir del paquete base configurado.
 * Reutilizado por las librerías reactiva e imperativa.
 */
public final class TimerLoggerAdvisorFactory {

    private TimerLoggerAdvisorFactory() {
    }

    public static String buildExpression(String basePackage) {
        return "execution(public * " + basePackage + "..*.*(..))"
                + " && !within(" + TimerLoggerProperties.LIBRARY_PACKAGE + "..*)"
                + " && !@within(org.springframework.context.annotation.Configuration)"
                + " && !@within(org.springframework.boot.autoconfigure.SpringBootApplication)"
                + " && !@within(org.springframework.boot.context.properties.ConfigurationProperties)";
    }

    public static Advisor create(String basePackage, ObjectProvider<TimerLogger> timerLogger) {
        AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
        pointcut.setExpression(buildExpression(basePackage));
        DefaultPointcutAdvisor advisor =
                new DefaultPointcutAdvisor(pointcut, new TimerLoggerClassRegistrarInterceptor(timerLogger));
        advisor.setOrder(Integer.MIN_VALUE);
        return advisor;
    }
}

