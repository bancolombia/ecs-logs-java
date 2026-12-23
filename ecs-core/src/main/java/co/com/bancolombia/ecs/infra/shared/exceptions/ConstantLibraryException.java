package co.com.bancolombia.ecs.infra.shared.exceptions;

import co.com.bancolombia.ecs.infra.shared.exceptions.domain.CodeLogECS;
import co.com.bancolombia.ecs.infra.shared.exceptions.domain.CodeMessageECS;
import co.com.bancolombia.ecs.infra.shared.printlogs.LogLevelError;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Códigos transversales de la librería ECS (no asociados a una característica específica).
 */
@Getter
@RequiredArgsConstructor
public enum ConstantLibraryException implements ExceptionCode {

    UNEXPECTED_ERROR(CodeLogECS.LOGECS_000_001, LogLevelError.ERROR,
            CodeMessageECS.UNEXPECTED_ERROR+"%s"),
    INVALID_CONFIGURATION(CodeLogECS.LOGECS_000_002, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_CONFIGURATION+"'%s': '%s'"),
    LOG_BUILD_ERROR(CodeLogECS.LOGECS_000_003, LogLevelError.ERROR,
            CodeMessageECS.LOG_BUILD_ERROR+": %s");

    public static final String FEATURE = "ECS-CORE";

    private final String code;
    private final LogLevelError level;
    private final String messageTemplate;

    @Override
    public String getFeature() {
        return FEATURE;
    }
}

