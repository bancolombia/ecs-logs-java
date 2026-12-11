package co.com.bancolombia.ecs.infra.timerlogger;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TimerLoggerReactiveAdapterTest {

    @Test
    void validatesConstructorArguments() {
        assertThrows(IllegalArgumentException.class, () -> new TimerLoggerReactiveAdapter(" ", Duration.ofSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> new TimerLoggerReactiveAdapter("svc", Duration.ZERO));
    }

    @Test
    void startAddCancelLifecycle() {
        var adapter = new TimerLoggerReactiveAdapter("svc", Duration.ofSeconds(2));
        assertEquals("svc", adapter.getServiceName());
        assertEquals(Duration.ofSeconds(2), adapter.getTimeout());
        assertDoesNotThrow(() -> {
            adapter.start("r1");
            adapter.addClassName("a.B");
            adapter.addClassName(null);
            adapter.cancel("r1");
            adapter.cancel("r1");
            adapter.cancel(null);
        });
    }
}

