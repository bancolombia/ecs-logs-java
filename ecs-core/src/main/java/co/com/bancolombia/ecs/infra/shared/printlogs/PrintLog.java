package co.com.bancolombia.ecs.infra.shared.printlogs;

import co.com.bancolombia.ecs.infra.shared.exceptions.ExceptionCode;
import co.com.bancolombia.ecs.infra.shared.exceptions.LibraryException;
import lombok.experimental.UtilityClass;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


@UtilityClass
public class PrintLog {

    private static final Logger LOG = LogManager.getLogger("co.com.bancolombia.ecs");

    public static void print(ExceptionCode code, Object... args) {
        write(code.getLevel(), code.format(args), null);
    }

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

