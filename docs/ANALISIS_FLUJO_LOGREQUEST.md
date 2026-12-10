# 📊 ANÁLISIS - En qué momento se llega al logRequest de ReactiveLogsHandler

## 🔄 FLUJO COMPLETO DE UNA PETICIÓN HTTP

### 1️⃣ PETICIÓN LLEGA AL SERVIDOR

```
Cliente hace petición HTTP
    ↓
POST /api/procesar
Content-Type: application/json
{...body...}
```

---

### 2️⃣ SPRING WEBFLUX INTERCEPTA LA PETICIÓN

```
Spring Web Filter Chain inicia
    ↓
ReactiveLogsHandler.filter() es llamado
    (es el primer filter - @Order(Integer.MIN_VALUE))
```

---

### 3️⃣ DENTRO DE ReactiveLogsHandler.filter()

**Líneas 59-75 del archivo:**

```java
@Override
@NonNull
public Mono<Void> filter(@NonNull ServerWebExchange exchange, @NonNull WebFilterChain chain) {
    // 1. Resolver messageId
    String messageId = messageIdMngUseCase.resolveFromHeaders(
            extractRequestHeaders(exchange), ecsPropertiesConfig.getAllowRequestHeaders());
    
    // 2. Guardar messageId en contexto
    if (messageId != null) {
        exchange.getAttributes().put(ContextECS.KEY_MESSAGE_ID, messageId);
    }
    
    // 3. Crear LogRequest base
    LogRequest baseLogRequest = new LogRequest();
    baseLogRequest.setMessageId(messageId);
    
    // 4. Inicializar timer si está habilitado
    if (Boolean.TRUE.equals(enableClassTimerLogger) && timerLoggingUseCase != null) {
        timerLoggingUseCase.initializeTimer();
    }
    
    // 5. Construir cadena del filtro
    return buildFilterChain(exchange, chain)
            .contextWrite(ctx -> writeMessageIdToContext(ctx, messageId));
}
```

**En este punto:**
- ✅ Se resuelve el messageId
- ✅ Se crea un `baseLogRequest` básico
- ✅ Se inicia el timer
- ✅ Se llama a `buildFilterChain()`

---

### 4️⃣ DENTRO DE buildFilterChain()

**Líneas 78-115 del archivo:**

```java
private Mono<Void> buildFilterChain(ServerWebExchange exchange, WebFilterChain chain) {
    // 1. Validar si se debe loguear
    if (!printReqRespOnErrorOnlyActive
            && Boolean.FALSE.equals(showRequestLogs)
            && Boolean.FALSE.equals(showResponseLogs)) {
        return chain.filter(exchange);  // ← Retorna sin loguear
    }
    
    // 2. Validar si el path está excluido
    String path = exchange.getRequest().getURI().getPath();
    if (HandlerHelper.isPathExcluded(path, ecsPropertiesConfig.getExcludedPaths())) {
        return chain.filter(exchange);  // ← Retorna sin loguear
    }
    
    // 3. Decorar request y response para capturar el body
    var bufferFactory = new DefaultDataBufferFactory();
    var decoratedRequest = new RequestLoggingDecorator(
        exchange.getRequest(), bufferFactory);
    var decoratedResponse = new ResponseLoggingDecorator(
        exchange.getResponse(), bufferFactory);
    
    // 4. Crear un ServerWebExchange mutado con los decoradores
    ServerWebExchange mutatedExchange = exchange
        .mutate()
        .request(decoratedRequest)
        .response(decoratedResponse)
        .build();
    
    // 5. Procesar la cadena y registrar log
    return chain.filter(mutatedExchange)
            .then(Mono.defer(() -> logRequestOrError(decoratedRequest, decoratedResponse)
                    .subscribeOn(Schedulers.boundedElastic())))
            .onErrorResume(error -> logError(error, decoratedRequest)
                    .subscribeOn(Schedulers.boundedElastic())
                    .then(Mono.error(error)));
}
```

**En este punto:**
- ✅ Se valida si se debe loguear
- ✅ Se decora request y response para capturar bodies
- ✅ Se envía la petición al siguiente filtro
- ✅ **DESPUÉS** de que la petición retorna, se llama a `logRequestOrError()`

---

### 5️⃣ LA PETICIÓN VIAJA A TRAVÉS DE LOS FILTROS Y LLEGA AL CONTROLADOR

