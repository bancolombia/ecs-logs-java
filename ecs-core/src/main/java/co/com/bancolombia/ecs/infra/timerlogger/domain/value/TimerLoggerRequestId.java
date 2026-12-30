package co.com.bancolombia.ecs.infra.timerlogger.domain.value;

import co.com.bancolombia.ecs.infra.shared.exceptions.ConstantLibraryException;
import co.com.bancolombia.ecs.infra.shared.exceptions.ValidationException;


public final class TimerLoggerRequestId {

    private final String value;

    private TimerLoggerRequestId(String value) {
        this.value = value;
    }

    public static TimerLoggerRequestId of(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(ConstantLibraryException.MISSING_REQUEST_ID);
        }
        return new TimerLoggerRequestId(value);
    }

    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}
