package co.com.bancolombia.ecs.infra.config.timerlogger;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Configuración del feature TimerLogger (nombramiento según manifiesto ECS).
 *
 * <pre>
 * adapter:
 *   ecs:
 *     logs:
 *       timer-logger:
 *         ecs_java_enable_timer_logger: false   # por defecto desactivado
 *         ecs_java_timer_logger_timeout: 10s    # rango [100ms - 5m]
 * </pre>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = TimerLoggerProperties.PREFIX)
public class TimerLoggerProperties implements InitializingBean {

    public static final String PREFIX = "adapter.ecs.logs.timer-logger";
    public static final String ENABLE_PROPERTY = PREFIX + ".ecs_java_enable_timer_logger";
    public static final String TIMEOUT_PROPERTY = PREFIX + ".ecs_java_timer_logger_timeout";
    public static final String SERVICE_NAME_PROPERTY = "spring.application.name";
    public static final Duration MIN_TIMEOUT = Duration.ofMillis(100);
    public static final Duration MAX_TIMEOUT = Duration.ofMinutes(5);

    public static final String AOP_ENABLE_PROPERTY = PREFIX + ".ecs_java_enable_timer_logger_aop";
    public static final String AOP_BASE_PACKAGE_PROPERTY = PREFIX + ".ecs_java_timer_logger_aop_base_package";
    public static final String DEFAULT_AOP_BASE_PACKAGE = "co.com.bancolombia";
    public static final String LIBRARY_PACKAGE = "co.com.bancolombia.ecs";

    public static final String DEPTH_PROPERTY = PREFIX + ".ecs_java_timer_logger_depth";
    public static final String DEFAULT_DEPTH = "4";
    /** Valor interno que representa "registrar hasta el final de la petición" (configurado como 0000). */
    public static final int UNLIMITED_DEPTH = 0;
    private static final Pattern DEPTH = Pattern.compile("^\\d{1,4}$");

    private static final Pattern SIMPLE_DURATION = Pattern.compile("^(\\d+)(ms|s|m)$");
    private static final Pattern JAVA_PACKAGE =
            Pattern.compile("^[a-zA-Z_$][\\w$]*(\\.[a-zA-Z_$][\\w$]*)*$");

    /** Se recibe como String para validar el dominio y emitir un código conocido. */
    private String ecsJavaEnableTimerLogger = "false";
    private String ecsJavaTimerLoggerTimeout = "10s";
    /** Registro automático de clases vía AOP (por defecto desactivado). */
    private String ecsJavaEnableTimerLoggerAop = "false";
    /** Paquete raíz de las clases de la aplicación que se interceptan. */
    private String ecsJavaTimerLoggerAopBasePackage = DEFAULT_AOP_BASE_PACKAGE;
    /** Registros máximos por petición. Por defecto 4; 0000 = hasta el final de la petición. */
    private String ecsJavaTimerLoggerDepth = DEFAULT_DEPTH;

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    public void validate() {
        isEnabled();
        getDepth();
        getTimeout();
        if (isAopEnabled()) {
            getAopBasePackage();
        }
    }

    public boolean isEnabled() {
        return parseBoolean(ecsJavaEnableTimerLogger, ENABLE_PROPERTY,
                ConstantTimerLoggerException.INVALID_ENABLE_VALUE);
    }

    public boolean isAopEnabled() {
        return parseBoolean(ecsJavaEnableTimerLoggerAop, AOP_ENABLE_PROPERTY,
                ConstantTimerLoggerException.INVALID_AOP_ENABLE_VALUE);
    }

    /**
     * Profundidad de registro por petición. Si no se configura: 4.
     * {@code 0000} (o 0) devuelve {@link #UNLIMITED_DEPTH}: se registra hasta el final de la petición.
     */
    public int getDepth() {
        String value = ecsJavaTimerLoggerDepth == null || ecsJavaTimerLoggerDepth.isBlank()
                ? DEFAULT_DEPTH : ecsJavaTimerLoggerDepth.trim();
        if (!DEPTH.matcher(value).matches()) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.INVALID_DEPTH,
                    DEPTH_PROPERTY, ecsJavaTimerLoggerDepth);
        }
        return Integer.parseInt(value);
    }

    public String getAopBasePackage() {
        String value = ecsJavaTimerLoggerAopBasePackage == null ? "" : ecsJavaTimerLoggerAopBasePackage.trim();
        if (!JAVA_PACKAGE.matcher(value).matches()) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.INVALID_AOP_BASE_PACKAGE,
                    AOP_BASE_PACKAGE_PROPERTY, ecsJavaTimerLoggerAopBasePackage);
        }
        if (value.equals(LIBRARY_PACKAGE) || value.startsWith(LIBRARY_PACKAGE + ".")) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.AOP_BASE_PACKAGE_NOT_ALLOWED,
                    AOP_BASE_PACKAGE_PROPERTY, value, LIBRARY_PACKAGE);
        }
        return value;
    }

    private static boolean parseBoolean(String raw, String property, ConstantTimerLoggerException error) {
        String value = raw == null ? "false" : raw.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "true" -> true;
            case "false", "" -> false;
            default -> throw new TimerLoggerConfigException(error, property, raw);
        };
    }

    public Duration getTimeout() {
        Duration timeout = parseDuration(ecsJavaTimerLoggerTimeout);
        if (timeout.compareTo(MIN_TIMEOUT) < 0 || timeout.compareTo(MAX_TIMEOUT) > 0) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.TIMEOUT_OUT_OF_RANGE,
                    TIMEOUT_PROPERTY, ecsJavaTimerLoggerTimeout, MIN_TIMEOUT, MAX_TIMEOUT);
        }
        return timeout;
    }

    public void validateServiceName(String serviceName) {
        if (isEnabled() && (serviceName == null || serviceName.isBlank())) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.MISSING_SERVICE_NAME,
                    SERVICE_NAME_PROPERTY);
        }
    }

    private Duration parseDuration(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.INVALID_TIMEOUT_FORMAT,
                    TIMEOUT_PROPERTY, raw);
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        Matcher matcher = SIMPLE_DURATION.matcher(value);
        if (matcher.matches()) {
            long amount = Long.parseLong(matcher.group(1));
            return switch (matcher.group(2)) {
                case "ms" -> Duration.ofMillis(amount);
                case "s" -> Duration.ofSeconds(amount);
                default -> Duration.ofMinutes(amount);
            };
        }
        try {
            return Duration.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new TimerLoggerConfigException(ConstantTimerLoggerException.INVALID_TIMEOUT_FORMAT,
                    TIMEOUT_PROPERTY, raw);
        }
    }
}

