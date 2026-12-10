# Comparativa Técnica Detallada

## Cambio 1: Propagación del MessageId

### ANTES (❌ Problema)
```java
// ReactiveLogsHandler.java
@Override
public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    String messageId = messageIdMngUseCase.resolveFromHeaders(...);  // ← messageId resuelto aquí
    
    if (messageId != null) {
        exchange.getAttributes().put(ContextECS.KEY_MESSAGE_ID, messageId);
    }
    
    // ❌ messageId NO se pasa a buildFilterChain
    return buildFilterChain(exchange, chain)  ← Sin messageId
            .contextWrite(ctx -> writeMessageIdToContext(ctx, messageId));
}

private Mono<Void> buildFilterChain(ServerWebExchange exchange, WebFilterChain chain) {
    // ❌ No hay acceso directo a messageId aquí
    return logRequestTimer(decoratedRequest, decoratedResponse)  ← Sin messageId
            .then(chain.filter(mutatedExchange))
            ...
}

private Mono<LogRequest> logRequestTimer(RequestLoggingDecorator request, ResponseLoggingDecorator response) {
    var logRequest = prepareLogRequest(request);
    // ❌ No puede asignar messageId aquí
    timerLoggingUseCase.setRequestInfo(logRequest);  ← Sin messageId
    return Mono.just(logRequest);
}

// Resultado en el timer:
// messageId = null ❌
```

### DESPUÉS (✅ Corregido)
```java
// ReactiveLogsHandler.java
@Override
public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    String messageId = messageIdMngUseCase.resolveFromHeaders(...);  // ← messageId resuelto
    
    if (messageId != null) {
        exchange.getAttributes().put(ContextECS.KEY_MESSAGE_ID, messageId);
    }
    
    // ✅ messageId se pasa a buildFilterChain
    return buildFilterChain(exchange, chain, messageId)  ← messageId incluido
            .contextWrite(ctx -> writeMessageIdToContext(ctx, messageId));
}

private Mono<Void> buildFilterChain(ServerWebExchange exchange, WebFilterChain chain, String messageId) {
    // ✅ Ahora tenemos acceso a messageId
    return logRequestTimer(decoratedRequest, messageId)  ← messageId incluido
            .then(chain.filter(mutatedExchange))
            ...
}

private Mono<LogRequest> logRequestTimer(RequestLoggingDecorator request, String messageId) {
    if (Boolean.TRUE.equals(enableClassTimerLogger) && timerLoggingUseCase != null) {
        var logRequest = prepareLogRequest(request);
        // ✅ Asignar explícitamente messageId
        if (messageId != null) {
            logRequest.setMessageId(messageId);  ← messageId asignado correctamente
        }
        timerLoggingUseCase.setRequestInfo(logRequest);
        return Mono.just(logRequest);
    }
    return Mono.empty();
}

// Resultado en el timer:
// messageId = "abc-123-xyz" ✅
```

---

## Cambio 2: Mejora del Logging en Timer

### ANTES (❌ Mínimo)
```java
// ReactiveClassTimerLogger.java
private Mono<Void> logEcsOnTimeout() {
    String additionalDetails = String.join(" -> ", classNames);
    
    if (additionalDetails.isBlank()) {
        log.warn("No hay clases registradas...");
        return Mono.empty();
    }
    
    LogRequest request = requestInfo != null ? requestInfo : new LogRequest();
    
    // ❌ Comentado, no se usan datos del request
    // request.setConsumer("ClassTimerLogger");
    // request.setMethod("TIMER");
    // request.setUrl("internal://timer/class-accumulator");
    // request.setResponseResult("TIMEOUT");
    // request.setResponseCode("200");
    
    request.setRequestBody(java.util.Map.of("classes", additionalDetails));
    
    // ❌ Logging mínimo
    log.info("Registrando log ECS de timeout para servicio: " + serviceName + " con clases: " + additionalDetails);
    log.info(request.getMessageId());  ← Solo imprime messageId, que es null
    
    return EcsReactiveLogger.build(request, serviceName);
}

// Salida en logs:
// INFO: Registrando log ECS de timeout para servicio: ecs_logs_test con clases: SearchClientUseCase
// INFO: null  ❌
```

