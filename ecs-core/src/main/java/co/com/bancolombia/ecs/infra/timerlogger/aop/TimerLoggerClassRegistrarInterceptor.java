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

        String methodName = invocation.getMethod().getName();
        Class<?> returnType = invocation.getMethod().getReturnType();
        if (Mono.class.isAssignableFrom(returnType)) {
            Mono<?> source = (Mono<?>) invocation.proceed();
            return source == null ? null : Mono.deferContextual(ctx -> {
                register(ctx, className, methodName);
                return source;
            });
        }
        if (Flux.class.isAssignableFrom(returnType)) {
            Flux<?> source = (Flux<?>) invocation.proceed();
            return source == null ? null : Flux.deferContextual(ctx -> {
                register(ctx, className, methodName);
                return source;
            });
        }

        register(null, className, methodName);
        return invocation.proceed();
    }

    private String resolveClassName(MethodInvocation invocation) {
        Object target = invocation.getThis();
        if (target == null) {
            return null;
        }
        return ClassUtils.getUserClass(AopUtils.getTargetClass(target)).getName();
    }

    private void register(ContextView ctx, String className, String methodName) {
        TimerLogger logger = timerLogger.getIfAvailable();
        if (logger == null) {
            return;
        }
        String requestId = ctx == null ? null
                : ctx.getOrDefault(TimerLogger.CONTEXT_KEY_REQUEST_ID, null);
        logger.registerMethod(requestId, className, methodName);
    }
}
