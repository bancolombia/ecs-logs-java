# ClassTimerLogger - Guía de Uso

## Descripción General

`ClassTimerLogger` es una funcionalidad que permite registrar un log ECS de forma **no bloqueante** con un temporizador. 

**Características principales:**
- ✅ **No bloqueante**: El timer se ejecuta en background (thread pool separado)
- ✅ **Acumulador de clases**: Registra los nombres de todas las clases que participan en el procesamiento
- ✅ **Log ECS automático**: Al vencer el timeout, genera un log ECS con los detalles acumulados
- ✅ **Cancelable**: Permite cancelar el timer antes de que venza
- ✅ **Disponible en ambos paradigmas**: Reactivo (Project Reactor) e Imperativo (ScheduledThreadPool)

---

## Arquitectura

El módulo está dividido siguiendo **Arquitectura Limpia**:

### Domain (ecs-core)
```
ecs-core/src/main/java/co/com/bancolombia/ecs/domain/service/
└── ClassTimerLoggerPort.java (interfaz/puerto)
```
Define el contrato que debe cumplir cualquier implementación.

### Application (ecs-core)
```
ecs-core/src/main/java/co/com/bancolombia/ecs/application/usecase/
└── ClassTimerLoggingUseCase.java
```
Orquesta las operaciones del caso de uso (iniciar, registrar, cancelar).

### Infrastructure - Reactivo (ecs-reactive)
```
ecs-reactive/src/main/java/co/com/bancolombia/ecs/infra/
├── logger/
│   └── ReactiveClassTimerLogger.java (implementación con Reactor)
└── config/
    ├── ReactiveClassTimerLoggerConfiguration.java (auto-config Spring)
    └── ReactiveClassTimerLoggerProperties.java (propiedades)
```

### Infrastructure - Imperativo (ecs-imperative)
```
ecs-imperative/src/main/java/co/com/bancolombia/ecs/infra/
├── logger/
│   └── ImperativeClassTimerLogger.java (implementación con ScheduledExecutor)
└── config/
    ├── ImperativeClassTimerLoggerConfiguration.java (auto-config Spring)
    └── ImperativeClassTimerLoggerProperties.java (propiedades)
```

---

## Configuración

### 1. Agregar Dependencia

En tu `build.gradle` o `pom.xml`:

**Para Gradle:**
```gradle
dependencies {
    // Reactivo
    implementation 'co.com.bancolombia:ecs-reactive:2.1.47'
    
    // O Imperativo
    implementation 'co.com.bancolombia:ecs-imperative:2.1.47'
}
```

### 2. Configurar Propiedades

En `application.yml` o `application.properties`:

**application.yml:**
```yaml
ecs:
  class-timer-logger:
    timeout: 10s  # Timeout por defecto: 10 segundos
```

**application.properties:**
```properties
ecs.class-timer-logger.timeout=10s
```

**Valores soportados:**
- `5s` (5 segundos)
- `10000ms` (10000 milisegundos)
- `PT10S` (ISO-8601 duration)

### 3. Auto-configuración

Spring Boot detectará automáticamente:
- **Ambiente Reactivo**: Si la aplicación es `WebFlux`, inyectará `ReactiveClassTimerLogger`
- **Ambiente Imperativo**: Si la aplicación es `Spring Web (MVC)`, inyectará `ImperativeClassTimerLogger`

---

## Uso en Aplicación Consumidora

### Opción 1: Reactiva (WebFlux)

```java
@RestController
@RequiredArgsConstructor
public class MiControllerReactivo {
    
    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;
    
    @PostMapping("/procesar")
    public Mono<ResponseEntity<String>> procesar(@RequestBody String datos) {
        // Iniciar el timer
        classTimerLoggingUseCase.initializeTimer();
        
        return procesarDatos(datos)
            .doOnNext(resultado -> {
                // Registrar cada clase que participa
                classTimerLoggingUseCase.registerClassName("com.example.Validador");
                classTimerLoggingUseCase.registerClassName("com.example.Procesador");
                classTimerLoggingUseCase.registerClassName("com.example.Persistidor");
            })
            .map(resultado -> ResponseEntity.ok(resultado))
            .onErrorResume(error -> {
                // Cancelar si hay error
                classTimerLoggingUseCase.cancelTimer();
                return Mono.just(ResponseEntity.status(500).build());
            });
    }
}
```

### Opción 2: Imperativa (Spring Web MVC)

