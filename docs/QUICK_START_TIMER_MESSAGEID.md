# 🚀 QUICK GUIDE - Timer con MessageId Funcionando

## ⚡ Resumen Ejecutivo (2 minutos)

**El problema**: El `messageId` era `null` en los logs del timer  
**La causa**: No se propagaba a través del flujo reactivo  
**La solución**: Pasar explícitamente como parámetro  
**Estado**: ✅ CORREGIDO

---

## 🎯 Qué Cambió

### ANTES ❌
```
Timer Log:
├─ MessageId: null
├─ Clases: SearchClientUseCase
└─ (Datos del request no disponibles)
```

### DESPUÉS ✅
```
Timer Log:
├─ MessageId: abc-123-xyz
├─ URL: /getClient
├─ Método: GET
├─ Clases: SearchClientUseCase -> OtraClase
└─ (Todos los datos disponibles)
```

---

## 📝 Cambios en 30 segundos

| Archivo | Cambio | Línea |
|---------|--------|-------|
| ReactiveLogsHandler | Agregar `messageId` a firma de `buildFilterChain()` | 72 |
| ReactiveLogsHandler | Pasar `messageId` en llamada | 68 |
| ReactiveLogsHandler | Cambiar parámetro de `logRequestTimer()` | 104 |
| ReactiveLogsHandler | Asignar explícitamente `messageId` | 243 |
| ReactiveClassTimerLogger | Descomentar setters de datos | 120-125 |
| ReactiveClassTimerLogger | Mejorar logs | 130-136 |

**Total**: 6 cambios mínimos y localizados

---

## ✅ Verificación Rápida

### Test 1: Compilación
```bash
cd ecs-logs-java
./gradlew build -x test
# ✅ Debe compilar sin errores
```

### Test 2: Console Log
```
Buscar en logs:
"with messageId: abc-123-xyz"
# ✅ Debe aparecer con un messageId real
```

### Test 3: Timer Log
```
Buscar en logs:
"========== TIMER LOG =========="
"MessageId: abc-123-xyz"
# ✅ NO debe ser null
```

### Test 4: ECS Log
```
Buscar en índice de logs:
{
  "message_id": "abc-123-xyz",
  "url": "/getClient",
  "method": "GET",
  "classes": "SearchClientUseCase -> ..."
}
# ✅ Debe tener todos los campos
```

---

## 🔍 Código Clave

### Línea 68 (filter)
```java
return buildFilterChain(exchange, chain, messageId)  ← messageId
        .contextWrite(ctx -> writeMessageIdToContext(ctx, messageId));
```

### Línea 72 (buildFilterChain)
```java
private Mono<Void> buildFilterChain(..., String messageId)
                                         ↑ NUEVO PARÁMETRO
```

### Línea 104 (llamada a timer)
```java
return logRequestTimer(decoratedRequest, messageId)  ← messageId
```

### Línea 237-253 (logRequestTimer)
```java
if (messageId != null) {
    logRequest.setMessageId(messageId);  ← CLAVE
}
```

---

## 🐛 Si Algo Falla

### MessageId sigue siendo null
1. Verificar que `enable-class-timer-logger: true`
2. Verificar que timeout es mayor que duración de request
3. Ver logs DEBUG para más detalles

### Logs del timer no aparecen
1. Verificar que está enviando 10 segundos (o lo configurado)
2. Verificar que `registerClassName()` se está llamando
3. Ver si `enableClassTimerLogger` es false

### Datos del request no aparecen
1. Verificar que `timerLoggingUseCase.setRequestInfo()` se llama
2. Verificar que `requestInfo` no es null en timer
3. Ver logs DEBUG de ReactiveClassTimerLogger

---

## 📚 Documentación Completa

Para entender más en profundidad:

1. **INSTRUCCIONES_PRUEBA_TIMER_MESSAGEID.md**  
   Guía completa de testing y validación

2. **SOLUCION_MESSAGEID_NULL_TIMER.md**  
   Análisis técnico detallado del problema y solución

3. **COMPARATIVA_TECNICA_TIMER.md**  
   Comparativa antes/después con ejemplos de código

4. **CHANGELOG_TIMER_MESSAGEID.md**  
   Lista completa de cambios realizados

---

## 🎬 Caso de Uso Completo

### Configuración (application.yml)
```yaml
ecs:
  enable-class-timer-logger: true
  class-timer-logger-timeout: 10  # segundos
  show-request-logs: true
  show-response-logs: true
```

### Implementación
```java
@Component
@RequiredArgsConstructor
public class MiHandler {
    private final ClassTimerLoggingUseCase useCase;
    
    public Mono<ServerResponse> procesar(ServerRequest request) {
        // Timer se inicia automáticamente en WebFilter
        
        return paso1()
            .doOnNext(r -> useCase.registerClassName("Paso1"))
            .flatMap(r -> paso2(r))
            .doOnNext(r -> useCase.registerClassName("Paso2"))
            .flatMap(r -> paso3(r))
            .doOnNext(r -> useCase.registerClassName("Paso3"))
            .flatMap(r -> ok().bodyValue(r).build());
    }
}
```

### Logs Esperados
```
Timer iniciado para: /procesar
Registrando Paso1
Registrando Paso2
Registrando Paso3
[Espera 10 segundos...]
========== TIMER LOG ==========
Servicio: mi-servicio
MessageId: abc-123-xyz         ← ✅ FUNCIONA
URL: /procesar
Método: GET
Clases: Paso1 -> Paso2 -> Paso3
==============================
```

---

## 🔑 Puntos Clave

1. **MessageId se propaga explícitamente**, no confía en contexto
2. **Logging detallado** facilita debugging
3. **Sin breaking changes** a código existente
4. **Compatible** con versiones anteriores
5. **Bajo riesgo** - cambios mínimos y localizados

---

## 📞 Soporte

### Si tienes preguntas sobre:
- **Flujo reactivo**: Ver SOLUCION_MESSAGEID_NULL_TIMER.md
- **Testing**: Ver INSTRUCCIONES_PRUEBA_TIMER_MESSAGEID.md
- **Cambios específicos**: Ver COMPARATIVA_TECNICA_TIMER.md
- **Todos los cambios**: Ver CHANGELOG_TIMER_MESSAGEID.md

---

## ⏱️ Tiempo Estimado

| Actividad | Tiempo |
|-----------|--------|
| Leer este documento | 3 min |
| Entender cambios | 5 min |
| Compilar proyecto | 2 min |
| Probar en local | 5 min |
| **Total** | **15 min** |

---

## ✨ Lo que Obtienes

✅ MessageId en logs del timer  
✅ Datos del request disponibles  
✅ Debugging más fácil  
✅ Logging estructurado  
✅ Sin impacto en performance  
✅ Compatible backward  
✅ Bien documentado  

---

**Status**: ✅ LISTO PARA USAR  
**Risk Level**: 🟢 BAJO  
**Last Updated**: 2026-10-06

