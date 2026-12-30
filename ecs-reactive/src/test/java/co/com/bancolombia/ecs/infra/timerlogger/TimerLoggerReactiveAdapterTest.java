package co.com.bancolombia.ecs.infra.timerlogger;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TimerLoggerReactiveAdapterTest {

    @Test
    void startAddCancelLifecycle() {
        var adapter = new TimerLoggerReactiveAdapter("svc", Duration.ofSeconds(2), 4);
        assertEquals("svc", adapter.getServiceName());
        assertDoesNotThrow(() -> {
            adapter.start("r1");
            adapter.addMethod("r1", "a.B", "run");
            adapter.addMethod(null, "a.C", "run");
            adapter.cancel("r1");
            adapter.cancel("r1");
        });
    }
}