```java
@RestController
@RequiredArgsConstructor
public class MiControllerImperativo {
    
    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;
    
    @PostMapping("/procesar")
    public ResponseEntity<String> procesar(@RequestBody String datos) {
        try {
            // Iniciar el timer (no bloqueante, ejecuta en thread pool)
            classTimerLoggingUseCase.initializeTimer();
            
            // Procesamiento normal
            String resultado1 = validador.validar(datos);
            classTimerLoggingUseCase.registerClassName("com.example.Validador");
            
            String resultado2 = procesador.procesar(resultado1);
            classTimerLoggingUseCase.registerClassName("com.example.Procesador");
            
            String resultado3 = persistidor.guardar(resultado2);
            classTimerLoggingUseCase.registerClassName("com.example.Persistidor");
            
            // Timer continuará en background y registrará log cuando expire
            return ResponseEntity.ok(resultado3);
            
        } catch (Exception e) {
            // Cancelar timer si algo falla
            classTimerLoggingUseCase.cancelTimer();
            return ResponseEntity.status(500).build();
        }
    }
    
    @GetMapping("/cancelar")
    public ResponseEntity<Void> cancelar() {
        // Cancelar manualmente si es necesario
        classTimerLoggingUseCase.cancelTimer();
        return ResponseEntity.ok().build();
    }
}
```

---

## Salida de Log ECS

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

## API del Use Case

```java
ClassTimerLoggingUseCase useCase;

// Iniciar el timer
useCase.initializeTimer();

// Registrar nombre de clase
useCase.registerClassName("com.example.MiClase");

// Cancelar el timer (antes de que venza)
useCase.cancelTimer();

// Obtener nombre del servicio
String serviceName = useCase.getServiceName();
```

---

## Casos de Uso

### 1. Auditoría de Ejecución
Registrar todas las clases que participaron en un flujo de negocio complejo.

### 2. Trazabilidad
Mantener un historial de qué componentes fueron invocados durante el procesamiento.

### 3. Debugging
Identificar rápidamente qué clases participaron en una operación mediante el log ECS.

### 4. Métricas
Analizar patrones de ejecución y optimizar flujos de negocio.

---

## Ejemplo Completo: Flow de Transacción Bancaria

```java
@Service
@RequiredArgsConstructor
public class TransaccionBancariaService {
    
    private final ClassTimerLoggingUseCase classTimerLoggingUseCase;
    private final ValidadorCuenta validador;
    private final CalculadorInteres calculador;
    private final PersistenciaBD persistencia;
    private final NotificacionService notificador;
    
    public Mono<TransaccionResponse> procesar(TransaccionRequest request) {
        // Iniciar timer para rastrear todas las clases
        classTimerLoggingUseCase.initializeTimer();
        
        return Mono.fromCallable(() -> {
            // Validación
            validador.validarCuenta(request.getNumeroCuenta());
            classTimerLoggingUseCase.registerClassName("com.banco.domain.service.ValidadorCuenta");
            
            // Cálculos
            Double nuevoSaldo = calculador.calcularSaldo(request.getMonto());
            classTimerLoggingUseCase.registerClassName("com.banco.domain.service.CalculadorInteres");
            
            return nuevoSaldo;
        })
        .flatMap(nuevoSaldo -> 
            persistencia.guardarTransaccion(request, nuevoSaldo)
                .doOnNext(tx -> {
                    classTimerLoggingUseCase.registerClassName("com.banco.infra.persistence.PersistenciaBD");
                })
        )
        .flatMap(tx ->
            notificador.notificar(tx)
                .doOnNext(notif -> {
                    classTimerLoggingUseCase.registerClassName("com.banco.application.NotificacionService");
                })
        )
        .onErrorResume(error -> {
            classTimerLoggingUseCase.cancelTimer();
            return Mono.error(error);
        });
    }
}
```

**Log ECS generado:**
```
additionalInfo.requestBody.classes: 
  "com.banco.domain.service.ValidadorCuenta -> 
   com.banco.domain.service.CalculadorInteres -> 
   com.banco.infra.persistence.PersistenciaBD -> 
   com.banco.application.NotificacionService"
```

---

## Notas Importantes

⚠️ **Thread-Safety**: Las implementaciones son thread-safe usando `CopyOnWriteArrayList` y sincronización cuando es necesario.

⚠️ **Memoria**: Cada timer acumula clases en una lista. No reutilizar la misma instancia para múltiples requests.

⚠️ **Lifecycle**: La configuración automática de Spring inyecta una nueva instancia por cada request (prototipo o controlador).

⚠️ **Cancelación**: Es recomendable cancelar el timer en bloques catch para evitar logs innecesarios.

---

## Troubleshooting

### El timer no se inicia
- Verificar que Spring Boot detectó automáticamente el tipo de aplicación (Reactivo o Imperativo)
- Revisar que `ClassTimerLoggingUseCase` está siendo inyectado correctamente

### No aparece el log ECS
- Verificar que el timeout configurado ha vencido
- Asegurar que al menos una clase fue registrada con `registerClassName()`
- Revisar los logs de error del logger (nivel DEBUG/TRACE)

### El timer se cancela automáticamente
- Verificar que no se está llamando a `cancelTimer()` accidentalmente
- Revisar si hay excepciones no manejadas en el flujo


