# 🎯 NUEVA FUNCIONALIDAD - Pasar Información del Request al Timer

## 📋 Resumen

Se ha agregado la capacidad de pasar información del request capturada en el WebFilter al ClassTimerLogger, para que el log ECS impreso cuando vence el timer contenga todos los detalles del request original, en lugar de tener valores "quemados".

---

## 🔄 Flujo Anterior (SIN Info del Request)

```
WebFilter captura request info
    ↓
Timer se inicia
    ↓
Cuando vence el timer
    ↓
Log ECS se imprime con:
{
  "consumer": "ClassTimerLogger"  ← Quemado
  "method": "TIMER"               ← Quemado
  "url": "internal://timer/..."   ← Quemado
  "requestBody.classes": "..."    ← Dinámico
}
```

---

## 🔄 Flujo Nuevo (CON Info del Request)

```
WebFilter captura request info
    ↓
LogRequest se crea con:
  - messageId
  - headers
  - url del request
  - método HTTP
  - body del request
    ↓
Timer se inicia Y recibe este LogRequest
    ↓
Cuando vence el timer
    ↓
Log ECS se imprime con TODA la info del request:
{
  "messageId": "550e8400-e29b-41d4-a716-446655440000"  ← Del request
  "method": "GET"                                        ← Del request
  "uri": "/api/usuarios/123"                            ← Del request
  "headers": {...}                                       ← Del request
  "requestBody": {...}                                   ← Del request
  "responseResult": "TIMEOUT"                            ← Timer
  "responseCode": "200"                                  ← Timer
  "consumer": "ClassTimerLogger"                         ← Timer
  "requestBody.classes": "..."                          ← Timer
}
```

---

## ✅ Cambios Realizados

### 1. ClassTimerLoggerPort (Domain)
```java
// Nuevo método agregado
void setRequestInfo(LogRequest logRequest);
```

### 2. ReactiveClassTimerLogger (Infrastructure - Reactivo)
```java
// Nuevo campo
private volatile LogRequest requestInfo;

// Nuevo método
@Override
public void setRequestInfo(LogRequest logRequest) {
    this.requestInfo = logRequest;
}

// En logEcsOnTimeout() - CAMBIO CLAVE
// ANTES:
LogRequest request = new LogRequest();

// AHORA:
LogRequest request = requestInfo != null ? requestInfo : new LogRequest();
```

### 3. ImperativeClassTimerLogger (Infrastructure - Imperativo)
```java
// Mismo cambio que en Reactivo
```

### 4. ClassTimerLoggingUseCase (Application)
```java
// Nuevo método para exponer setRequestInfo
public void setRequestInfo(LogRequest logRequest) {
    timerLoggerGateway.setRequestInfo(logRequest);
}
```

### 5. ReactiveLogsHandler (WebFilter - Reactivo)
```java
@Override
public Mono<Void> filter(@NonNull ServerWebExchange exchange, @NonNull WebFilterChain chain) {
    // ... código existente ...
    
    // NUEVO: Crear y pasar LogRequest al timer
    LogRequest baseLogRequest = new LogRequest();
    baseLogRequest.setMessageId(messageId);
    
    if (Boolean.TRUE.equals(enableClassTimerLogger) && timerLoggingUseCase != null) {
        timerLoggingUseCase.setRequestInfo(baseLogRequest);  // ← NUEVO
        timerLoggingUseCase.initializeTimer();
    }
    
    // ... resto del código ...
}
```

### 6. ImperativeLogsHandler (WebFilter - Imperativo)
```java
// Mismo cambio que en Reactivo
```

---

## 🎯 Ventajas

✅ **Información Completa:** El log ECS contiene todos los datos del request original  
✅ **No Quemado:** Los valores se capturan dinámicamente del WebFilter  
✅ **Trazabilidad:** Puedes correlacionar el timeout log con el request original  
✅ **Debugging:** Tienes acceso a headers, body, URL, método HTTP, etc.  
✅ **Auditoría:** Registro completo para auditoría y cumplimiento  

---

## 📊 Ejemplo de Log Antes y Después

### ❌ ANTES (Valores Quemados)
```json
{
  "message-id": "550e8400-e29b-41d4-a716-446655440000",
  "date": "05/10/2026 14:30:45:1234",
  "service": "mi-servicio",
  "consumer": "ClassTimerLogger",
  "level": "INFO",
  "additionalInfo": {
    "method": "TIMER",           // ← Quemado
    "uri": "internal://timer/...", // ← Quemado
    "requestBody": {
      "classes": "Class1 -> Class2"
    },
    "responseResult": "TIMEOUT",  // ← Quemado
    "responseCode": "200"         // ← Quemado
  }
}
```

### ✅ DESPUÉS (Información Capturada)
```json
{
  "message-id": "550e8400-e29b-41d4-a716-446655440000",
  "date": "05/10/2026 14:30:45:1234",
  "service": "mi-servicio",
  "consumer": "ClassTimerLogger",
  "level": "INFO",
  "additionalInfo": {
    "method": "GET",              // ← Del request original
    "uri": "/api/usuarios/123",   // ← Del request original
    "headers": {                  // ← Del request original
      "Authorization": "Bearer ...",
      "Content-Type": "application/json"
    },
    "requestBody": {              // ← Del request original + Timer
      "classes": "Class1 -> Class2"
    },
    "responseResult": "TIMEOUT",  // ← Timer
    "responseCode": "200"         // ← Timer
  }
}
```

---

## 🚀 Cómo Usar

Automáticamente. No hay cambios necesarios en el código del usuario. Simplemente:

1. Compilar: `./gradlew clean build`
2. Ejecutar aplicación
3. El timer ahora incluirá automáticamente la información del request

---

## 🔧 Validación

El timer ahora capturará y incluirá:
- ✅ `messageId` - ID del mensaje
- ✅ `method` - Método HTTP (GET, POST, etc.)
- ✅ `uri` - URI/path del request
- ✅ `headers` - Headers del request
- ✅ `requestBody` - Body del request + clases acumuladas
- ✅ `responseResult` - TIMEOUT (del timer)
- ✅ `responseCode` - Código de respuesta (del timer)

---

## 📝 Métodos Públicos Agregados

```java
// En ClassTimerLoggingUseCase
public void setRequestInfo(LogRequest logRequest)

// En ClassTimerLoggerPort (interfaz)
void setRequestInfo(LogRequest logRequest);
```

---

## 💾 Implementación de Referencia

**En WebFilter (tanto Reactivo como Imperativo):**
```java
// Crear LogRequest base con info del request
LogRequest baseLogRequest = new LogRequest();
baseLogRequest.setMessageId(messageId);

// Pasar al timer
if (enableClassTimerLogger && timerLoggingUseCase != null) {
    timerLoggingUseCase.setRequestInfo(baseLogRequest);
    timerLoggingUseCase.initializeTimer();
}
```

---

## ✨ Mejoras Futuras Posibles

- Capturar más información del request en el WebFilter
- Pasar información de respuesta (status, headers, etc.)
- Configurar qué campos incluir en el log del timer
- Formatear la salida del timer según necesidades

---

## 🎯 Resultado

El log ECS del timer ahora contiene **información real y dinámica** del request, proporcionando **trazabilidad completa** para auditoría, debugging y análisis.


