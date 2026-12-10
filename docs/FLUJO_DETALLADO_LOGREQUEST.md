# 🔍 FLUJO DETALLADO - Paso a Paso en el Código

## 📝 EL RECORRIDO EXACTO DE UNA PETICIÓN

### PASO 1: Petición llega a filter()
```java
// Línea 59-75
public Mono<Void> filter(@NonNull ServerWebExchange exchange, @NonNull WebFilterChain chain) {
    String messageId = messageIdMngUseCase.resolveFromHeaders(...);  // ← Línea 61-62
    
    if (messageId != null) {
        exchange.getAttributes().put(ContextECS.KEY_MESSAGE_ID, messageId);  // Línea 65-66
    }
    
    // Crear LogRequest BÁSICO (solo messageId)
    LogRequest baseLogRequest = new LogRequest();  // ← Línea 69
    baseLogRequest.setMessageId(messageId);        // Línea 70
    
    // Iniciar timer
    if (Boolean.TRUE.equals(enableClassTimerLogger) && timerLoggingUseCase != null) {
        timerLoggingUseCase.initializeTimer();  // ← Línea 73-74: TIMER INICIA AQUÍ
    }
    
    return buildFilterChain(exchange, chain)  // ← Línea 75: CONTINUAR AL SIGUIENTE PASO
            .contextWrite(ctx -> writeMessageIdToContext(ctx, messageId));
}
```

**En este punto:**
- ✅ Se resuelve el `messageId`
- ✅ Se crea `baseLogRequest` muy básico (solo tiene messageId)
- ✅ Se INICIA el TIMER (comienza a correr en background)
- ⏭️ Se llama a `buildFilterChain()`

---

### PASO 2: buildFilterChain() prepara decoradores
```java
// Línea 78-115
private Mono<Void> buildFilterChain(ServerWebExchange exchange, WebFilterChain chain) {
    // Validar si debe loguear
    if (!printReqRespOnErrorOnlyActive
            && Boolean.FALSE.equals(showRequestLogs)
            && Boolean.FALSE.equals(showResponseLogs)) {
        return chain.filter(exchange);  // ← Si no debe loguear, retorna sin continuar
    }
    
    // Validar si path está excluido
    String path = exchange.getRequest().getURI().getPath();
    if (HandlerHelper.isPathExcluded(path, ecsPropertiesConfig.getExcludedPaths())) {
        return chain.filter(exchange);  // ← Si está excluido, retorna
    }
    
    // CREAR DECORADORES para capturar datos
    var bufferFactory = new DefaultDataBufferFactory();
    var decoratedRequest = new RequestLoggingDecorator(  // ← Línea 95
        exchange.getRequest(), bufferFactory);
    var decoratedResponse = new ResponseLoggingDecorator(  // ← Línea 98
        exchange.getResponse(), bufferFactory);
    
    // MUTAR el exchange con los decoradores
    ServerWebExchange mutatedExchange = exchange.mutate()  // ← Línea 101
        .request(decoratedRequest)
        .response(decoratedResponse)
        .build();
    
    // ENVIAR AL SIGUIENTE FILTRO/CONTROLADOR
    return chain.filter(mutatedExchange)  // ← Línea 108: AQUÍ VA AL CONTROLADOR
            .then(Mono.defer(() -> logRequestOrError(decoratedRequest, decoratedResponse)
                    .subscribeOn(Schedulers.boundedElastic())))  // ← Después que retorna
            .onErrorResume(error -> logError(error, decoratedRequest)
                    .subscribeOn(Schedulers.boundedElastic())
                    .then(Mono.error(error)));
}
```

**En este punto:**
- ✅ Se decoran request y response para capturar bodies
- ✅ Se crea un ServerWebExchange mutado
- ✅ Se envía al siguiente filtro/controlador
- ✅ Se PREPARA para llamar a `logRequestOrError()` cuando retorne

---

