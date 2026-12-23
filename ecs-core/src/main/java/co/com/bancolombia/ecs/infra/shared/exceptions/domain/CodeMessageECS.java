package co.com.bancolombia.ecs.infra.shared.exceptions.domain;

import lombok.experimental.UtilityClass;

@UtilityClass
public class CodeMessageECS {
    public static final String UNEXPECTED_ERROR = "Error inesperado en la librería:";
    public static final String INVALID_CONFIGURATION = "Configuración inválida en la librería ECS";
    public static final String LOG_BUILD_ERROR = "No fue posible construir el log ECS";
}