```
ReactiveLogsHandler.filter()
    ↓
chain.filter(mutatedExchange)
    ↓
Otros filtros de Spring
    ↓
Tu Controlador (@PostMapping("/procesar"))
    ↓
Lógica de negocio (Servicios, etc.)
    ↓
Response se retorna
```

**Mientras esto sucede:**
- El `logRequest` aún NO ha sido creado
- El timer está corriendo en background
- El cliente NO espera el log

---

### 6️⃣ **AQUÍ COMIENZA LA MAGIA** - La petición retorna

Cuando el controlador retorna la respuesta:

```
Response retorna al filtro
    ↓
chain.filter(mutatedExchange) completa
    ↓
.then(Mono.defer(() -> logRequestOrError(...)))
    ↓ ← **ESTE ES EL MOMENTO**
```

---

### 7️⃣ DENTRO DE logRequestOrError()

**Líneas 131-138 del archivo:**

```java
private Mono<Void> logRequestOrError(RequestLoggingDecorator request, ResponseLoggingDecorator response) {
    var status = resolveHttpStatus(response);
    if (status != null && HandlerHelper.isErrorStatusCode(status.value())) {
        return logError(HandlerHelper.buildStatusException(status), request);
    }
    return logRequest(request, response);  // ← Si no hay error
}
```

**Decisión:**
- Si hubo error → llamar a `logError()`
- Si no hay error → llamar a `logRequest()`

---

### 8️⃣ **AQUÍ SE CREA EL logRequest**

**Líneas 140-160 del archivo:**

```java
private Mono<Void> logRequest(RequestLoggingDecorator request, ResponseLoggingDecorator response) {
    if (printReqRespOnErrorOnlyActive) {
        return Mono.empty();
    }

    // ← AQUÍ SE CREA EL LogRequest
    var logRequest = new LogRequest();  // Línea 147
    setRequestParameters(request, logRequest);
    applyContextMessageId(logRequest);

    Mono<Void> requestBodyMono = getRequestBodyMono(request, logRequest);
    Mono<Void> responseBodyMono = getResponseBodyMono(response, logRequest);

    System.out.println("ReactiveLogsHandler: Logging request and response for path: " + logRequest.getUrl());
    timerLoggingUseCase.setRequestInfo(logRequest);  // ← PASAR AL TIMER

    return Mono.when(requestBodyMono, responseBodyMono)
            .then(Mono.defer(() -> EcsReactiveLogger.build(logRequest, ecsPropertiesConfig.getServiceName())
                    .subscribeOn(Schedulers.boundedElastic())));
}
```

**En este momento:**
- ✅ Se crea un nuevo `LogRequest` (no el `baseLogRequest` inicial)
- ✅ Se llenan todos los parámetros del request
- ✅ Se limpian/sanitizan datos sensibles
- ✅ Se pasa al timer con `setRequestInfo(logRequest)`
- ✅ Se registra el log ECS

---

## 🎯 LÍNEA DE TIEMPO COMPLETA

```
TIEMPO (T)  │ EVENTO                                          │ ESTADO DEL logRequest
────────────┼─────────────────────────────────────────────────┼──────────────────────
T + 0ms     │ Petición llega                                   │ No existe
            │                                                  │
T + 1ms     │ filter() ejecuta                                │ baseLogRequest creado
            │ - Resuelve messageId                             │ (solo messageId)
            │ - Inicia timer                                  │
            │                                                  │
T + 2ms     │ buildFilterChain() ejecuta                      │ Aún no el logRequest
            │ - Decora request/response                       │
            │ - Envía al siguiente filtro                     │
            │                                                  │
T + 3ms     │ Otros filtros procesan                          │ Aún no existe
            │                                                  │
T + 10ms    │ Llega al Controlador                            │ Aún no existe
            │ Tu lógica de negocio se ejecuta                 │
            │                                                  │
T + 50ms    │ Controller retorna Response                     │ Aún no existe
            │                                                  │
T + 51ms    │ chain.filter() completa                         │ Aún no existe
            │ .then() se ejecuta                              │
            │                                                  │
T + 52ms    │ logRequestOrError() se llama                    │ Aún no existe
            │                                                  │
T + 53ms    │ logRequest() se llama                           │ Aún no existe
            │                                                  │
T + 54ms    │ *** logRequest = new LogRequest() ***           │ ✅ AQUÍ SE CREA
            │ Se llenan parámetros                            │
            │ Se limpia data sensible                         │
            │ Se pasa al timer                                │
            │ Se registra log ECS                             │
            │                                                  │
T + 55ms    │ Response se envía al cliente                    │ ✅ DISPONIBLE EN TIMER
            │                                                  │
T + 10,000ms│ (En background)                                 │
            │ Timer vence                                     │
            │ Usa logRequest guardado                         │
            │ Incluye clases acumuladas                       │
            │ Registra log ECS final                          │ ✅ USADO AQUÍ
```

