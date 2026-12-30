package co.com.bancolombia.ecs.infra.timerlogger.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@RequiredArgsConstructor
public class TimerLoggerRegister {

    private static final char PACKAGE_SEPARATOR = '.';
    private static final char NESTED_SEPARATOR = '$';

    private final String className;
    private final String methodName;
    private final long timestamp;

    public static TimerLoggerRegister of(String className, String methodName, long timestamp) {
        return new TimerLoggerRegister(simpleName(className), methodName, timestamp);
    }

    public String toTraceValue() {
        return methodName == null || methodName.isBlank() ? className : className + PACKAGE_SEPARATOR + methodName;
    }

    public boolean isSameExecution(String otherClassName, String otherMethodName) {
        return className.equals(simpleName(otherClassName))
                && java.util.Objects.equals(methodName, otherMethodName);
    }

    private static String simpleName(String fullName) {
        String value = fullName.trim();
        int index = Math.max(value.lastIndexOf(PACKAGE_SEPARATOR), value.lastIndexOf(NESTED_SEPARATOR));
        return index >= 0 ? value.substring(index + 1) : value;
    }
}