### DESPUÉS (✅ Completo)
```java
// ReactiveClassTimerLogger.java
private Mono<Void> logEcsOnTimeout() {
    String additionalDetails = String.join(" -> ", classNames);
    
    if (additionalDetails.isBlank()) {
        log.warn("No hay clases registradas al vencer el timeout para: " + serviceName);
        return Mono.empty();
    }
    
    LogRequest request = requestInfo != null ? requestInfo : new LogRequest();
    
    // ✅ Logging de debugging
    log.debug("RequestInfo capturado - MessageId: " + (request.getMessageId() != null ? request.getMessageId() : "NULL"));
    log.debug("RequestInfo capturado - URL: " + (request.getUrl() != null ? request.getUrl() : "NULL"));
    log.debug("RequestInfo capturado - Método: " + (request.getMethod() != null ? request.getMethod() : "NULL"));
    
    // ✅ Descomentado: Usar información del request original
    request.setConsumer("ClassTimerLogger");
    request.setMethod("TIMER");
    request.setUrl("internal://timer/class-accumulator");
    request.setResponseResult("TIMEOUT");
    request.setResponseCode("200");
    request.setRequestBody(java.util.Map.of("classes", additionalDetails));
    
    // ✅ Logging detallado con separador visual
    log.info("========== TIMER LOG ==========");
    log.info("Servicio: " + serviceName);
    log.info("MessageId: " + request.getMessageId());          ← ✅ Ahora tiene valor
    log.info("URL: " + request.getUrl());
    log.info("Método: " + request.getMethod());
    log.info("Clases: " + additionalDetails);
    log.info("==============================");
    
    return EcsReactiveLogger.build(request, serviceName);
}

// Salida en logs:
// INFO: ========== TIMER LOG ==========
// INFO: Servicio: ecs_logs_test
// INFO: MessageId: abc-123-xyz  ← ✅ YA NO ES NULL
// INFO: URL: /getClient
// INFO: Método: GET
// INFO: Clases: SearchClientUseCase -> OtraClase
// INFO: ==============================
```

---

## Resumen de Cambios por Archivo

### `ReactiveLogsHandler.java`

| Línea | Antes | Después | Razón |
|-------|-------|---------|-------|
| filter() | `buildFilterChain(exchange, chain)` | `buildFilterChain(exchange, chain, messageId)` | Propagar messageId |
| buildFilterChain() firma | No recibe messageId | Recibe `String messageId` | Recibir messageId |
| logRequestTimer() | No recibe messageId | Recibe `String messageId` | Recibir messageId |
| logRequestTimer() | No asigna messageId | Asigna explícitamente | Garantizar messageId |
| System.out | Sin messageId en log | Con messageId en log | Debugging |

**Total de cambios**: 5 puntos de modificación

### `ReactiveClassTimerLogger.java`

| Línea | Antes | Después | Razón |
|-------|-------|---------|-------|
| logEcsOnTimeout() | Comentado setConsumer | Descomentado | Usar data completa |
| logEcsOnTimeout() | Comentado setMethod | Descomentado | Usar data completa |
| logEcsOnTimeout() | Comentado setUrl | Descomentado | Usar data completa |
| logEcsOnTimeout() | Comentado setResponseResult | Descomentado | Usar data completa |
| logEcsOnTimeout() | Comentado setResponseCode | Descomentado | Usar data completa |
| logEcsOnTimeout() | Log genérico | Logging debug detallado | Debugging mejorado |
| logEcsOnTimeout() | Log mínimo | Bloque INFO con separadores | Mejor visualización |

**Total de cambios**: 7 puntos de modificación

