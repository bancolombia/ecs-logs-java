package co.com.bancolombia.ecs.infra.shared.printlogs;

import co.com.bancolombia.ecs.infra.shared.exceptions.ExceptionCode;
import co.com.bancolombia.ecs.infra.shared.exceptions.LibraryException;
import lombok.experimental.UtilityClass;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Punto único para imprimir los logs internos de la librería que NO interrumpen el flujo.
 * Formato: {@code [CODIGO] [CARACTERISTICA] mensaje}.
 */
@UtilityClass
public class PrintLog {

    private static final Logger LOG = LogManager.getLogger("co.com.bancolombia.ecs");

    /** Imprime un evento catalogado sin excepción asociada. */
    public static void print(ExceptionCode code, Object... args) {
        write(code.getLevel(), code.format(args), null);
    }

    /** Imprime una excepción de la librería sin propagarla. */
    public static void printException(LibraryException exception) {
        write(exception.getLevel(), exception.getMessage(), exception.getCause());
    }

    private static void write(LogLevelError level, String message, Throwable cause) {
        switch (level) {
            case INFO -> LOG.info(message, cause);
            case WARNING -> LOG.warn(message, cause);
            case CRITICAL -> LOG.fatal(message, cause);
            default -> LOG.error(message, cause);
        }
    }
}