---

## 🔑 PUNTOS CLAVE

### ❌ ANTES de que se cree el `logRequest`
- El cliente ya recibió la response (en T + 55ms aproximadamente)
- El timer está corriendo en background
- No hay acceso a los detalles del request aún

### ✅ CUANDO se crea el `logRequest`
- **DESPUÉS** de que el controlador retorna
- **DESPUÉS** de que `buildFilterChain()` completa
- **EN** el método `logRequest()` línea 147
- En ese momento se capturan:
  - Método HTTP
  - URI/URL
  - Headers
  - Body del request
  - Status code
  - Response body

### 💾 QUÉ SUCEDE CON EL `logRequest`
1. Se crea con toda la información
2. Se pasa al timer: `timerLoggingUseCase.setRequestInfo(logRequest)`
3. El timer lo guarda en su campo `requestInfo`
4. El timer lo usa cuando vence (10 segundos después)
5. Se incluye en el log ECS final

---

## 📊 DIAGRAMA DE FLUJO VISUAL

```
┌─────────────────────────────────────────────────────────────────┐
│                      PETICIÓN HTTP LLEGA                         │
└────────────────────────────┬────────────────────────────────────┘
                             │
                             ▼
        ┌────────────────────────────────────────┐
        │   ReactiveLogsHandler.filter()         │
        │   - Resuelve messageId                  │
        │   - Crea baseLogRequest (básico)       │
        │   - Inicia timer                        │
        └────────────────┬─────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────┐
        │   buildFilterChain()                    │
        │   - Decora request/response             │
        │   - chain.filter(mutatedExchange)       │
        └────────────────┬─────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────┐
        │   Otros filtros de Spring               │
        │   + Tu Controlador                      │
        │   + Lógica de negocio                   │
        │   + Se retorna Response                 │
        └────────────────┬─────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────┐
        │   .then(logRequestOrError())            │
        │   ├─ logRequestOrError() decide         │
        │   └─ Llama logRequest() si NO hay error │
        └────────────────┬─────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────┐
        │   logRequest()                          │
        │   ┌───────────────────────────────────┐ │
        │   │ var logRequest = new LogRequest() │ │ ← AQUÍ SE CREA
        │   ├───────────────────────────────────┤ │
        │   │ setRequestParameters()            │ │
        │   ├───────────────────────────────────┤ │
        │   │ applyContextMessageId()           │ │
        │   ├───────────────────────────────────┤ │
        │   │ getRequestBodyMono()              │ │
        │   ├───────────────────────────────────┤ │
        │   │ getResponseBodyMono()             │ │
        │   ├───────────────────────────────────┤ │
        │   │ setRequestInfo(logRequest) ──────────── AL TIMER
        │   ├───────────────────────────────────┤ │
        │   │ EcsReactiveLogger.build()         │ │
        │   └───────────────────────────────────┘ │
        └────────────────┬─────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────┐
        │   Response se envía al cliente           │
        │   (Sin esperar el log)                   │
        └────────────────┬─────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────┐
        │   [En background - Timer corriendo]     │
        │                                         │
        │   Después de 10 segundos...            │
        │   ├─ Timer vence                       │
        │   ├─ Usa logRequest guardado           │
        │   ├─ Agrega clases acumuladas          │
        │   └─ Registra log ECS final            │
        └────────────────────────────────────────┘
```

---

## 📋 RESUMEN

| Pregunta | Respuesta |
|----------|-----------|
| **¿Cuándo se crea el logRequest?** | Después de que el controlador retorna, en `logRequest()` línea 147 |
| **¿Dónde se crea?** | En el método `logRequest()` de `ReactiveLogsHandler` |
| **¿Qué contiene en ese momento?** | Todos los detalles: método, URL, headers, body, status code |
| **¿Cuándo se pasa al timer?** | Inmediatamente después de crearlo: `timerLoggingUseCase.setRequestInfo(logRequest)` |
| **¿Cuándo se usa en el log final?** | 10 segundos después, cuando vence el timer |
| **¿Bloquea al cliente?** | ❌ No, el cliente ya recibió la response |


