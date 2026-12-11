package co.com.bancolombia.ecs.infra.timerlogger.aop;
}
    }
        }
            // El registro de trazas nunca debe romper la ejecución del negocio
        } catch (RuntimeException ignored) {
            }
                logger.registerClassName(targetClass.getName());
            if (logger != null) {
            TimerLogger logger = timerLogger.getIfAvailable();
            Class<?> targetClass = ClassUtils.getUserClass(AopUtils.getTargetClass(target));
            }
                return;
            if (target == null) {
            Object target = invocation.getThis();
        try {
    private void register(MethodInvocation invocation) {

    }
        return invocation.proceed();
        }
            register(invocation);
        if (!ReflectionUtils.isObjectMethod(invocation.getMethod())) {
    public Object invoke(MethodInvocation invocation) throws Throwable {
    @Override

    private final ObjectProvider<TimerLogger> timerLogger;

public class TimerLoggerClassRegistrarInterceptor implements MethodInterceptor {
@RequiredArgsConstructor
 */
 * <p>Nunca afecta el flujo de negocio: cualquier error al registrar se ignora.</p>
 *
 * orden de invocación handler -> use case -> adapter.</p>
 * <p>En flujos reactivos el registro ocurre al ensamblar el pipeline, que respeta el
 *
 * público es invocado (handler, caso de uso, adapter...).
 * Interceptor AOP que registra automáticamente en el TimerLogger la clase cuyo método
/**

import org.springframework.util.ReflectionUtils;
import org.springframework.util.ClassUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.aop.support.AopUtils;
import org.aopalliance.intercept.MethodInvocation;
import org.aopalliance.intercept.MethodInterceptor;
import lombok.RequiredArgsConstructor;
import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;


