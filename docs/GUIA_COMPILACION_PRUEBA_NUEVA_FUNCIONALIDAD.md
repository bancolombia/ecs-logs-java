# ✅ GUÍA DE COMPILACIÓN Y PRUEBA - Nueva Funcionalidad

## 🚀 Pasos para Compilar

### Paso 1: Limpiar y Compilar
```bash
cd C:\Users\juanfigueroa\Documents\ECS\ JAVA\ecs-logs-java

./gradlew clean build
```

**Esperado:**
```
BUILD SUCCESSFUL
```

---

## 🧪 Pasos para Probar

### Paso 1: Configurar application.yml
```yaml
spring:
  application:
    name: ecs-logs-reactive-test
    enable-class-timer-logger: true

ecs:
  class-timer-logger:
    timeout: 10s

logging:
  level:
    co.com.bancolombia.ecs: DEBUG
```

### Paso 2: Ejecutar la Aplicación
```bash
./gradlew bootRun
```

### Paso 3: Hacer una Petición HTTP
```bash
curl -X POST http://localhost:8080/api/procesar \
  -H "Content-Type: application/json" \
  -d "datos de prueba"
```

### Paso 4: Esperar 10 Segundos

Después de 10 segundos, verás en los logs:
```
Timer iniciado para el servicio: ecs-logs-reactive-test con timeout: PT10S
Registrando log ECS de timeout para servicio: ecs-logs-reactive-test con clases: ...
```

### Paso 5: Verificar el Log ECS

Busca en los logs:
```json
{
  "message-id": "550e8400-e29b-41d4-a716-446655440000",
  "service": "ecs-logs-reactive-test",
  "method": "POST",                       ← Del request original
  "uri": "/api/procesar",                 ← Del request original
  "headers": {...},                       ← Del request original
  "consumer": "ClassTimerLogger",
  "responseCode": "200",
  "requestBody": {
    "data": "datos de prueba",            ← Del request original
    "classes": "Class1 -> Class2 -> ..."  ← Del timer
  }
}
```

---

## ✅ Checklist de Validación

- [ ] Compilación sin errores: `./gradlew clean build`
- [ ] Aplicación inicia sin errores: `./gradlew bootRun`
- [ ] enable-class-timer-logger está en true
- [ ] Petición HTTP se completa normalmente
- [ ] Esperas 10 segundos
- [ ] Ves "Timer iniciado" en los logs
- [ ] Ves "Registrando log ECS de timeout" en los logs
- [ ] Log ECS contiene información del request (method, uri, headers, etc.)
- [ ] Log ECS contiene clases acumuladas

---

## 🐛 Troubleshooting

### La aplicación no compila

**Solución:**
```bash
./gradlew clean build --refresh-dependencies
```

Si continúa con errores:
- Invalidar caches IDE (File → Invalidate Caches)
- Reiniciar IDE

### El timer no se inicia

**Verificar:**
```yaml
spring.application.enable-class-timer-logger: true  # ¿Está en true?
```

**Si no funciona:**
```bash
# Ver logs detallados
./gradlew bootRun --info
```

### No veo el log ECS después de 10 segundos

**Verificar:**
1. La aplicación sigue ejecutándose (no se cerró)
2. El timeout está configurado a 10 segundos
3. El nivel de logging es DEBUG o menor
4. Esperas exactamente 10 segundos

**Aumentar timeout para testing:**
```yaml
ecs:
  class-timer-logger:
    timeout: 3s  # Para testing más rápido
```

---

## 📊 Ejemplo Completo de Testing

### 1. Terminal 1 - Ejecutar aplicación
```bash
cd ecs-logs-java
./gradlew bootRun
```

**Esperado después de 2-3 segundos:**
```
Creating bean: timerLoggingUseCase
Creating bean: reactiveLogsHandler
...
Started Application in 5.123 seconds
```

### 2. Terminal 2 - Hacer petición
```bash
# Hacer petición
curl -X POST http://localhost:8080/api/procesar \
  -H "Content-Type: application/json" \
  -d '{"datos":"test"}'

# Ver respuesta (debe ser rápida)
```

### 3. Terminal 1 - Ver logs (después de esperar)
```
[2026-10-05T14:30:45] Timer iniciado para el servicio: ecs-logs-reactive-test con timeout: PT10S

[2026-10-05T14:30:55] Registrando log ECS de timeout para servicio: ecs-logs-reactive-test...

[2026-10-05T14:30:55] {
  "message-id": "550e8400-e29b-41d4-a716-446655440000",
  "service": "ecs-logs-reactive-test",
  "method": "POST",
  "uri": "/api/procesar",
  "consumer": "ClassTimerLogger",
  "requestBody": {
    "classes": "..."
  }
}
```

---

## 🎯 Qué Verificar

### ✅ Funcionalidad Básica
- [x] Timer inicia sin errores
- [x] Después de X segundos, se registra log ECS
- [x] Log contiene todas las clases acumuladas

### ✅ Información del Request
- [x] Log contiene messageId
- [x] Log contiene method HTTP (GET, POST, etc.)
- [x] Log contiene uri del request
- [x] Log contiene headers del request
- [x] Log contiene body del request

### ✅ No Bloqueante
- [x] Request se retorna inmediatamente (sin esperar 10s)
- [x] Timer corre en background
- [x] Otras peticiones no se bloquean

---

## 📈 Comandos Útiles

```bash
# Ver solo logs del timer
./gradlew bootRun | grep -i "timer\|classtimerlogger"

# Ver logs con timestamps
./gradlew bootRun | grep -i "2026-10-05"

# Detener aplicación
Ctrl+C

# Limpiar y compilar sin ejecutar
./gradlew clean build

# Compilar e inmediatamente ejecutar
./gradlew clean build && ./gradlew bootRun
```

---

## 🎓 Comparación Antes/Después

### ANTES
```
Log ECS:
{
  "consumer": "ClassTimerLogger"
  "method": "TIMER"
  "uri": "internal://timer/..."
  "responseCode": "200"
  "requestBody.classes": "..."
}

❌ Sin información del request original
```

### DESPUÉS
```
Log ECS:
{
  "method": "POST"                  ← Capturado del request
  "uri": "/api/procesar"            ← Capturado del request
  "headers": {...}                  ← Capturado del request
  "requestBody": {...}              ← Capturado del request
  "consumer": "ClassTimerLogger"
  "responseCode": "200"
  "requestBody.classes": "..."      ← Del timer
}

✅ Información completa del request
```

---

## 📝 Resumen

La nueva funcionalidad permite que el timer **capture automáticamente toda la información del request** del WebFilter y la incluya en el log ECS, proporcionando **trazabilidad completa** sin cambios en el código del usuario.

**Para usar:** Solo compilar, configurar `enable-class-timer-logger: true`, y ejecutar. El resto es automático.


