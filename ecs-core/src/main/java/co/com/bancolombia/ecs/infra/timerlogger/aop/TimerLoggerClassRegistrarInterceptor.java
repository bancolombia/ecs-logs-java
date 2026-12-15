package co.com.bancolombia.ecs.infra.timerlogger.aop;
import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import lombok.RequiredArgsConstructor;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;
/**
 * Interceptor AOP que registra automaticamente en el TimerLogger la clase cuyo metodo
 * publico es invocado (handler, caso de uso, adapter...).
 *
 * <p>En flujos reactivos el registro ocurre al ensamblar el pipeline, que respeta el
 * orden de invocacion handler -> use case -> adapter.</p>
 *
 * <p>Nunca afecta el flujo de negocio: cualquier error al registrar se ignora.</p>
 */
@RequiredArgsConstructor
public class TimerLoggerClassRegistrarInterceptor implements MethodInterceptor {
    private final ObjectProvider<TimerLogger> timerLogger;
    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        if (!ReflectionUtils.isObjectMethod(invocation.getMethod())) {
            register(invocation);
        }
        return invocation.proceed();
    }
    private void register(MethodInvocation invocation) {
        try {
            Object target = invocation.getThis();
            if (target == null) {
                return;
            }
            Class<?> targetClass = ClassUtils.getUserClass(AopUtils.getTargetClass(target));
            TimerLogger logger = timerLogger.getIfAvailable();
            if (logger != null) {
                logger.registerClassName(targetClass.getName());
            }
        } catch (RuntimeException ignored) {
            // El registro de trazas nunca debe romper la ejecucion del negocio
        }
    }
}