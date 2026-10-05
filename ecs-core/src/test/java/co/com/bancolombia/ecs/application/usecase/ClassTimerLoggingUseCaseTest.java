package co.com.bancolombia.ecs.application.usecase;

import co.com.bancolombia.ecs.domain.service.ClassTimerLoggerPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassTimerLoggingUseCaseTest {

    @Mock
    private ClassTimerLoggerPort classTimerLoggerPort;

    private ClassTimerLoggingUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ClassTimerLoggingUseCase(classTimerLoggerPort);
    }

    @Test
    void testInitializeTimerCallsStartOnPort() {
        assertDoesNotThrow(() -> useCase.initializeTimer());
        verify(classTimerLoggerPort).start();
    }

    @Test
    void testRegisterClassNameCallsAddClassNameOnPort() {
        String className = "com.example.MyClass";
        assertDoesNotThrow(() -> useCase.registerClassName(className));
        verify(classTimerLoggerPort).addClassName(className);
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
        assertDoesNotThrow(() -> useCase.cancelTimer());
        verify(classTimerLoggerPort).cancel();
    }

    @Test
    void testGetServiceNameReturnsServiceNameFromPort() {
        String expectedServiceName = "test-service";
        when(classTimerLoggerPort.getServiceName()).thenReturn(expectedServiceName);

        String result = useCase.getServiceName();

        verify(classTimerLoggerPort).getServiceName();
        assert expectedServiceName.equals(result);
    }
}

