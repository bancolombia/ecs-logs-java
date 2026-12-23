# Wiki - Gestión de excepciones y logs internos (ECS Java)

## Jerarquía

```
RuntimeException
 └── LibraryException (abstracta, código + característica + nivel)
      ├── ValidationException  → errores de dominio de valores (configuración)
      │    └── TimerLoggerConfigException
      └── FeatureException     → fallas de una característica en tiempo de ejecución
```

Paquete: `co.com.bancolombia.ecs.infra.shared.exceptions` (ecs-core), reutilizado por ecs-reactive y ecs-imperative.

## Catálogos de códigos (`ExceptionCode`)

| Catálogo | Prefijo | Uso |
|---|---|---|
| `ConstantLibraryException` | `ECS-LIB-xxx` | Errores transversales de la librería |
| `ConstantTimerLoggerException` | `ECS-TL-0xx` | Validación de parámetros del TimerLogger (detiene el arranque) |
| `ConstantTimerLoggerException` | `ECS-TL-1xx` | Fallas en ejecución del TimerLogger (solo log) |

| Código | Nivel | Descripción |
|---|---|---|
| ECS-TL-001 | CRITICAL | `ecs_java_enable_timer_logger` distinto de true/false |
| ECS-TL-002 | CRITICAL | Formato de timeout inválido |
| ECS-TL-003 | CRITICAL | Timeout fuera de `[100ms - 5m]` |
| ECS-TL-004 | CRITICAL | Falta `spring.application.name` con el feature activo |
| ECS-TL-005 | CRITICAL | `ecs_java_enable_timer_logger_aop` distinto de true/false |
| ECS-TL-006 | CRITICAL | Paquete base AOP inválido |
| ECS-TL-007 | CRITICAL | Paquete base AOP apunta a la librería |
| ECS-TL-008 | CRITICAL | `ecs_java_timer_logger_depth` fuera de `1-9999` / `0000` |
| ECS-TL-009 | ERROR | `TimerLogger.registerClassName` recibe un nombre de clase nulo o vacío |
| ECS-TL-101 | ERROR | Error durante la ejecución del timer |
| ECS-TL-102 | WARNING | No hay clases registradas al vencer el timeout |

## ¿Detener la aplicación o solo imprimir un log?

- **Detener**: lanzar una `ValidationException` (o subclase) durante la carga de configuración
  (`afterPropertiesSet` / creación de beans). Spring aborta el arranque mostrando `[CODIGO] [CARACTERISTICA] mensaje`.
- **Solo log**: nunca propagar. Usar `PrintLog`:

```java
PrintLog.print(ConstantTimerLoggerException.NO_CLASSES_REGISTERED, requestId);          // sin excepción
PrintLog.printException(new FeatureException(
        ConstantTimerLoggerException.TIMER_EXECUTION_ERROR, error, requestId));         // con causa
```

`PrintLog` es el único punto de impresión de logs internos; el nivel lo determina el código
(`INFO`→info, `WARNING`→warn, `ERROR`→error, `CRITICAL`→fatal).

## Profundidad del TimerLogger

`ecs_java_timer_logger_depth` (default `4`) limita los registros que guarda `TimerLoggerRequestData`
por petición. `0000` registra hasta el final de la petición (sin límite; mayor consumo de memoria).