### PASO 3: La petición viaja a través del chain
```
chain.filter(mutatedExchange)  ← Línea 108
    ↓
[Otros filtros de Spring]
    ↓
[Tu Controlador se ejecuta]
    ↓
[Lógica de negocio]
    ↓
[Response se prepara]
    ↓
[Response se retorna al filtro]
```

**MIENTRAS ESTO SUCEDE:**
- ⏱️ El timer está contando (10 segundos)
- 📝 El `logRequest` COMPLETO aún NO existe
- 👤 El cliente está esperando la response

---

### PASO 4: Response retorna, .then() se ejecuta
```java
// Línea 108-114
return chain.filter(mutatedExchange)
        .then(Mono.defer(() -> logRequestOrError(decoratedRequest, decoratedResponse)  // ← AQUÍ
                .subscribeOn(Schedulers.boundedElastic())))
        .onErrorResume(error -> logError(error, decoratedRequest)
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.error(error)));
```

**En este punto:**
- ✅ El controlador ya retornó
- ✅ Response está lista
- ⏭️ Se llama a `logRequestOrError()`

---

### PASO 5: logRequestOrError() decide qué hacer
```java
// Línea 131-138
private Mono<Void> logRequestOrError(RequestLoggingDecorator request, ResponseLoggingDecorator response) {
    var status = resolveHttpStatus(response);  // ← Línea 133
    if (status != null && HandlerHelper.isErrorStatusCode(status.value())) {  // Línea 134
        return logError(HandlerHelper.buildStatusException(status), request);  // ← Si hay error
    }
    return logRequest(request, response);  // ← Línea 137: Si NO hay error, AQUÍ VA
}
```

**En este punto:**
- ✅ Se verifica si hubo error
- ✅ Se decide si llamar a `logError()` o `logRequest()`
- ⏭️ En caso normal: se llama a `logRequest()`

---

### PASO 6: **AQUÍ SE CREA EL logRequest COMPLETO**
```java
// Línea 140-160
private Mono<Void> logRequest(RequestLoggingDecorator request, ResponseLoggingDecorator response) {
    if (printReqRespOnErrorOnlyActive) {
        return Mono.empty();
    }

    // ███████████████████████████████████████
    // ███  AQUÍ SE CREA EL LogRequest REAL  ███
    // ███████████████████████████████████████
    var logRequest = new LogRequest();  // ← LÍNEA 147: SE CREA AQUÍ
    
    // LLENAR PARÁMETROS DEL REQUEST
    setRequestParameters(request, logRequest);  // ← Línea 148: Método, URL, headers
    applyContextMessageId(logRequest);           // ← Línea 149: MessageId
    
    // LEER BODIES
    Mono<Void> requestBodyMono = getRequestBodyMono(request, logRequest);  // ← Línea 151
    Mono<Void> responseBodyMono = getResponseBodyMono(response, logRequest);  // ← Línea 152
    
    // DEBUG LOG
    System.out.println("ReactiveLogsHandler: Logging request and response for path: " + logRequest.getUrl());
    
    // ███████████████████████████████████████
    // ███  PASAR AL TIMER                   ███
    // ███████████████████████████████████████
    timerLoggingUseCase.setRequestInfo(logRequest);  // ← LÍNEA 158: PASA AL TIMER
    
    // REGISTRAR LOG ECS INMEDIATAMENTE
    return Mono.when(requestBodyMono, responseBodyMono)
            .then(Mono.defer(() -> EcsReactiveLogger.build(logRequest, ecsPropertiesConfig.getServiceName())
                    .subscribeOn(Schedulers.boundedElastic())));
}
```

**EN ESTE MOMENTO (Línea 147):**
- ✅ Se crea un `NEW LogRequest()` (diferente del baseLogRequest inicial)
- ✅ Se llenan TODOS los parámetros:
  - Método HTTP (GET, POST, etc.)
  - URL/Path del request
  - Headers (sanitizados)
  - Body del request (sanitizado)
  - MessageId
