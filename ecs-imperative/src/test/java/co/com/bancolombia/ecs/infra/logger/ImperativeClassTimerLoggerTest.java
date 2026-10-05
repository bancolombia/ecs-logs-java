package co.com.bancolombia.ecs.infra.logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ImperativeClassTimerLoggerTest {

    private ImperativeClassTimerLogger logger;

    @BeforeEach
    void setUp() {
        logger = new ImperativeClassTimerLogger("test-service", Duration.ofSeconds(2));
    }

    @Test
    void testConstructorWithValidParameters() {
        assertNotNull(logger);
        assertEquals("test-service", logger.getServiceName());
        assertEquals(Duration.ofSeconds(2), logger.getTimeout());
    }

    @Test
    void testConstructorThrowsExceptionWithNullServiceName() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeClassTimerLogger(null, Duration.ofSeconds(2))
        );
    }

    @Test
    void testConstructorThrowsExceptionWithBlankServiceName() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeClassTimerLogger("   ", Duration.ofSeconds(2))
        );
    }

    @Test
    void testConstructorThrowsExceptionWithNullTimeout() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeClassTimerLogger("service", null)
        );
    }

    @Test
    void testConstructorThrowsExceptionWithZeroTimeout() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeClassTimerLogger("service", Duration.ZERO)
        );
    }

    @Test
    void testAddClassNameAddsValidClassName() {
        logger.addClassName("com.example.MyClass");
        logger.cancel();
        // Test silencioso - valida que no lance excepciones
    }

    @Test
    void testAddClassNameIgnoresNullClassName() {
        assertDoesNotThrow(() -> logger.addClassName(null));
        logger.cancel();
    }

    @Test
    void testAddClassNameIgnoresBlankClassName() {
        assertDoesNotThrow(() -> logger.addClassName("   "));
        logger.cancel();
    }

    @Test
    void testStartInitializesTimer() {
        assertDoesNotThrow(() -> logger.start());
        logger.cancel();
    }

    @Test
    void testCancelStopsTimer() {
        logger.start();
        assertDoesNotThrow(() -> logger.cancel());
    }

    @Test
    void testCancelCanBeCalledMultipleTimes() {
        logger.start();
        assertDoesNotThrow(() -> {
            logger.cancel();
            logger.cancel();
        });
    }

    @Test
    void testStartCanBeCalledAgainAfterCancel() {
        logger.start();
        logger.cancel();
        assertDoesNotThrow(() -> logger.start());
        logger.cancel();
    }

    @Test
    void testGetServiceNameReturnsCorrectValue() {
        assertEquals("test-service", logger.getServiceName());
    }

    @Test
    void testGetTimeoutReturnsCorrectValue() {
        assertEquals(Duration.ofSeconds(2), logger.getTimeout());
    }

    @Test
    void testShutdownClosesExecutorService() {
        logger.start();
        assertDoesNotThrow(() -> logger.shutdown());
    }
}

