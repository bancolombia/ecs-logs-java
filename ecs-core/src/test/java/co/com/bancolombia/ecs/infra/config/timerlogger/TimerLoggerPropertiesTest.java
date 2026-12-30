package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.infra.shared.exceptions.ConstantLibraryException;
import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TimerLoggerPropertiesTest {

    @Test
    void aopDisabledByDefault() {
        var props = new TimerLoggerProperties();
        assertFalse(props.isAopEnabled());
        assertEquals("co.com.bancolombia", props.getAopBasePackage());
    }

    @Test
    void invalidAopEnableThrowsKnownCode() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaEnableTimerLoggerAop("si");
        var ex = assertThrows(ValidationException.class, props::afterPropertiesSet);
        assertEquals("ECS-TL-005", ex.getCode());
    }

    @Test
    void invalidAopBasePackageThrowsKnownCode() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaEnableTimerLoggerAop("true");
        props.setEcsJavaTimerLoggerAopBasePackage("co.com..1bad");
        var ex = assertThrows(ValidationException.class, props::afterPropertiesSet);
        assertEquals("ECS-TL-006", ex.getCode());
    }

    @Test
    void libraryPackageNotAllowed() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaEnableTimerLoggerAop("true");
        props.setEcsJavaTimerLoggerAopBasePackage("co.com.bancolombia.ecs.infra");
        var ex = assertThrows(ValidationException.class, props::afterPropertiesSet);
        assertEquals("ECS-TL-007", ex.getCode());
    }

    @Test
    void disabledByDefault() {
        var props = new TimerLoggerProperties();
        assertDoesNotThrow(props::afterPropertiesSet);
        assertFalse(props.isEnabled());
        assertEquals(Duration.ofSeconds(10), props.getTimeout());
    }

    @Test
    void parsesValidValues() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaEnableTimerLogger("TRUE");
        props.setEcsJavaTimerLoggerTimeout("500ms");
        assertTrue(props.isEnabled());
        assertEquals(Duration.ofMillis(500), props.getTimeout());
    }

    @Test
    void invalidEnableValueThrowsKnownCode() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaEnableTimerLogger("yes");
        var ex = assertThrows(ValidationException.class, props::afterPropertiesSet);
        assertEquals(ConstantLibraryException.INVALID_ENABLE_VALUE.getCode(), ex.getCode());
    }

    @Test
    void invalidTimeoutFormatThrowsKnownCode() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaTimerLoggerTimeout("diez");
        var ex = assertThrows(ValidationException.class, props::afterPropertiesSet);
        assertEquals("ECS-TL-002", ex.getCode());
    }

    @Test
    void timeoutOutOfRangeThrowsKnownCode() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaTimerLoggerTimeout("10m");
        var ex = assertThrows(ValidationException.class, props::afterPropertiesSet);
        assertEquals("ECS-TL-003", ex.getCode());
    }

    @Test
    void missingServiceNameWhenEnabledThrowsKnownCode() {
        var props = new TimerLoggerProperties();
        props.setEcsJavaEnableTimerLogger("true");
        var ex = assertThrows(ValidationException.class, () -> props.validateServiceName(" "));
        assertEquals("ECS-TL-004", ex.getCode());
    }
}

