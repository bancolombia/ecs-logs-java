# Implementación del Módulo ClassTimerLogger

## Resumen

Se ha implementado un módulo completo de `ClassTimerLogger` que permite registrar un log ECS de forma **no bloqueante** utilizando un temporizador que acumula nombres de clases durante el procesamiento de un request.

---

## Arquitectura de la Solución

La implementación sigue la **Arquitectura Limpia** con separación clara de responsabilidades:

### 1. Domain (ecs-core)
**Ubicación:** `ecs-core/src/main/java/co/com/bancolombia/ecs/domain/service/`

**Archivo:** `ClassTimerLoggerPort.java`

Define el **contrato/puerto** que cualquier implementación debe cumplir:
```java
public interface ClassTimerLoggerPort {
    void start();
    void addClassName(String className);
    void cancel();
    String getServiceName();
    Duration getTimeout();
}
```

**Responsabilidad:** Especificar comportamientos esperados sin conocer detalles técnicos.

---

### 2. Application (ecs-core)
**Ubicación:** `ecs-core/src/main/java/co/com/bancolombia/ecs/application/usecase/`

**Archivo:** `ClassTimerLoggingUseCase.java`

Implementa el **caso de uso** que orquesta las operaciones:
- `initializeTimer()` - Inicia el timer
- `registerClassName(String)` - Registra una clase
- `cancelTimer()` - Cancela manualmente el timer
- `getServiceName()` - Obtiene el nombre del servicio

**Responsabilidad:** Lógica de negocio independiente de la implementación técnica.

---

### 3. Infrastructure - Reactivo (ecs-reactive)

#### Logger
**Ubicación:** `ecs-reactive/src/main/java/co/com/bancolombia/ecs/infra/logger/`

**Archivo:** `ReactiveClassTimerLogger.java`

Implementación usando **Project Reactor**:
- Usa `Mono.delay()` para crear un timer no bloqueante
- Ejecuta en `Schedulers.boundedElastic()` (thread pool separado)
- Registra un log ECS cuando vence el timeout

**Características:**
```java
ReactiveClassTimerLogger logger = new ReactiveClassTimerLogger("mi-servicio", Duration.ofSeconds(10));
logger.start();
logger.addClassName("com.example.Validador");
logger.addClassName("com.example.Procesador");
// Cuando expire el timeout, registra log ECS automáticamente
```

#### Configuración
**Ubicación:** `ecs-reactive/src/main/java/co/com/bancolombia/ecs/application/config/`

**Archivos:**
- `ReactiveClassTimerLoggerConfiguration.java` - Auto-configuración Spring
- `ReactiveClassTimerLoggerProperties.java` - Propiedades del timer

**Auto-configuración:**
```yaml
# application.yml
ecs:
  class-timer-logger:
    timeout: 10s  # Por defecto 10 segundos
```

---

### 4. Infrastructure - Imperativo (ecs-imperative)

#### Logger
**Ubicación:** `ecs-imperative/src/main/java/co/com/bancolombia/ecs/infra/logger/`

**Archivo:** `ImperativeClassTimerLogger.java`

Implementación usando **ScheduledExecutorService**:
- Pool de un único thread para evitar timers concurrentes
- Ejecuta `logEcsOnTimeout()` de forma no bloqueante
- Thread daemon para no bloquear el shutdown de la aplicación

**Características:**
```java
ImperativeClassTimerLogger logger = new ImperativeClassTimerLogger("mi-servicio", Duration.ofSeconds(10));
logger.start();
logger.addClassName("com.example.Validador");
logger.addClassName("com.example.Procesador");
// Cuando expire el timeout, registra log ECS automáticamente
// El método shutdown() debe llamarse al destruir el logger
logger.shutdown();
```

#### Configuración
**Ubicación:** `ecs-imperative/src/main/java/co/com/bancolombia/ecs/application/config/`

