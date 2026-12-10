# Instrucciones de Prueba - Timer con MessageId

## Descripción
Se ha corregido el flujo para que el `messageId` se propague correctamente al timer, de modo que cuando el timer expire y genere el log ECS, incluya el `messageId` de la petición original.

## Cambios Realizados

### 1. ReactiveLogsHandler.java
- ✅ `filter()` pasa el `messageId` a `buildFilterChain()`
- ✅ `buildFilterChain()` ahora recibe `messageId` como parámetro
- ✅ `logRequestTimer()` recibe y asigna explícitamente el `messageId`

### 2. ReactiveClassTimerLogger.java
- ✅ `logEcsOnTimeout()` ahora imprime todos los datos del request
- ✅ Logging detallado con separador visual

## Cómo Probar

### Prerequisitos
1. Tener habilitado el timer en `application.yml`:
```yaml
ecs:
  enable-class-timer-logger: true
  class-timer-logger-timeout: 10  # segundos
```

2. En tu servicio consumidor, implementa lo siguiente:

```java
@Component
@RequiredArgsConstructor
public class MiHandler {
    private final ClassTimerLoggingUseCase useCase;
    private final MiServicio miServicio;

    public Mono<ServerResponse> procesar(ServerRequest request) {
        // El timer se inicia automáticamente en el WebFilter
        // Solo registra las clases que se ejecutan
        
        return miServicio.paso1()
                .doOnNext(result -> useCase.registerClassName("com.example.Paso1"))
                .flatMap(r1 -> miServicio.paso2(r1))
                .doOnNext(result -> useCase.registerClassName("com.example.Paso2"))
                .flatMap(r2 -> miServicio.paso3(r2))
                .doOnNext(result -> useCase.registerClassName("com.example.Paso3"))
                .flatMap(r3 -> ok().bodyValue(r3).build())
                .onErrorResume(error -> {
                    useCase.cancelTimer();  // Cancelar si hay error
                    return serverError().build();
                });
    }
}
```

### Flujo de Prueba

1. **Realiza un request a tu endpoint** (ejemplo: GET /api/procesar)

2. **Espera a que el timer expire** (10 segundos por defecto)

3. **Verifica los logs en consola**:

```
ReactiveLogsHandler: Initializing timer for path: /api/procesar with messageId: abc-123-def-456
SearchClientHandler: Registrando clase: com.example.Paso1
SearchClientHandler: Registrando clase: com.example.Paso2
SearchClientHandler: Registrando clase: com.example.Paso3

========== TIMER LOG ==========
Servicio: mi-servicio
MessageId: abc-123-def-456    ← ✓ NO DEBE SER NULL
URL: internal://timer/class-accumulator
Método: TIMER
Clases: com.example.Paso1 -> com.example.Paso2 -> com.example.Paso3
==============================
```

4. **Verifica que se genera el log ECS** con todos los datos:
- ✅ messageId presente
- ✅ URL del endpoint original capturada
- ✅ Método HTTP capturado
- ✅ Headers capturados
- ✅ Consumer identificado
- ✅ Clases registradas en requestBody

## Logs de Debug Disponibles

Si necesitas más información, habilita DEBUG en `logback.xml`:

```xml
<logger name="co.com.bancolombia.ecs" level="DEBUG"/>
```

Verás logs como:
```
RequestInfo capturado - MessageId: abc-123-def-456
RequestInfo capturado - URL: /api/procesar
RequestInfo capturado - Método: GET
```

## Checklist de Validación

- [ ] El timer se inicia cuando llega la petición
- [ ] El `messageId` aparece en el log del timer (no es null)
- [ ] Las clases registradas aparecen en el log separadas por ` -> `
- [ ] El log ECS se genera después de que expira el timer
- [ ] El `messageId` en el log del timer coincide con el de la petición original
- [ ] Los datos del request (URL, método, headers) están disponibles en el log del timer

## Troubleshooting

### Problema: El log del timer aún muestra null

**Solución**:
1. Verifica que `enable-class-timer-logger: true` en `application.yml`
2. Verifica que el `WebFilter` se está ejecutando antes del endpoint
3. Comprueba que no hay excepciones en los logs

### Problema: Las clases no aparecen registradas

**Solución**:
1. Verifica que `useCase.registerClassName()` se está llamando
2. Comprueba que no se está llamando a `useCase.cancelTimer()` prematuramente
3. Asegúrate de que `enableClassTimerLogger` es true en la configuración

### Problema: El timer no expira

**Solución**:
1. Verifica que el timeout es menor a la duración de la petición
2. Comprueba que no hay excepciones que cancelen el timer

## Arquitectura del Flujo

```
REQUEST
   ↓
ReactiveLogsHandler.filter()
   ├─ Resuelve messageId desde headers ✓
   ├─ Inicializa timer ✓
   ├─ Pasa messageId a buildFilterChain() ✓
   └─ Escribe messageId en contexto
      ↓
   buildFilterChain(messageId)
      ├─ Crea LogRequest decorado
      ├─ Llama logRequestTimer(messageId) ✓
      │  └─ Asigna messageId al LogRequest ✓
      │  └─ Pasa LogRequest al useCase ✓
      ├─ chain.filter() → Procesa negocio
      └─ Si timeout expira → Timer se ejecuta
         ↓
      ReactiveClassTimerLogger.start()
         ├─ Espera timeout
         ├─ Recolecta clases registradas
         └─ Llama logEcsOnTimeout()
            ├─ Usa LogRequest con messageId ✓
            ├─ Imprime logs detallados
            └─ Genera log ECS
```

## Datos Capturados en el Log del Timer

| Campo | Origen | Ejemplo |
|-------|--------|---------|
| messageId | Header HTTP o generado | abc-123-def-456 |
| url | Path del endpoint | /api/procesar |
| method | Verbo HTTP | GET, POST, etc. |
| headers | Headers de la petición | User-Agent, Content-Type, etc. |
| consumer | Código | SearchClientHandler, MiHandler, etc. |
| requestBody.classes | Clases registradas | Paso1 -> Paso2 -> Paso3 |
| responseCode | Código de timer | 200 |
| responseResult | Estado del timer | TIMEOUT |

