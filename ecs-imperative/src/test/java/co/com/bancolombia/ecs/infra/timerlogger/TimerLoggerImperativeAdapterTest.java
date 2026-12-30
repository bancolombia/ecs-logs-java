package co.com.bancolombia.ecs.infra.timerlogger;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TimerLoggerImperativeAdapterTest {

    @Test
    void startAddCancelShutdownLifecycle() {
        var adapter = new TimerLoggerImperativeAdapter("svc", Duration.ofSeconds(2), 4);
        assertEquals("svc", adapter.getServiceName());
        assertDoesNotThrow(() -> {
            adapter.start("r1");
            adapter.addMethod("r1", "a.B", "run");
            adapter.cancel("r1");
            adapter.start("r2");
            adapter.shutdown();
        });
    }
}

