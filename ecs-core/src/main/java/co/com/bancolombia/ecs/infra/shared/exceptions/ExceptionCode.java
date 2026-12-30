package co.com.bancolombia.ecs.infra.shared.exceptions;

import co.com.bancolombia.ecs.infra.shared.printlogs.LogLevelError;


public interface ExceptionCode {

    String getCode();

    String getFeature();

    LogLevelError getLevel();

    String getMessageTemplate();

    default String format(Object... args) {
        return "[" + getCode() + "] [" + getFeature() + "] " + String.format(getMessageTemplate(), args);
    }
}

