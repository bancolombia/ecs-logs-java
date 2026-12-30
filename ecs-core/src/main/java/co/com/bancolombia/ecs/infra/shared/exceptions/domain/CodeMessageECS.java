package co.com.bancolombia.ecs.infra.shared.exceptions.domain;

import lombok.experimental.UtilityClass;

@UtilityClass
public class CodeMessageECS {
    public static final String UNEXPECTED_ERROR = "Error inesperado en la librería:";
    public static final String INVALID_CONFIGURATION = "Configuración inválida en la librería ECS";
    public static final String LOG_BUILD_ERROR = "No fue posible construir el log ECS";

    public static final String INVALID_BOOLEAN_VALUE =
            "Valor no admitido para '%s': '%s'. Valores permitidos: true | false";
    public static final String INVALID_TIMEOUT_FORMAT =
            "Formato no admitido para '%s': '%s'. Ejemplos válidos: 500ms, 10s, 1m";
    public static final String TIMEOUT_OUT_OF_RANGE =
            "Valor fuera de rango para '%s': '%s'. Rango permitido: [%s - %s]";
    public static final String MISSING_SERVICE_NAME =
            "El feature TimerLogger requiere la propiedad '%s' cuando está habilitado";
    public static final String INVALID_AOP_BASE_PACKAGE =
            "Valor no admitido para '%s': '%s'. Debe ser un paquete Java válido (ej: co.com.bancolombia)";
    public static final String AOP_BASE_PACKAGE_NOT_ALLOWED =
            "Valor no admitido para '%s': '%s'. No se permite interceptar el paquete de la librería '%s'";
    public static final String INVALID_DEPTH =
            "Valor no admitido para '%s': '%s'. Debe ser un entero entre 1 y 9999, o 0000 para registrar hasta el final de la petición";
    public static final String INVALID_CLASS_NAME =
            "El nombre de la clase no puede ser nulo o vacío (requestId: %s)";
    public static final String MISSING_REQUEST_ID =
            "El requestId no puede ser nulo o vacío para utilizar la característica TimerLogger; "
                    + "verifique que la petición pase por el WebFilter de la librería";
    public static final String TIMER_EXECUTION_ERROR =
            "Error en el timer para requestId: %s";
    public static final String NO_CLASSES_REGISTERED =
            "No hay clases registradas al vencer el timeout para requestId: %s";
}
