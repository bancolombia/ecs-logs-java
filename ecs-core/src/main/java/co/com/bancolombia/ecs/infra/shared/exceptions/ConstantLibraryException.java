package co.com.bancolombia.ecs.infra.shared.exceptions;

import co.com.bancolombia.ecs.infra.shared.exceptions.domain.CodeFeatures;
import co.com.bancolombia.ecs.infra.shared.exceptions.domain.CodeLogECS;
import co.com.bancolombia.ecs.infra.shared.exceptions.domain.CodeMessageECS;
import co.com.bancolombia.ecs.infra.shared.printlogs.LogLevelError;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConstantLibraryException implements ExceptionCode {

    UNEXPECTED_ERROR(CodeLogECS.LOGECS_000_001, LogLevelError.ERROR,
            CodeMessageECS.UNEXPECTED_ERROR + "%s", CodeFeatures.FEATURE_ECS_CORE),
    INVALID_CONFIGURATION(CodeLogECS.LOGECS_000_002, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_CONFIGURATION + "'%s': '%s'", CodeFeatures.FEATURE_ECS_CORE),
    LOG_BUILD_ERROR(CodeLogECS.LOGECS_000_003, LogLevelError.ERROR,
            CodeMessageECS.LOG_BUILD_ERROR + ": %s", CodeFeatures.FEATURE_ECS_CORE),

    INVALID_ENABLE_VALUE(CodeLogECS.LOGECS_001_001, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_BOOLEAN_VALUE, CodeFeatures.FEATURE_TIMER_LOGGER),
    INVALID_TIMEOUT_FORMAT(CodeLogECS.LOGECS_001_002, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_TIMEOUT_FORMAT, CodeFeatures.FEATURE_TIMER_LOGGER),
    TIMEOUT_OUT_OF_RANGE(CodeLogECS.LOGECS_001_003, LogLevelError.CRITICAL,
            CodeMessageECS.TIMEOUT_OUT_OF_RANGE, CodeFeatures.FEATURE_TIMER_LOGGER),
    MISSING_SERVICE_NAME(CodeLogECS.LOGECS_001_004, LogLevelError.CRITICAL,
            CodeMessageECS.MISSING_SERVICE_NAME, CodeFeatures.FEATURE_TIMER_LOGGER),
    INVALID_AOP_ENABLE_VALUE(CodeLogECS.LOGECS_001_005, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_BOOLEAN_VALUE, CodeFeatures.FEATURE_TIMER_LOGGER),
    INVALID_AOP_BASE_PACKAGE(CodeLogECS.LOGECS_001_006, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_AOP_BASE_PACKAGE, CodeFeatures.FEATURE_TIMER_LOGGER),
    AOP_BASE_PACKAGE_NOT_ALLOWED(CodeLogECS.LOGECS_001_007, LogLevelError.CRITICAL,
            CodeMessageECS.AOP_BASE_PACKAGE_NOT_ALLOWED, CodeFeatures.FEATURE_TIMER_LOGGER),
    INVALID_DEPTH(CodeLogECS.LOGECS_001_008, LogLevelError.CRITICAL,
            CodeMessageECS.INVALID_DEPTH, CodeFeatures.FEATURE_TIMER_LOGGER),
    INVALID_CLASS_NAME(CodeLogECS.LOGECS_001_009, LogLevelError.ERROR,
            CodeMessageECS.INVALID_CLASS_NAME, CodeFeatures.FEATURE_TIMER_LOGGER),
    MISSING_REQUEST_ID(CodeLogECS.LOGECS_001_010, LogLevelError.WARNING,
            CodeMessageECS.MISSING_REQUEST_ID, CodeFeatures.FEATURE_TIMER_LOGGER),

    TIMER_EXECUTION_ERROR(CodeLogECS.LOGECS_002_001, LogLevelError.ERROR,
            CodeMessageECS.TIMER_EXECUTION_ERROR, CodeFeatures.FEATURE_TIMER_LOGGER),
    NO_CLASSES_REGISTERED(CodeLogECS.LOGECS_003_001, LogLevelError.WARNING,
            CodeMessageECS.NO_CLASSES_REGISTERED, CodeFeatures.FEATURE_TIMER_LOGGER);


    private final String code;
    private final LogLevelError level;
    private final String messageTemplate;
    private final String feature;

}

