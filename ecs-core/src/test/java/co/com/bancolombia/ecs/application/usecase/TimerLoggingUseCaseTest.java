package co.com.bancolombia.ecs.application.usecase;

import co.com.bancolombia.ecs.infra.config.timerlogger.infra.TimerLoggerGateway;
import co.com.bancolombia.ecs.infra.config.timerlogger.domain.TimerLoggingUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimerLoggingUseCaseTest {

    @Mock
    private TimerLoggerGateway timerLoggerGateway;

    private TimerLoggingUseCase useCase;
    private String testRequestId;

    @BeforeEach
    void setUp() {
        useCase = new TimerLoggingUseCase(timerLoggerGateway);
        testRequestId = UUID.randomUUID().toString();
    }

    @Test
    void testInitializeTimerCallsStartOnPort() {
        assertDoesNotThrow(() -> useCase.initializeTimer(testRequestId));
        verify(timerLoggerGateway).start(testRequestId);
    }

    @Test
    void testRegisterClassNameCallsAddClassNameOnPort() {
        String className = "com.example.MyClass";
        assertDoesNotThrow(() -> useCase.registerClassName(className));
        verify(timerLoggerGateway).addClassName(className);
    }

    @Test
    void testRegisterClassNameThrowsExceptionWhenNullClassName() {
        assertThrows(IllegalArgumentException.class, () -> useCase.registerClassName(null));
    }

    @Test
    void testRegisterClassNameThrowsExceptionWhenBlankClassName() {
        assertThrows(IllegalArgumentException.class, () -> useCase.registerClassName("   "));
    }

    @Test
    void testCancelTimerCallsCancelOnPort() {
        assertDoesNotThrow(() -> useCase.cancelTimer(testRequestId));
        verify(timerLoggerGateway).cancel(testRequestId);
    }

    @Test
    void testGetServiceNameReturnsServiceNameFromPort() {
        String expectedServiceName = "test-service";
        when(timerLoggerGateway.getServiceName()).thenReturn(expectedServiceName);

        String result = useCase.getServiceName();

        verify(timerLoggerGateway).getServiceName();
        assertEquals(expectedServiceName, result);
    }
}

