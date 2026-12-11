package co.com.bancolombia.ecs.infra.config.timerlogger;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Constantes de excepciones asociadas a la validación del dominio de valores
 * de los parámetros de configuración del feature TimerLogger.
 */
@Getter
@RequiredArgsConstructor
public enum ConstantTimerLoggerException {

    INVALID_ENABLE_VALUE("ECS-TL-001",
            "Valor no admitido para '%s': '%s'. Valores permitidos: true | false"),
    INVALID_TIMEOUT_FORMAT("ECS-TL-002",
            "Formato no admitido para '%s': '%s'. Ejemplos válidos: 500ms, 10s, 1m"),
    TIMEOUT_OUT_OF_RANGE("ECS-TL-003",
            "Valor fuera de rango para '%s': '%s'. Rango permitido: [%s - %s]"),
    MISSING_SERVICE_NAME("ECS-TL-004",
            "El feature TimerLogger requiere la propiedad '%s' cuando está habilitado"),
    INVALID_AOP_ENABLE_VALUE("ECS-TL-005",
            "Valor no admitido para '%s': '%s'. Valores permitidos: true | false"),
    INVALID_AOP_BASE_PACKAGE("ECS-TL-006",
            "Valor no admitido para '%s': '%s'. Debe ser un paquete Java válido (ej: co.com.bancolombia)"),
    AOP_BASE_PACKAGE_NOT_ALLOWED("ECS-TL-007",
            "Valor no admitido para '%s': '%s'. No se permite interceptar el paquete de la librería '%s'");

    private final String code;
    private final String messageTemplate;

    public String format(Object... args) {
        return "[" + code + "] " + String.format(messageTemplate, args);
    }
}

