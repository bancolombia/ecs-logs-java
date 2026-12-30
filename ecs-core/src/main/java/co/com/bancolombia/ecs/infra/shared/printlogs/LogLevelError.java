package co.com.bancolombia.ecs.infra.shared.printlogs;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Nivel con el que se imprime un log interno de la librería ECS.
 */
@Getter
@RequiredArgsConstructor
public enum LogLevelError {
    INFO("INFO"),
    WARNING("WARNING"),
    ERROR("ERROR"),
    CRITICAL("CRITICAL");

    private final String value;
}

