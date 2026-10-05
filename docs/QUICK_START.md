# Quick Start - ClassTimerLogger

## ⚡ Iniciar en 5 minutos

### 1️⃣ Agregar Dependencia (build.gradle)

```gradle
dependencies {
    // Para WebFlux (Reactivo)
    implementation 'co.com.bancolombia:ecs-reactive:2.1.47'
    
    // O para Spring Web (Imperativo)
    // implementation 'co.com.bancolombia:ecs-imperative:2.1.47'
}
```

### 1.5️⃣ Aplicar cambios Gradle

```bash
./gradlew clean build
```

O en IntelliJ:
- Click derecho en el proyecto → **Gradle** → **Refresh Gradle Project**

### 2️⃣ Configurar application.yml

```yaml
spring:
  application:
    name: mi-servicio  # ← Requerido

ecs:
  class-timer-logger:
    timeout: 10s       # ← Opcional (por defecto 10s)
```

### 3️⃣ Inyectar en Controlador

**Opción A: Reactivo (WebFlux)**
```java
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MiControlador {
    
    private final ClassTimerLoggingUseCase useCase;
    
    @PostMapping("/procesar")
    public Mono<ResponseEntity<String>> procesar(@RequestBody String datos) {
        // 1. Iniciar timer
        useCase.initializeTimer();
        
        // 2. Procesar y registrar clases
        return procesarDatos(datos)
            .doOnNext(resultado -> {
                useCase.registerClassName("com.example.Validador");
                useCase.registerClassName("com.example.Procesador");
                useCase.registerClassName("com.example.Persistidor");
            })
            .map(resultado -> ResponseEntity.ok(resultado))
            .onErrorResume(error -> {
                // 3. Cancelar en caso de error
                useCase.cancelTimer();
                return Mono.error(error);
            });
    }
}
```

**Opción B: Imperativo (Spring Web)**
```java
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MiControlador {
    
    private final ClassTimerLoggingUseCase useCase;
    
    @PostMapping("/procesar")
    public ResponseEntity<String> procesar(@RequestBody String datos) {
        try {
            // 1. Iniciar timer
            useCase.initializeTimer();
            
            // 2. Procesar y registrar clases
            String resultado1 = validador.validar(datos);
            useCase.registerClassName("com.example.Validador");
            
            String resultado2 = procesador.procesar(resultado1);
            useCase.registerClassName("com.example.Procesador");
            
            String resultado3 = persistidor.guardar(resultado2);
            useCase.registerClassName("com.example.Persistidor");
            
            return ResponseEntity.ok(resultado3);
            
        } catch (Exception e) {
            // 3. Cancelar en caso de error
            useCase.cancelTimer();
            return ResponseEntity.status(500).build();
        }
    }
}
```

### 4️⃣ ¡Listo! 🎉

El timer se inicia automáticamente. Cuando vence (10 segundos por defecto), se registra un log ECS como:

```json
{
  "service": "mi-servicio",
  "consumer": "ClassTimerLogger",
  "method": "TIMER",
  "additionalInfo": {
    "requestBody": {
      "classes": "com.example.Validador -> com.example.Procesador -> com.example.Persistidor"
    },
    "responseResult": "TIMEOUT"
  }
}
```

---

## 📝 API Completa

```java
// Iniciar timer (no bloqueante, retorna inmediatamente)
useCase.initializeTimer();

// Registrar una clase (puede llamarse múltiples veces)
useCase.registerClassName("com.example.MiClase");

// Cancelar timer manualmente (impide que se registre log ECS)
useCase.cancelTimer();

// Obtener nombre del servicio
String serviceName = useCase.getServiceName();
```

---

## ✅ Checklist de Verificación

- [ ] Dependencia agregada en `build.gradle`
- [ ] `spring.application.name` configurado en `application.yml`
- [ ] `ClassTimerLoggingUseCase` inyectado en controlador
- [ ] Llamada a `initializeTimer()` al inicio del request
- [ ] Llamadas a `registerClassName()` en puntos clave
- [ ] Llamada a `cancelTimer()` en bloques catch (opcional)
- [ ] Tests pasando: `./gradlew test`

---

## 🚀 Ejemplos Adicionales

### Ejemplo 1: Transacción Bancaria

