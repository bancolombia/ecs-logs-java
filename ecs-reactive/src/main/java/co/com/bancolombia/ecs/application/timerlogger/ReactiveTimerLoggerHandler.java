package co.com.bancolombia.ecs.application.timerlogger;

import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Alternativa manual a AOP para registrar ejecuciones en el TimerLogger.
 * <p>Uso en la aplicación consumidora: activar {@code ecs_java_enable_timer_logger: true}
 * (sin {@code ecs_java_enable_timer_logger_aop}), inyectar este bean y envolver los flujos:</p>
 * <pre>
 * return handler.trace(SearchClientUseCase.class, "execute", repository.find(id));
 * </pre>
 * <p>El requestId lo aporta el WebFilter vía Reactor Context. Los errores del registro
 * se imprimen con PrintLog dentro de {@link TimerLogger} y nunca interrumpen el flujo.</p>
 */
@RequiredArgsConstructor
public class ReactiveTimerLoggerHandler {

    private final TimerLogger timerLogger;

    /** Registra Clase.metodo al suscribirse y continúa con el mismo Mono. */
    public <T> Mono<T> trace(Class<?> clazz, String methodName, Mono<T> source) {
        return register(clazz, methodName).then(source);
    }

    /** Registra Clase.metodo al suscribirse y continúa con el mismo Flux. */
    public <T> Flux<T> trace(Class<?> clazz, String methodName, Flux<T> source) {
        return register(clazz, methodName).thenMany(source);
    }

    private Mono<Void> register(Class<?> clazz, String methodName) {
        return Mono.deferContextual(ctx -> Mono.fromRunnable(() -> timerLogger.registerMethod(
                ctx.getOrDefault(TimerLogger.CONTEXT_KEY_REQUEST_ID, null), clazz.getName(), methodName)));
    }
}

