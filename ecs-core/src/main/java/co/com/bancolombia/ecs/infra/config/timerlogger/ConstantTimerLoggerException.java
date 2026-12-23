package co.com.bancolombia.ecs.infra.config.timerlogger;

import co.com.bancolombia.ecs.infra.shared.exceptions.ExceptionCode;
import co.com.bancolombia.ecs.infra.shared.printlogs.LogLevelError;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Catálogo de códigos del feature TimerLogger.
 * <ul>
 *   <li>ECS-TL-0xx: validación del dominio de valores (ValidationException, detiene el arranque).</li>
 *   <li>ECS-TL-1xx: fallas en tiempo de ejecución (FeatureException / PrintLog, no detienen el flujo).</li>
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum ConstantTimerLoggerException implements ExceptionCode {

    INVALID_ENABLE_VALUE("ECS-TL-001", LogLevelError.CRITICAL,
            "Valor no admitido para '%s': '%s'. Valores permitidos: true | false"),
    INVALID_TIMEOUT_FORMAT("ECS-TL-002", LogLevelError.CRITICAL,
            "Formato no admitido para '%s': '%s'. Ejemplos válidos: 500ms, 10s, 1m"),
    TIMEOUT_OUT_OF_RANGE("ECS-TL-003", LogLevelError.CRITICAL,
            "Valor fuera de rango para '%s': '%s'. Rango permitido: [%s - %s]"),
    MISSING_SERVICE_NAME("ECS-TL-004", LogLevelError.CRITICAL,
            "El feature TimerLogger requiere la propiedad '%s' cuando está habilitado"),
    INVALID_AOP_ENABLE_VALUE("ECS-TL-005", LogLevelError.CRITICAL,
            "Valor no admitido para '%s': '%s'. Valores permitidos: true | false"),
    INVALID_AOP_BASE_PACKAGE("ECS-TL-006", LogLevelError.CRITICAL,
            "Valor no admitido para '%s': '%s'. Debe ser un paquete Java válido (ej: co.com.bancolombia)"),
    AOP_BASE_PACKAGE_NOT_ALLOWED("ECS-TL-007", LogLevelError.CRITICAL,
            "Valor no admitido para '%s': '%s'. No se permite interceptar el paquete de la librería '%s'"),
    INVALID_DEPTH("ECS-TL-008", LogLevelError.CRITICAL,
            "Valor no admitido para '%s': '%s'. Debe ser un entero entre 1 y 9999, o 0000 para registrar hasta el final de la petición"),
    INVALID_CLASS_NAME("ECS-TL-009", LogLevelError.ERROR,
            "El nombre de la clase no puede ser nulo o vacío (requestId: %s)"),

    TIMER_EXECUTION_ERROR("ECS-TL-101", LogLevelError.ERROR,
            "Error en el timer para requestId: %s"),
    NO_CLASSES_REGISTERED("ECS-TL-102", LogLevelError.WARNING,
            "No hay clases registradas al vencer el timeout para requestId: %s");

    public static final String FEATURE = "TimerLogger";

    private final String code;
    private final LogLevelError level;
    private final String messageTemplate;

    @Override
    public String getFeature() {
        return FEATURE;
    }
}

