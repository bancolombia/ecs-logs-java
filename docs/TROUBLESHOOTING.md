# 🔧 Troubleshooting - ClassTimerLogger

## ❌ Error: "No qualifying bean of type 'ClassTimerLoggingUseCase'"

**Mensaje de error completo:**
```
UnsatisfiedDependencyException: Error creating bean with name 'xxxx' defined in URL [...]: 
Unsatisfied dependency expressed through constructor parameter: 
No qualifying bean of type 'co.com.bancolombia.ecs.application.usecase.ClassTimerLoggingUseCase' available
```

### 🔍 Causa

Spring Boot no puede encontrar el bean `ClassTimerLoggingUseCase` porque **la auto-configuración no está siendo detectada**.

### ✅ Solución (Paso a Paso)

#### Paso 1: Verificar la dependencia

En tu `build.gradle`, asegúrate de tener:

```gradle
dependencies {
    implementation 'co.com.bancolombia:ecs-reactive:2.1.47'
    // o 'ecs-imperative' si usas Spring Web
}
```

#### Paso 2: Actualizar Gradle

```bash
./gradlew clean build
```

En IntelliJ:
- Click derecho en el proyecto
- Selecciona **Gradle** → **Refresh Gradle Project**

#### Paso 3: Verificar la clase principal

Tu clase `@SpringBootApplication` debe estar en un package que sea padre de tu controlador.

**CORRECTO:**
```
co.com.bancolombia
  └─ ecs_logs_test (aplicación principal)
     └─ api
        ├─ Application.java (@SpringBootApplication)
        └─ searchclient
           └─ SearchClientHandler.java (usa ClassTimerLoggingUseCase)
```

**INCORRECTO:**
```
co.com.otro
  └─ Application.java (@SpringBootApplication)

co.com.bancolombia
  └─ ecs_logs_test
     └─ SearchClientHandler.java (NO será escaneado)
```

#### Paso 4: Validar la configuración en application.yml

```yaml
spring:
  application:
    name: mi-servicio    # ← IMPORTANTE: Requerido

ecs:
  class-timer-logger:
    timeout: 10s         # ← Opcional
```

#### Paso 5: Limpiar y reconstruir

```bash
# Limpiar cache de IDE
Ctrl+Shift+K (IntelliJ)

# Reconstruir proyecto
./gradlew clean build
```

O:
- File → Invalidate Caches → Invalidate and Restart

---

## ❌ Error: "Cannot resolve symbol 'ClassTimerLoggingUseCase'"

### 🔍 Causa

El IDE no reconoce la clase.

### ✅ Soluciones

1. **Opción A: Actualizar Gradle**
   ```bash
   ./gradlew clean build
   ```

2. **Opción B: Refrescar el IDE (IntelliJ)**
   - File → Invalidate Caches
   - Selecciona "Invalidate and Restart"

3. **Opción C: Reimportar el proyecto**
   - Click derecho en el proyecto
   - Maven/Gradle → Reimport

4. **Opción D: Actualizar dependencias en IDE**
   ```bash
   ./gradlew build --refresh-dependencies
   ```

---

## ❌ Error: "Timer se cancela automáticamente"

### 🔍 Causa

Probablemente hay una excepción no capturada durante el procesamiento.

### ✅ Solución

Agrega manejo de errores explícito:

```java
public Mono<ServerResponse> searchClient(ServerRequest request) {
    useCase.initializeTimer();
    
    return procesamiento()
        .doOnError(error -> {
            log.error("Error en procesamiento", error);
            useCase.cancelTimer();  // Cancela explícitamente
        })
        .onErrorResume(error -> {
            // Manejar error
            return ServerResponse.status(500).build();
        });
}
```

---

## ❌ Error: "El log ECS no aparece"

### 🔍 Causas Posibles

1. El timeout aún no ha vencido
2. No hay clases registradas
3. Los logs están filtrados

### ✅ Soluciones

1. **Aumentar timeout en aplicación.yml**
   ```yaml
   ecs:
     class-timer-logger:
       timeout: 30s  # Aumentar a 30 segundos
   ```

2. **Verificar que se registran clases**
   ```java
   useCase.registerClassName("com.example.MiClase");
   ```

3. **Habilitar logs DEBUG**
   ```yaml
   logging:
     level:
       co.com.bancolombia.ecs: DEBUG
   ```

