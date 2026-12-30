package co.com.bancolombia.ecs.application.timerlogger;

import co.com.bancolombia.ecs.infra.timerlogger.application.TimerLogger;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
public class ReactiveTimerLoggerHandler {

    private final TimerLogger timerLogger;

    public <T> Mono<T> trace(Class<?> clazz, String methodName, Mono<T> source) {
        return register(clazz, methodName).then(source);
    }

    public <T> Flux<T> trace(Class<?> clazz, String methodName, Flux<T> source) {
        return register(clazz, methodName).thenMany(source);
    }

    private Mono<Void> register(Class<?> clazz, String methodName) {
        return Mono.deferContextual(ctx -> Mono.fromRunnable(() -> timerLogger.registerMethod(
                ctx.getOrDefault(TimerLogger.CONTEXT_KEY_REQUEST_ID, null), clazz.getName(), methodName)));
    }
}