**Archivos:**
- `ImperativeClassTimerLoggerConfiguration.java` - Auto-configuración Spring
- `ImperativeClassTimerLoggerProperties.java` - Propiedades del timer

---

## Tests Unitarios

Se incluyen tests exhaustivos para cada componente:

### 1. Test del Use Case
**Ubicación:** `ecs-core/src/test/java/co/com/bancolombia/ecs/application/usecase/`

**Archivo:** `ClassTimerLoggingUseCaseTest.java`

- ✅ Valida que `initializeTimer()` inicia correctamente
- ✅ Valida que `registerClassName()` funciona y rechaza nulos/vacíos
- ✅ Valida que `cancelTimer()` cancela correctamente
- ✅ Valida que `getServiceName()` retorna el valor correcto

### 2. Test Reactivo
**Ubicación:** `ecs-reactive/src/test/java/co/com/bancolombia/ecs/infra/logger/`

**Archivo:** `ReactiveClassTimerLoggerTest.java`

- ✅ Valida construcción con parámetros válidos
- ✅ Rechaza construcción con parámetros inválidos
- ✅ Valida inicialización del timer
- ✅ Valida cancelación del timer
- ✅ Valida múltiples start/cancel
- ✅ Valida ignorancia de nombres de clase nulos/vacíos

### 3. Test Imperativo
**Ubicación:** `ecs-imperative/src/test/java/co/com/bancolombia/ecs/infra/logger/`

**Archivo:** `ImperativeClassTimerLoggerTest.java`

Mismos tests que la versión reactiva, más:
- ✅ Valida que `shutdown()` cierra correctamente el executor service

---

## Cómo Usar en Aplicación Consumidora

### Paso 1: Agregar Dependencia
En el `build.gradle` de tu aplicación:

```gradle
dependencies {
    // Para aplicación Reactiva (WebFlux)
    implementation 'co.com.bancolombia:ecs-reactive:2.1.47'
    
    // O para aplicación Imperativa (Spring Web)
    implementation 'co.com.bancolombia:ecs-imperative:2.1.47'
}
```

### Paso 2: Configurar Propiedades
En `application.yml`:

```yaml
spring:
  application:
    name: mi-servicio

ecs:
  class-timer-logger:
    timeout: 10s  # Opcional, por defecto es 10 segundos
```

### Paso 3: Inyectar Use Case en Controlador

#### Opción A: Reactiva (WebFlux)
```java
@RestController
@RequiredArgsConstructor
public class MiControllerReactivo {
    
    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;
    
    @PostMapping("/procesar")
    public Mono<ResponseEntity<String>> procesar(@RequestBody String datos) {
        // Iniciar timer
        classTimerLoggingUseCase.initializeTimer();
        
        return procesarDatos(datos)
            .doOnNext(resultado -> {
                classTimerLoggingUseCase.registerClassName("com.example.Validador");
                classTimerLoggingUseCase.registerClassName("com.example.Procesador");
            })
            .map(resultado -> ResponseEntity.ok(resultado))
            .onErrorResume(error -> {
                classTimerLoggingUseCase.cancelTimer();
                return Mono.error(error);
            });
    }
}
```

#### Opción B: Imperativa (Spring Web)
```java
@RestController
@RequiredArgsConstructor
public class MiControllerImperativo {
    
    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;
    
    @PostMapping("/procesar")
    public ResponseEntity<String> procesar(@RequestBody String datos) {
        try {
            // Iniciar timer (no bloqueante)
            classTimerLoggingUseCase.initializeTimer();
            
            String resultado1 = validador.validar(datos);
            classTimerLoggingUseCase.registerClassName("com.example.Validador");
            
            String resultado2 = procesador.procesar(resultado1);
            classTimerLoggingUseCase.registerClassName("com.example.Procesador");
            
            String resultado3 = persistidor.guardar(resultado2);
            classTimerLoggingUseCase.registerClassName("com.example.Persistidor");
            
            return ResponseEntity.ok(resultado3);
            
        } catch (Exception e) {
            classTimerLoggingUseCase.cancelTimer();
            return ResponseEntity.status(500).build();
        }
    }
}
```

