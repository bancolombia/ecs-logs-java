# 🔧 Guía de Configuración - ClassTimerLogger en WebFilter

## 📋 Resumen de Cambios

Se ha integrado `ClassTimerLoggingUseCase` en el `ImperativeLogsHandler` (WebFilter) para que inicie automáticamente el timer cuando llega una petición, si está configurada la opción.

---

## 🔄 Cambios Realizados

### 1. ImperativeLogsHandler.java
**Ubicación:** `ecs-imperative/src/main/java/.../application/filter/ImperativeLogsHandler.java`

**Cambios:**
```java
// Importación agregada
import co.com.bancolombia.ecs.application.usecase.ClassTimerLoggingUseCase;

// Campos agregados
private final ClassTimerLoggingUseCase classTimerLoggingUseCase;
private final Boolean enableClassTimerLogger;

// Constructor actualizado
public ImperativeLogsHandler(EcsPropertiesConfig ecsPropertiesConfig,
                             MessageIdMngUseCase messageIdMngUseCase,
                             ClassTimerLoggingUseCase classTimerLoggingUseCase) {
    // ... código existente ...
    this.classTimerLoggingUseCase = classTimerLoggingUseCase;
    this.enableClassTimerLogger = ecsPropertiesConfig.getEnableClassTimerLogger();
}

// En doFilterInternal() - agregado después de resolver messageId
if (Boolean.TRUE.equals(enableClassTimerLogger) && classTimerLoggingUseCase != null) {
    classTimerLoggingUseCase.initializeTimer();
}
```

### 2. EcsPropertiesConfig.java
**Ubicación:** `ecs-core/src/main/java/.../infra/config/EcsPropertiesConfig.java`

**Cambios:**
```java
// Campo agregado
private final Boolean enableClassTimerLogger;

// En constructor
this.enableClassTimerLogger = serviceProperties.getEnableClassTimerLogger();
```

### 3. ServiceProperties.java
**Ubicación:** `ecs-core/src/main/java/.../infra/config/service/ServiceProperties.java`

**Cambios:**
```java
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "spring.application")
public class ServiceProperties {
    private String name;
    private Boolean enableClassTimerLogger = Boolean.FALSE;  // Por defecto desactivado
}
```

---

## ⚙️ Cómo Configurar

### ⚠️ IMPORTANTE: WebFlux vs Spring Web

**¿Qué WebFilter estás usando?**

#### WebFlux (Reactivo) - ecs_logs_reactive_test
```java
// Usa ReactiveLogsHandler
// Integración: ecs-reactive/...application/filter/ReactiveLogsHandler.java
```

#### Spring Web (Imperativo)
```java
// Usa ImperativeLogsHandler
// Integración: ecs-imperative/...application/filter/ImperativeLogsHandler.java
```

**✅ Ambos ahora tienen la integración de ClassTimerLogger**

---

### En application.yml

Para habilitar ClassTimerLogger a través del WebFilter, agrega esta configuración:

```yaml
spring:
  application:
    name: mi-servicio
    enable-class-timer-logger: true  # ← Habilitar ClassTimerLogger

ecs:
  class-timer-logger:
    timeout: 15s  # Opcional (por defecto 10s)
```

### Valores posibles

```yaml
# Habilitar
spring.application.enable-class-timer-logger: true

# Deshabilitar (por defecto)
spring.application.enable-class-timer-logger: false
```

---

## 🔄 Flujo de Ejecución

```
1. HTTP Request llega
   ↓
2. WebFilter (ImperativeLogsHandler) intercepta
   ↓
3. Si spring.application.enable-class-timer-logger = true:
   ├─ classTimerLoggingUseCase.initializeTimer() es ejecutado
   └─ Timer inicia en background (no bloqueante)
   ↓
4. Request continúa normalmente
   ├─ Aplicación procesa la lógica
   └─ Puede registrar clases: useCase.registerClassName("...")
   ↓
5. Response se envía al cliente
   ↓
6. Después de vencer el timeout (15s por defecto):
   └─ Log ECS se registra automáticamente
```

---

## 📝 Ejemplo de Configuración Completa