```java
@Service
@RequiredArgsConstructor
public class TransaccionService {
    
    private final ClassTimerLoggingUseCase useCase;
    private final CuentaService cuentaService;
    private final CalculoService calculoService;
    private final AuditoriaService auditoriaService;
    
    public Mono<TransaccionResponse> procesar(TransaccionRequest req) {
        useCase.initializeTimer();
        
        return validarCuenta(req.getCuenta())
            .doOnSuccess(cuenta -> {
                useCase.registerClassName("com.banco.domain.service.CuentaService");
            })
            .flatMap(cuenta -> calcularNuevoSaldo(cuenta, req.getMonto()))
            .doOnSuccess(nuevoSaldo -> {
                useCase.registerClassName("com.banco.domain.service.CalculoService");
            })
            .flatMap(this::guardarAuditoria)
            .doOnSuccess(auditoria -> {
                useCase.registerClassName("com.banco.domain.service.AuditoriaService");
            })
            .onErrorResume(error -> {
                useCase.cancelTimer();
                return Mono.error(error);
            });
    }
}
```

### Ejemplo 2: Pipeline de Procesamiento

```java
@Component
public class PipelineProcessor {
    
    private final ClassTimerLoggingUseCase useCase;
    private final ValidadorDatos validador;
    private final TransformadorDatos transformador;
    private final EnriquecedorDatos enriquecedor;
    private final PersistidorDatos persistidor;
    
    public void procesar(Datos datos) {
        useCase.initializeTimer();
        
        try {
            // Stage 1: Validación
            Datos validadas = validador.validar(datos);
            useCase.registerClassName(ValidadorDatos.class.getName());
            
            // Stage 2: Transformación
            Datos transformadas = transformador.transformar(validadas);
            useCase.registerClassName(TransformadorDatos.class.getName());
            
            // Stage 3: Enriquecimiento
            Datos enriquecidas = enriquecedor.enriquecer(transformadas);
            useCase.registerClassName(EnriquecedorDatos.class.getName());
            
            // Stage 4: Persistencia
            Resultado resultado = persistidor.guardar(enriquecidas);
            useCase.registerClassName(PersistidorDatos.class.getName());
            
        } catch (Exception e) {
            useCase.cancelTimer();
            throw e;
        }
    }
}
```

---

## 🔍 Debugging

### Log no aparece
1. Verificar que timeout haya vencido (configuración)
2. Verificar que al menos una clase fue registrada
3. Revisar logs en nivel DEBUG: `logging.level.co.com.bancolombia=DEBUG`

### Timer se cancela automáticamente
1. Verificar si hay excepciones no capturadas
2. Ver stack trace en logs de error

### No compila
1. Verificar que dependencia está en `build.gradle`
2. Ejecutar: `./gradlew clean build`

---

## 📚 Documentación Completa

| Documento | Descripción |
|-----------|------------|
| `GUIA_CLASS_TIMER_LOGGER.md` | Guía completa de uso y configuración |
| `IMPLEMENTACION_CLASS_TIMER_LOGGER.md` | Detalles técnicos de implementación |
| `DIAGRAMAS_ARQUITECTURA.md` | Diagramas de flujo y arquitectura |
| `RESUMEN_EJECUTIVO_CLASS_TIMER_LOGGER.md` | Resumen ejecutivo de características |

---

## ❓ Preguntas Frecuentes

**P: ¿Bloquea el thread principal?**  
R: No, el timer se ejecuta en un thread separado.

**P: ¿Se puede cambiar el timeout?**  
R: Sí, en `application.yml`: `ecs.class-timer-logger.timeout: 5s`

**P: ¿Qué pasa si cancelo antes de que venza?**  
R: Se borra la lista de clases y no se registra log ECS.

**P: ¿Puedo inicializar múltiples timers?**  
R: No, solo se puede haber uno activo por instancia.

**P: ¿Es thread-safe?**  
R: Sí, usa `CopyOnWriteArrayList` y sincronización cuando es necesario.

---

## 🆘 Soporte

Para más información:
- Ver `docs/ejemplos/` para ejemplos funcionales
- Ver `docs/GUIA_CLASS_TIMER_LOGGER.md` para guía completa
- Revisar tests en `src/test/java` para uso avanzado


