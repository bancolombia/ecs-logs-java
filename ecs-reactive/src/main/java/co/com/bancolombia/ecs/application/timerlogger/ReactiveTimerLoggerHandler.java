package co.com.bancolombia.ecs.application.timerlogger;

import co.com.bancolombia.ecs.domain.timerlogger.TimerLoggerGateway;
import lombok.extern.log4j.Log4j2;


/**
 */
@Log4j2
public class ReactiveTimerLoggerHandler {

    private final TimerLoggerGateway timerLoggerGateway;

    public ReactiveTimerLoggerHandler(TimerLoggerGateway timerLoggerGateway) {
        this.timerLoggerGateway = timerLoggerGateway;
    }
}