4. **Ver logs en tiempo real**
   ```bash
   tail -f logs/application.log | grep "ClassTimerLogger"
   ```

---

## ❌ Error: "Bean no está disponible para ambiente Reactivo"

### 🔍 Causa

Spring Boot está usando `ecs-imperative` en lugar de `ecs-reactive`.

### ✅ Solución

En `build.gradle`, asegúrate de tener la dependencia correcta:

```gradle
// Para WebFlux (Reactivo)
implementation 'co.com.bancolombia:ecs-reactive:2.1.47'

// NO hagas esto en ambiente reactivo:
// implementation 'co.com.bancolombia:ecs-imperative:2.1.47'
```

---

## ❌ Error: "Mono delay no funciona"

### 🔍 Causa

Probablemente hay un timeout en el contexto reactivo.

### ✅ Solución

```java
public Mono<ServerResponse> searchClient(ServerRequest request) {
    useCase.initializeTimer();
    
    return procesamiento()
        .timeout(java.time.Duration.ofSeconds(25))  // Mayor que el timer
        .onErrorResume(error -> {
            useCase.cancelTimer();
            return ServerResponse.status(500).build();
        });
}
```

---

## ✅ Checklist de Validación

- [ ] Dependencia agregada en `build.gradle`
- [ ] `./gradlew clean build` ejecutado sin errores
- [ ] `spring.application.name` configurado en `application.yml`
- [ ] La clase principal tiene `@SpringBootApplication`
- [ ] El controlador está en un package hijo de la aplicación
- [ ] Se llamó a `useCase.initializeTimer()` en el handler
- [ ] Se registraron clases con `useCase.registerClassName()`
- [ ] IDE actualizado (Invalidate Caches si es necesario)
- [ ] Se espera a que venza el timeout para ver el log ECS

---

## 🆘 Última Solución: Reiniciar Todo

Si nada funciona, intenta:

```bash
# 1. Limpiar completamente
rm -rf build
rm -rf .gradle

# 2. Eliminar cache del IDE (IntelliJ)
File → Invalidate Caches → Invalidate and Restart

# 3. Reconstruir
./gradlew clean build

# 4. Ejecutar aplicación
./gradlew bootRun
```

---

## 📞 Información Útil para Debugging

### Ver todas las auto-configuraciones detectadas
```bash
./gradlew bootRun --debug
```

Busca en los logs: `ClassTimerLoggerConfiguration`

### Ver beans disponibles
En una clase `@Component`:
```java
@Component
public class DebugBeans implements ApplicationContextAware {
    @Override
    public void setApplicationContext(ApplicationContext context) {
        Arrays.stream(context.getBeanNamesForType(ClassTimerLoggingUseCase.class))
            .forEach(System.out::println);
    }
}
```

### Verificar que la librería se está cargando
```bash
./gradlew dependencies | grep ecs-reactive
```

---

## 📝 Ejemplos Comunes

### Caso 1: WebFlux con Mono
```java
@Component
@RequiredArgsConstructor
public class MiHandler {
    private final ClassTimerLoggingUseCase useCase;
    
    public Mono<ServerResponse> procesar(ServerRequest request) {
        useCase.initializeTimer();
        return request.bodyToMono(String.class)
            .flatMap(body -> {
                useCase.registerClassName("com.example.Clase1");
                return ServerResponse.ok().bodyValue("OK");
            })
            .doOnError(error -> useCase.cancelTimer());
    }
}
```

### Caso 2: REST Controller con Mono
```java
@RestController
@RequiredArgsConstructor
public class MiController {
    private final ClassTimerLoggingUseCase useCase;
    
    @PostMapping("/procesar")
    public Mono<ResponseEntity<String>> procesar(@RequestBody String datos) {
        useCase.initializeTimer();
        return Mono.fromCallable(() -> {
            useCase.registerClassName("com.example.Clase1");
            return ResponseEntity.ok("OK");
        })
        .doOnError(error -> useCase.cancelTimer());
    }
}
```

---

## 🎯 Resumen

**Si ves:** `No qualifying bean of type 'ClassTimerLoggingUseCase'`

**Haz:**
1. Agregar dependencia en `build.gradle`
2. Ejecutar `./gradlew clean build`
3. Configurar `spring.application.name` en `application.yml`
4. Invalidar caches del IDE
5. Reiniciar aplicación

**Debería funcionar ✅**


