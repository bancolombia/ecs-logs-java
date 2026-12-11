package co.com.bancolombia.ecs.infra.timerlogger;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TimerLoggerImperativeAdapterTest {

    @Test
    void validatesConstructorArguments() {
        assertThrows(IllegalArgumentException.class, () -> new TimerLoggerImperativeAdapter(null, Duration.ofSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> new TimerLoggerImperativeAdapter("svc", null));
    }

    @Test
    void startAddCancelShutdownLifecycle() {
        var adapter = new TimerLoggerImperativeAdapter("svc", Duration.ofSeconds(2));
        assertEquals("svc", adapter.getServiceName());
        assertEquals(Duration.ofSeconds(2), adapter.getTimeout());
        assertDoesNotThrow(() -> {
            adapter.start("r1");
            adapter.addClassName("a.B");
            adapter.cancel("r1");
            adapter.start("r2");
            adapter.shutdown();
        });
    }
}

