package co.com.bancolombia.ecs.application.timerlogger;

import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

/**
 * Handler reactivo del dominio TimerLogger: expone el caso de uso del core
 * como operaciones no bloqueantes para ser usadas dentro de pipelines Reactor.
 */
@RequiredArgsConstructor
public class ReactiveTimerLoggerHandler {

    private final TimerLogger timerLogger;

    /** Registra una clase en el timer activo y continúa el flujo con el mismo valor. */
    public <T> Mono<T> trace(Class<?> clazz, Mono<T> source) {
        return registerClassName(clazz.getName()).then(source);
    }

    public Mono<Void> registerClassName(String className) {
        return Mono.deferContextual(ctx -> Mono.fromRunnable(() -> timerLogger.registerClassName(
                ctx.getOrDefault(TimerLogger.CONTEXT_KEY_REQUEST_ID, null), className)));
    }

    public String getServiceName() {
        return timerLogger.getServiceName();
    }
}