- ✅ Se pasa al timer con `setRequestInfo()` (Línea 158)
- ✅ El timer guarda este objeto
- ✅ Se registra un log ECS inmediatamente

---

### PASO 7: Response se envía al cliente
```
Después de que logRequest() completa:
    ↓
Mono<Void> se completa
    ↓
Response se envía al cliente
    ↓
Cliente recibe respuesta (sin esperar el log)
    ↓
Filter chain termina
```

**En este punto:**
- ✅ Cliente ya tiene su response
- ✅ Timer tiene el `logRequest` guardado
- ✅ Timer está esperando 10 segundos

---

### PASO 8: Timer vence (después de 10 segundos)
```
[EN BACKGROUND - THREAD SEPARADO]

10 segundos después...
    ↓
Timer vence
    ↓
ReactiveClassTimerLogger.logEcsOnTimeout() se ejecuta
    ↓
usa el logRequest guardado:
    LogRequest request = requestInfo != null ? requestInfo : new LogRequest();
    ↓
Agrega las clases acumuladas:
    String additionalDetails = String.join(" -> ", classNames);
    ↓
Registra log ECS FINAL con:
    - Toda la info del request (del logRequest)
    - Las clases acumuladas
    - Información del timer
    ↓
Log ECS impreso en los logs
```

---

## 📊 COMPARACIÓN: baseLogRequest vs logRequest

### baseLogRequest (Línea 69)
```java
LogRequest baseLogRequest = new LogRequest();
baseLogRequest.setMessageId(messageId);
```
- ✅ Creado muy temprano (en filter())
- ✅ Solo contiene messageId
- ❌ No tiene método, URL, headers, body
- ⚠️ Este no se usa finalmente en el log

### logRequest (Línea 147)
```java
var logRequest = new LogRequest();
setRequestParameters(request, logRequest);        // Método, URL, headers
applyContextMessageId(logRequest);                // MessageId
getRequestBodyMono(request, logRequest);         // Body del request
getResponseBodyMono(response, logRequest);       // Status, response body
```
- ✅ Creado después que el controlador retorna
- ✅ Contiene TODA la información del request/response
- ✅ Se pasa al timer
- ✅ Este SÍ se usa en el log final

---

## 🎯 RESPUESTA A TU PREGUNTA

**¿En qué momento de la petición se llega hasta el logRequest?**

### Respuesta:
**Se llega al `logRequest` DESPUÉS de que el controlador retorna la response, específicamente en el método `logRequest()` línea 147, dentro del método `.then(Mono.defer(...))` de `buildFilterChain()`.**

### Más específicamente:
1. La petición llega y `filter()` inicia el timer
2. La petición se envía al controlador
3. El controlador procesa y retorna la response
4. El filtro captura esa response
5. `.then()` se ejecuta
6. `logRequestOrError()` se llama
7. `logRequest()` se llama
8. **AQUÍ se crea el `logRequest` completo** (Línea 147)
9. Se pasa al timer
10. Se registra log ECS
11. Response se envía al cliente

**Total: ~50-100ms desde que llega la petición hasta que se crea el logRequest**

---

## ⏱️ CRONOLOGÍA COMPLETA

```
T +   0ms: Petición llega a filter()
T +   1ms: baseLogRequest creado (solo messageId)
T +   2ms: Timer INICIA
T +   3ms: buildFilterChain() prepara decoradores
T +   4ms: chain.filter() envía al controlador
T +  10ms: Controlador comienza a procesar
T +  45ms: Controlador retorna response
T +  46ms: .then() se ejecuta
T +  47ms: logRequestOrError() se llama
T +  48ms: logRequest() se llama
T +  49ms: ✅ NEW LogRequest() se crea (LÍNEA 147)
T +  50ms: logRequest COMPLETO se pasa al timer
T +  51ms: Log ECS se registra inmediatamente
T +  52ms: Response se envía al cliente ← CLIENTE RECIBE AQUÍ
T +  10,000ms: Timer vence en background
T +  10,050ms: Log ECS final del timer se registra
```


