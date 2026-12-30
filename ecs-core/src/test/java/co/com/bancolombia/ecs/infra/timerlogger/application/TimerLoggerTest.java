package co.com.bancolombia.ecs.infra.timerlogger.application;

import co.com.bancolombia.ecs.infra.timerlogger.domain.TimerLoggerGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
        timerLogger.registerMethod("r1", "a.B", "run");
        timerLogger.registerClassName(" ", "a.C");
        timerLogger.cancelTimer("r1");
        verify(gateway).start("r1");
        verify(gateway).addMethod("r1", "a.B", "run");
        verify(gateway).addMethod(null, "a.C", null);
        verify(gateway).cancel("r1");
    }

    @Test
    void blankClassNameIsPrintedAndNotPropagated() {
        assertDoesNotThrow(() -> timerLogger.registerMethod("r1", " ", "run"));
        verifyNoInteractions(gateway);
    }

    @Test
    void gatewayErrorsArePrintedAndNotPropagated() {
        doThrow(new IllegalStateException("boom")).when(gateway).start(any());
        assertDoesNotThrow(() -> timerLogger.initializeTimer("r1"));
    }

    @Test
    void returnsServiceName() {
        when(gateway.getServiceName()).thenReturn("svc");
        assertEquals("svc", timerLogger.getServiceName());
    }
}