**application.yml:**
```yaml
spring:
  application:
    name: ecs-logs-reactive-test
    enable-class-timer-logger: true

ecs:
  class-timer-logger:
    timeout: 15s
  request:
    show: true
  response:
    show: true
```

---

## ✅ Validación

Para validar que está correctamente configurado:

1. **Verificar que el bean se inyecta:**
   ```bash
   ./gradlew clean build
   ```

2. **Ver logs de inicio:**
   ```
   Timer iniciado para el servicio: xxx con timeout: 15s
   ```

3. **Prueba funcional:**
   - Hacer un POST a tu endpoint
   - Esperar 15 segundos
   - Verificar en logs que aparece un entry ECS con `consumer: "ClassTimerLogger"`

---

## 🎯 Ventajas de Esta Integración

✅ **Automático:** No necesita configuración en el controlador  
✅ **Centralizado:** Una sola configuración para toda la aplicación  
✅ **Opcional:** Se puede habilitar/deshabilitar fácilmente  
✅ **Sin duplicación:** El timer se inicia una vez por request  
✅ **No invasivo:** No requiere cambios en controladores existentes  

---

## 🔌 Si NO usas este enfoque

Si prefieres inicializar el timer manualmente en controladores/handlers:

```java
@Component
@RequiredArgsConstructor
public class MiHandler {
    private final ClassTimerLoggingUseCase useCase;
    
    public Mono<ServerResponse> procesar(ServerRequest request) {
        useCase.initializeTimer();  // Manual
        // ... código ...
    }
}
```

**Ventaja:** Mayor control granular  
**Desventaja:** Necesita configuración en cada handler

---

## 📊 Comportamiento Esperado

### Con enable-class-timer-logger = true

```
[Petición llega]
    ↓
[WebFilter intercepta]
    ↓
[Timer inicia automáticamente]  ← classTimerLoggingUseCase.initializeTimer()
    ↓
[Request procesada normalmente]
    ↓
[Response enviada]
    ↓
[Timer corriendo en background]
    ↓
[Después de 15 segundos: Log ECS]
```

### Con enable-class-timer-logger = false (default)

```
[Petición llega]
    ↓
[WebFilter intercepta]
    ↓
[Timer NO inicia]  ← Omitido
    ↓
[Request procesada normalmente]
    ↓
[Response enviada]
    ↓
[Sin timer en background]
```

---

## 🚀 Cómo Usarlo Junto con application.yml

**Opción 1: Activar globalmente**
```yaml
spring:
  application:
    name: mi-servicio
    enable-class-timer-logger: true  # ✅ Activo en todos los requests
```

**Opción 2: Desactivado (default)**
```yaml
spring:
  application:
    name: mi-servicio
    # enable-class-timer-logger: false (por defecto)
```

**Opción 3: Usando variables de entorno**
```bash
export SPRING_APPLICATION_ENABLE_CLASS_TIMER_LOGGER=true
./gradlew bootRun
```

---

## 📞 Troubleshooting

### El timer no inicia automáticamente

**Verificar:**
1. `spring.application.enable-class-timer-logger: true` está en `application.yml`
2. `ClassTimerLoggingUseCase` está inyectado correctamente
3. No hay errores en los logs al iniciar

### El timer se inicia pero no registra log

**Causas probables:**
1. No se registraron clases: necesitas `useCase.registerClassName(...)`
2. El timeout aún no ha vencido (espera 15 segundos)
3. Los logs están filtrados (agregar nivel DEBUG)

### El constructor falla diciendo que no encuentra ClassTimerLoggingUseCase

**Soluciones:**
1. Ejecutar `./gradlew clean build`
2. Verificar que `ecs-reactive` o `ecs-imperative` está en las dependencias
3. Invalidar caches del IDE

---

## ✨ Resumen

**Con esta integración:**
- ✅ El timer se inicia automáticamente al recibir un request
- ✅ Se configura globalmente en `application.yml`
- ✅ No requiere cambios en controladores
- ✅ Puede activarse/desactivarse fácilmente
- ✅ Funciona de forma no bloqueante

**Próximo paso:** Configurar `spring.application.enable-class-timer-logger: true` en tu `application.yml`