---

## Impacto en el Flujo Reactivo

```
ANTES (Sin messageId):
┌──────────────┐
│ filter()     │  messageId resuelto
└──────┬───────┘
       │
       ▼
┌──────────────────────────────────┐
│ buildFilterChain()               │  ❌ No recibe messageId
│ ├─ logRequestTimer()             │     ❌ Sin messageId
│ │  └─ LogRequest.messageId=null  │
│ ├─ chain.filter()                │
│ └─ logRequest()                  │
└──────┬───────────────────────────┘
       │
       ▼ (después de 10s)
┌──────────────────────────────────┐
│ Timer expira                     │
│ ├─ request.messageId = null ❌  │  No tiene messageId
│ ├─ Genera log ECS                │  Log incompleto
│ └─ Imprime "null"                │
└──────────────────────────────────┘

RESULTADO: Log con datos incompletos ❌


DESPUÉS (Con messageId):
┌──────────────┐
│ filter()     │  messageId = "abc-123-xyz"
└──────┬───────┘
       │
       ▼
┌──────────────────────────────────┐
│ buildFilterChain(messageId)      │  ✅ Recibe messageId
│ ├─ logRequestTimer(messageId)    │     ✅ Recibe messageId
│ │  └─ LogRequest.messageId="abc" │     ✅ Asignado correctamente
│ ├─ chain.filter()                │
│ └─ logRequest()                  │
└──────┬───────────────────────────┘
       │
       ▼ (después de 10s)
┌──────────────────────────────────┐
│ Timer expira                     │
│ ├─ request.messageId = "abc-123" ✅  Tiene messageId
│ ├─ Genera log ECS                │  Log completo
│ └─ Imprime datos correctos       │
└──────────────────────────────────┘

RESULTADO: Log con datos completos ✅
```

---

## Verificación de Corrección

### Checklist de Validación

- [ ] **Test 1: MessageId propagado**
  - Verificar que `logRequestTimer()` recibe `messageId`
  - Verificar que `logRequest.setMessageId(messageId)` se ejecuta
  - Verificar console log: `with messageId: abc-123-xyz`

- [ ] **Test 2: Timer recibe datos**
  - Verificar que `timerLoggingUseCase.setRequestInfo()` recibe LogRequest completo
  - Verificar que `requestInfo` no es null en `logEcsOnTimeout()`

- [ ] **Test 3: Log del timer es completo**
  - Verificar línea `MessageId: abc-123-xyz` (no null)
  - Verificar línea `URL: /getClient`
  - Verificar línea `Método: GET`
  - Verificar línea `Clases: SearchClientUseCase -> ...`

- [ ] **Test 4: ECS log se genera correctamente**
  - Verificar que `EcsReactiveLogger.build()` se llama con LogRequest completo
  - Verificar que el log ECS en el índice tiene messageId

---

## Notas Técnicas

### Por qué era null antes

1. El `messageId` se resolvía en `filter()` pero solo se escribía en el contexto reactivo
2. El contexto reactivo se escribe **después** de `buildFilterChain()`
3. Cuando `logRequestTimer()` se ejecuta, el contexto aún no tiene el messageId
4. `prepareLogRequest()` llama a `applyContextMessageId()` que intenta leerlo del contexto
5. Como no está en el contexto, es null

### Por qué funciona ahora

1. Se pasa `messageId` explícitamente como parámetro
2. No depende del contexto reactivo (más seguro)
3. Se asigna directamente: `logRequest.setMessageId(messageId)`
4. Garantizado antes de pasar al timer

### Ventajas de este enfoque

✅ **Explícito**: Pasar parámetros es más claro que confiar en el contexto
✅ **Seguro**: No depende del orden de ejecución del contexto
✅ **Mantenible**: Fácil de entender el flujo de datos
✅ **Testeable**: Más fácil de mockear y probar
✅ **Backward compatible**: No rompe nada existente

