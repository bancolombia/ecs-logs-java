package co.com.bancolombia.ecs.infra.timerlogger.application;

import co.com.bancolombia.ecs.infra.config.timerlogger.ConstantTimerLoggerException;
import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;
import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimerLoggerTest {

    @Mock
    private TimerLoggerGateway gateway;

    @InjectMocks
    private TimerLogger timerLogger;

    @Test
    void delegatesToGateway() {
        timerLogger.initializeTimer("r1");
        timerLogger.registerClassName("a.B");
        timerLogger.cancelTimer("r1");
        verify(gateway).start("r1");
        verify(gateway).addClassName("a.B");
        verify(gateway).cancel("r1");
    }

    @Test
    void rejectsBlankClassName() {
        assertThrows(IllegalArgumentException.class, () -> timerLogger.registerClassName(" "));
    }

    @Test
    void returnsServiceName() {
        when(gateway.getServiceName()).thenReturn("svc");
        assertEquals("svc", timerLogger.getServiceName());
    }
}

