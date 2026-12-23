package co.com.bancolombia.ecs.infra.timerlogger.aop;

import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import lombok.RequiredArgsConstructor;
import org.aopalliance.intercept.MethodInvocation;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.ContextView;

/**
 * Interceptor AOP que registra automaticamente en el TimerLogger la clase cuyo metodo
 * publico es invocado (handler, caso de uso, adapter...).
 *
 * <ul>
 *   <li><b>Mono/Flux</b>: el registro se difiere al momento de la <i>suscripcion</i>
 *   ({@code deferContextual}), es decir cuando el flujo realmente llega a la clase, y se
 *   asocia al requestId presente en el Reactor Context (aislado por peticion).</li>
 *   <li><b>Otros tipos</b> (imperativo): el registro ocurre al invocar el metodo.</li>
 * </ul>
 *
 * <p>Nunca afecta el flujo de negocio: cualquier error al registrar se ignora.</p>
 */
@RequiredArgsConstructor
public class TimerLoggerClassRegistrarInterceptor implements MethodInterceptor {

    private final ObjectProvider<TimerLogger> timerLogger;

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        if (ReflectionUtils.isObjectMethod(invocation.getMethod())) {
            return invocation.proceed();
        }
        String className = resolveClassName(invocation);
        if (className == null) {
            return invocation.proceed();
        }

        Class<?> returnType = invocation.getMethod().getReturnType();
        if (Mono.class.isAssignableFrom(returnType)) {
            Mono<?> source = (Mono<?>) invocation.proceed();
            return source == null ? null : Mono.deferContextual(ctx -> {
                register(ctx, className);
                return source;
            });
        }
        if (Flux.class.isAssignableFrom(returnType)) {
            Flux<?> source = (Flux<?>) invocation.proceed();
            return source == null ? null : Flux.deferContextual(ctx -> {
                register(ctx, className);
                return source;
            });
        }

        register(null, className);
        return invocation.proceed();
    }

    private String resolveClassName(MethodInvocation invocation) {
        Object target = invocation.getThis();
        if (target == null) {
            return null;
        }
        return ClassUtils.getUserClass(AopUtils.getTargetClass(target)).getName();
    }

    private void register(ContextView ctx, String className) {
        try {
            TimerLogger logger = timerLogger.getIfAvailable();
            if (logger == null) {
                return;
            }
            String requestId = ctx == null ? null
                    : ctx.getOrDefault(TimerLogger.CONTEXT_KEY_REQUEST_ID, null);
            logger.registerClassName(requestId, className);
        } catch (RuntimeException ignored) {
            // El registro de trazas nunca debe romper la ejecucion del negocio
        }
    }
}