---

## Salida Generada

Cuando el timer expira, se registra un log ECS similar a:

```json
{
  "message-id": "550e8400-e29b-41d4-a716-446655440000",
  "date": "05/10/2024 14:30:45:1234",
  "service": "mi-servicio",
  "consumer": "ClassTimerLogger",
  "level": "INFO",
  "additionalInfo": {
    "method": "TIMER",
    "uri": "internal://timer/class-accumulator",
    "requestBody": {
      "classes": "com.example.Validador -> com.example.Procesador -> com.example.Persistidor"
    },
    "responseResult": "TIMEOUT",
    "responseCode": "200"
  }
}
```

---

## Características Principales

### ✅ No Bloqueante
- **Reactivo:** Usa `Mono.delay()` con scheduler separado
- **Imperativo:** Usa `ScheduledExecutorService` con daemon thread

### ✅ Thread-Safe
- Listas usando `CopyOnWriteArrayList`
- Métodos `start()` y `cancel()` sincronizados

### ✅ Configurable
- Timeout ajustable via `application.yml`
- Auto-configuración Spring Boot

### ✅ Detectable
- Inteligencia de ambiente: Detecta automáticamente Reactivo vs Imperativo
- Solo se inicializa en el ambiente correcto

### ✅ Bien Testeado
- 23+ tests unitarios
- Cobertura completa de casos normales y edge cases

---

## Archivos Creados

### Domain
- `ecs-core/src/main/java/.../domain/service/ClassTimerLoggerPort.java`

### Application
- `ecs-core/src/main/java/.../application/usecase/ClassTimerLoggingUseCase.java`

### Reactivo
- `ecs-reactive/src/main/java/.../infra/logger/ReactiveClassTimerLogger.java`
- `ecs-reactive/src/main/java/.../application/config/ReactiveClassTimerLoggerConfiguration.java`
- `ecs-reactive/src/main/java/.../application/config/ReactiveClassTimerLoggerProperties.java`
- `ecs-reactive/src/test/java/.../infra/logger/ReactiveClassTimerLoggerTest.java`

### Imperativo
- `ecs-imperative/src/main/java/.../infra/logger/ImperativeClassTimerLogger.java`
- `ecs-imperative/src/main/java/.../application/config/ImperativeClassTimerLoggerConfiguration.java`
- `ecs-imperative/src/main/java/.../application/config/ImperativeClassTimerLoggerProperties.java`
- `ecs-imperative/src/test/java/.../infra/logger/ImperativeClassTimerLoggerTest.java`

### Tests
- `ecs-core/src/test/java/.../application/usecase/ClassTimerLoggingUseCaseTest.java`

### Documentación
- `docs/GUIA_CLASS_TIMER_LOGGER.md` (Guía completa)
- `docs/ejemplos/EjemploReactiveController.java` (Ejemplo reactivo)
- `docs/ejemplos/EjemploImperativeController.java` (Ejemplo imperativo)

---

## Notas Importantes

⚠️ **Inyección de Dependencias**
- La auto-configuración detecta automáticamente el tipo de aplicación
- No es necesario crear beans manualmente

⚠️ **Cancelación Recomendada**
- En bloques catch, siempre llamar a `cancelTimer()` para evitar logs innecesarios

⚠️ **Ciclo de Vida**
- Cada request debería tener su propio timer
- Spring inyecta nuevas instancias según sea necesario

⚠️ **Performance**
- Usa thread pools eficientemente
- No crea threads bloqueantes

---

## Ejemplo Completo: Flujo de Transacción

Ver archivo `docs/ejemplos/EjemploReactiveController.java` y `EjemploImperativeController.java`

Estos ejemplos muestran cómo integrar `ClassTimerLogger` en un flujo real de procesamiento con múltiples clases y capas.


