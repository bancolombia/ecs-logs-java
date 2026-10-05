# 🔧 Guía de Integración - ClassTimerLogger en ecs_logs_reactive_test

Este documento explica cómo integrar **ClassTimerLogger** en el proyecto `ecs_logs_reactive_test`.

---

## 🎯 Objetivo

Integrar el módulo `ClassTimerLoggingUseCase` en el handler `SearchClientHandler` para que registre automáticamente un log ECS con el listado de clases que participaron en la búsqueda.

---

## 📋 Pasos de Integración

### Paso 1: Verificar la Dependencia en build.gradle

En el archivo `infrastructure/entry-points/reactive-web/build.gradle`, asegúrate de tener:

```gradle
dependencies {
    // ... otras dependencias ...
    
    // Agregar esta línea si no está:
    implementation 'co.com.bancolombia:ecs-reactive:2.1.47'
}
```

**Ubicación del archivo:**
```
C:\Users\juanfigueroa\Documents\repos_github\NU0141001_Library_MR\ecs_logs\examples\ecs_logs_reactive_test\
└─ infrastructure/entry-points/reactive-web/build.gradle
```

### Paso 2: Actualizar Gradle

Ejecuta desde la carpeta del proyecto:

```bash
./gradlew clean build
```

O si usas Gradle wrapper específico del módulo:

```bash
cd infrastructure/entry-points/reactive-web
./gradlew clean build
```

En IntelliJ:
- Click derecho en el proyecto
- **Gradle** → **Refresh Gradle Project**

### Paso 3: Verificar application.yml

En `infrastructure/entry-points/reactive-web/src/main/resources/application.yml`, asegúrate de tener:

```yaml
spring:
  application:
    name: ecs-logs-reactive-test  # ← Nombre del servicio

ecs:
  class-timer-logger:
    timeout: 15s  # ← Opcional (timeout personalizado)
```

**Ubicación del archivo:**
```
infrastructure/entry-points/reactive-web/src/main/resources/application.yml
```

### Paso 4: Implementar en SearchClientHandler

Tu implementación actual de `SearchClientHandler.java`:

```java
@Component
@RequiredArgsConstructor
public class SearchClientHandler {
    private final SearchClientUseCase searchClientParametersUseCase;
    private final ClassTimerLoggingUseCase useCase;

    public Mono<ServerResponse> searchClient(ServerRequest request) {
        useCase.initializeTimer();
        
        return Mono.delay(java.time.Duration.ofSeconds(15))
            .then(HeadersValidatorSearchParametersClient.validateHeaders(request)
                .flatMap(contextData -> TransformRequest.fromRequest(request, contextData)
                    .flatMap(searchClientIdentification -> callUseCase(searchClientIdentification, contextData))
                    .flatMap(searchClient -> buildResponse(searchClient, contextData, request))));
    }
    
    // ... resto del código
}
```

**está casi correcta**, pero hay un pequeño problema con el orden del `Mono.delay()`. 

#### Versión Corregida:

```java
@Component
@RequiredArgsConstructor
public class SearchClientHandler {
    private final SearchClientUseCase searchClientParametersUseCase;
    private final ClassTimerLoggingUseCase useCase;

    public Mono<ServerResponse> searchClient(ServerRequest request) {
        // 1. Iniciar el timer al inicio
        useCase.initializeTimer();
        
        // 2. Procesar normalmente sin delay en el inicio
        return HeadersValidatorSearchParametersClient.validateHeaders(request)
            .flatMap(contextData -> TransformRequest.fromRequest(request, contextData)
                // 3. Registrar clase después de validar headers
                .doOnNext(ignore -> useCase.registerClassName(
                    "co.com.bancolombia.api.coustumerservice.client.search.application.handler.SearchClientHandler"))
                .flatMap(searchClientIdentification -> callUseCase(searchClientIdentification, contextData))
                // 4. Registrar clase después de llamar use case
                .doOnNext(ignore -> useCase.registerClassName(
                    "co.com.bancolombia.api.coustumerservice.client.search.application.SearchClientUseCase"))
                .flatMap(searchClient -> buildResponse(searchClient, contextData, request)))
            // 5. Manejar errores
            .doOnError(error -> {
                useCase.cancelTimer();  // Cancelar si hay error
            })
            .onErrorResume(error -> {
                // Retornar error al cliente
                return ServerResponse.status(500).bodyValue("Error en búsqueda");
            });
    }
    
    // ... resto del código
}
```

