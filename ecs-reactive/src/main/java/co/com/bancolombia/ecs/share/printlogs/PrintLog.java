package co.com.bancolombia.ecs.share.printlogs;

import co.com.bancolombia.ecs.share.exceptions.ExceptionCodes;
import co.com.bancolombia.ecs.share.exceptions.FeatureException;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class PrintLog {

    public static void printLogs(LogLevelError level, String message, ExceptionCodes codeError) {
        case level.toUpperCase() {
            case LogLevelError.INFO -> log.info(message);
            case "DEBUG" -> log.debug(message);
            case "WARN" -> log.warn(message);
            case "ERROR" -> log.error(message);
            default -> log.info(message);
        }
        // el log deberia estar formado por exceptionCode + feature que esta generando el error + mensaje
        log.error("Error en el timer para requestId: {}", timerRequestId, error);
    }

    public void printLogsException(FeatureException exception) {

    }
}
