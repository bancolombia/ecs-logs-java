package co.com.bancolombia.ecs.infra.logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ImperativeClassTimerLoggerTest {

    private ImperativeTimerLogger logger;
    private String testRequestId;

    @BeforeEach
    void setUp() {
        logger = new ImperativeTimerLogger("test-service", Duration.ofSeconds(2));
        testRequestId = UUID.randomUUID().toString();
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
            () -> new ImperativeTimerLogger(null, Duration.ofSeconds(2))
        );
    }

    @Test
    void testConstructorThrowsExceptionWithBlankServiceName() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeTimerLogger("   ", Duration.ofSeconds(2))
        );
    }

    @Test
    void testConstructorThrowsExceptionWithNullTimeout() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeTimerLogger("service", null)
        );
    }

    @Test
    void testConstructorThrowsExceptionWithZeroTimeout() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ImperativeTimerLogger("service", Duration.ZERO)
        );
    }

    @Test
    void testAddClassNameAddsValidClassName() {
        logger.addClassName("com.example.MyClass");
        logger.cancel(testRequestId);
        // Test silencioso - valida que no lance excepciones
    }

    @Test
    void testAddClassNameIgnoresNullClassName() {
        assertDoesNotThrow(() -> logger.addClassName(null));
        logger.cancel(testRequestId);
    }

    @Test
    void testAddClassNameIgnoresBlankClassName() {
        assertDoesNotThrow(() -> logger.addClassName("   "));
        logger.cancel(testRequestId);
    }

    @Test
    void testStartInitializesTimer() {
        assertDoesNotThrow(() -> logger.start(testRequestId));
        logger.cancel(testRequestId);
    }

    @Test
    void testCancelStopsTimer() {
        logger.start(testRequestId);
        assertDoesNotThrow(() -> logger.cancel(testRequestId));
    }

    @Test
    void testCancelCanBeCalledMultipleTimes() {
        logger.start(testRequestId);
        assertDoesNotThrow(() -> {
            logger.cancel(testRequestId);
            logger.cancel(testRequestId);
        });
    }

    @Test
    void testStartCanBeCalledAgainAfterCancel() {
        String requestId1 = UUID.randomUUID().toString();
        logger.start(requestId1);
        logger.cancel(requestId1);
        String requestId2 = UUID.randomUUID().toString();
        assertDoesNotThrow(() -> logger.start(requestId2));
        logger.cancel(requestId2);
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
        logger.start(testRequestId);
        assertDoesNotThrow(() -> logger.shutdown());
    }
}