### Paso 5: Registrar Clases Adicionales

Si tienes más validadores o procesadores, registra cada uno:

```java
.doOnNext(contextData -> {
    useCase.registerClassName("com.example.HeadersValidator");
})
.flatMap(contextData -> TransformRequest.fromRequest(request, contextData)
    .doOnNext(ignore -> {
        useCase.registerClassName("com.example.TransformRequest");
    })
    .flatMap(searchClientIdentification -> callUseCase(searchClientIdentification, contextData)
        .doOnNext(ignore -> {
            useCase.registerClassName("com.example.SearchClientUseCase");
        })
    )
)
```

### Paso 6: Limpiar y Construir

```bash
./gradlew clean build

# Si hay problemas, invalidar caches:
# En IntelliJ: File → Invalidate Caches → Invalidate and Restart
```

---

## 🚀 Ejecutar la Aplicación

```bash
./gradlew bootRun
```

O desde IntelliJ:
- Click derecho en el proyecto
- **Run** → **'Application'**

---

## 📊 Resultado Esperado

Cuando hagas una solicitud a `/api/procesar`, después de 15 segundos verás en los logs un entry ECS similar a:

```json
{
  "message-id": "550e8400-e29b-41d4-a716-446655440000",
  "date": "05/10/2026 12:30:45:1234",
  "service": "ecs-logs-reactive-test",
  "consumer": "ClassTimerLogger",
  "level": "INFO",
  "additionalInfo": {
    "method": "TIMER",
    "uri": "internal://timer/class-accumulator",
    "requestBody": {
      "classes": "co.com.bancolombia.api.coustomerservice.client.search.application.handler.SearchClientHandler -> co.com.bancolombia.api.coustomerservice.client.search.application.SearchClientUseCase"
    },
    "responseResult": "TIMEOUT",
    "responseCode": "200"
  }
}
```

---

## ✅ Checklist de Validación

- [ ] Dependencia `ecs-reactive:2.1.47` agregada en `build.gradle`
- [ ] Ejecutado `./gradlew clean build` exitosamente
- [ ] `spring.application.name` configurado en `application.yml`
- [ ] `ClassTimerLoggingUseCase` inyectado en `SearchClientHandler`
- [ ] Llamada a `useCase.initializeTimer()` al inicio del método
- [ ] Llamadas a `useCase.registerClassName()` en puntos clave
- [ ] Manejo de errores con `doOnError` y `useCase.cancelTimer()`
- [ ] Aplicación inicia sin errores
- [ ] Los logs ECS aparecen después del timeout

---

## 🔧 Troubleshooting

### Error: "No qualifying bean of type 'ClassTimerLoggingUseCase'"

**Solución:**
1. Verificar que la dependencia está en `build.gradle`
2. Ejecutar `./gradlew clean build`
3. Invalidar caches del IDE (File → Invalidate Caches → Invalidate and Restart)
4. Reiniciar la aplicación

### El timer se cancela automáticamente

**Solución:**
```java
.doOnError(error -> {
    log.error("Error en búsqueda", error);
    useCase.cancelTimer();
})
```

### Los logs ECS no aparecen

**Verificar:**
1. Que el timeout esté vencido (15 segundos por defecto)
2. Que se registró al menos una clase
3. Que los logs están en nivel INFO o menor

---

## 📝 Estructura Final del Proyecto

```
ecs_logs_reactive_test/
├─ infrastructure/
│  └─ entry-points/
│     └─ reactive-web/
│        ├─ build.gradle (✓ con ecs-reactive)
│        ├─ src/main/resources/
│        │  └─ application.yml (✓ configurado)
│        └─ src/main/java/
│           └─ co/com/bancolombia/api/.../
│              └─ SearchClientHandler.java (✓ integrado)
```

---

## 🎯 Próximos Pasos

1. ✅ Compilar: `./gradlew clean build`
2. ✅ Ejecutar: `./gradlew bootRun`
3. ✅ Probar: Hacer una solicitud POST a `/api/procesar`
4. ✅ Verificar: Ver los logs ECS después de 15 segundos
5. ✅ Ajustar: Registrar más clases si es necesario

---

## 📞 Soporte

Para más información:
- Ver [`TROUBLESHOOTING.md`](TROUBLESHOOTING.md)
- Ver [`GUIA_CLASS_TIMER_LOGGER.md`](GUIA_CLASS_TIMER_LOGGER.md)
- Ver ejemplos en [`docs/ejemplos/`](ejemplos/)


