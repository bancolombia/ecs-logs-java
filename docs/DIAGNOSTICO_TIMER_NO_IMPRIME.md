# 🔍 ANÁLISIS DE DIAGNÓSTICO - ClassTimerLogger No Imprime Log

## 📋 Problema Reportado

El proyecto `ecs_logs_reactive_test` está configurado para que imprima un log del timer después de 10 segundos, pero **no está imprimiendo el log**.

---

## 🔎 Causas Probables (Checklist de Diagnóstico)

### 1️⃣ Configuración en application.yml

**VERIFICAR:**
```yaml
spring:
  application:
    name: ecs-logs-reactive-test
    enable-class-timer-logger: true  # ← ¿ESTÁ CONFIGURADO A TRUE?
```

**PROBLEMA POSIBLE:**
- ❌ La propiedad está en `false`
- ❌ La propiedad NO está configurada (por defecto es false)
- ❌ Hay un error de indentación YAML

**SOLUCIÓN:**
```yaml
# Esto es CORRECTO (indentación de 2 espacios)
spring:
  application:
    name: ecs-logs-reactive-test
    enable-class-timer-logger: true
```

---

### 2️⃣ Dependencia del WebFilter (Reactivo)

**VERIFICAR:** ¿Estás usando WebFilter reactivo o imperativo?

**Para WebFlux (Reactivo):**
- ❌ El `ImperativeLogsHandler` está integrado en `ecs-imperative`, NO en `ecs-reactive`
- ❌ Hay un `ReactiveLogsHandler` en `ecs-reactive` que podría NO tener la integración

**PROBLEMA:** 
Si usas WebFlux, el WebFilter es **reactivo**, no imperativo. La integración de `ClassTimerLoggingUseCase` se hizo en `ImperativeLogsHandler`.

**SOLUCIÓN NECESARIA:**
Agregar la misma integración a `ReactiveLogsHandler` en `ecs-reactive`.

---

### 3️⃣ El Timer se Inicia pero No Se Registra el Log

**VERIFICAR:**
- ¿Se está registrando al menos una clase?
- ¿Los logs están siendo filtrados?
- ¿El timeout realmente vence después de 10 segundos?

**SÍNTOMA:** El timer inicia pero el log ECS no aparece.

**CAUSA PROBABLE:**
```java
// En ReactiveClassTimerLogger.java - línea ~96
if (additionalDetails.isBlank()) {
    log.warn("No hay clases registradas al vencer el timeout para: " + serviceName);
    return Mono.empty();  // ← NO REGISTRA LOG SI NO HAY CLASES
}
```

**SOLUCIÓN:** Necesitas llamar a `useCase.registerClassName(...)` en algún punto.

---

### 4️⃣ Aplicación Termina Antes de que Venza el Timer

**PROBLEMA:**
Si la aplicación se cierra o el proceso termina antes de los 10 segundos, el timer nunca se ejecuta.

**VERIFICAR:**
- ¿La aplicación sigue corriendo después de hacer la petición?
- ¿Esperas al menos 10 segundos después de hacer la petición?

**SÍNTOMA:** No ves el log ni en los logs guardados.

---

### 5️⃣ Logs No Se Están Mostrando

**VERIFICAR:**
```yaml
logging:
  level:
    co.com.bancolombia: DEBUG  # ← ¿Está configurado?
    root: INFO
```

**PROBLEMA POSIBLE:**
- ❌ El nivel de logging es `ERROR` o `WARN`
- ❌ No hay salida a fichero configurada
- ❌ El log se está imprimiendo pero no se ve en la consola

**SOLUCIÓN:**
```yaml
logging:
  level:
    co.com.bancolombia: DEBUG
    co.com.bancolombia.ecs: TRACE  # Máximo nivel de detalle
```

---

## 🔧 PLAN DE DIAGNÓSTICO (Paso a Paso)

### Paso 1: Verificar Configuración YAML

**Archivo:** `application.yml` en `infrastructure/entry-points/reactive-web/src/main/resources/`

```bash
# Buscar la configuración
grep -i "enable-class-timer-logger" application.yml
```

**Resultado esperado:**
```
enable-class-timer-logger: true
```

**Si no aparece:** ❌ PROBLEMA #1 - Agregar la propiedad

---

### Paso 2: Verificar Que Se Está Usando WebFilter Correcto

**Para WebFlux (Reactivo):**
```bash
# Verificar que ReactiveLogsHandler está cargado
grep -r "ReactiveLogsHandler" src/
```

**Para Spring Web (Imperativo):**
```bash
# Verificar que ImperativeLogsHandler está cargado
grep -r "ImperativeLogsHandler" src/
```

**Si usas WebFlux pero viste cambios en ImperativeLogsHandler:** ❌ PROBLEMA #2

---

### Paso 3: Verificar que el Bean se Inyecta

En los logs de inicio, deberías ver:
```
o.s.b.a.AutoConfigurationPackages : Spring Boot AutoConfiguration packages: []
...
Creating bean: classTimerLoggingUseCase
...
Creating bean: imperativeLogsHandler
```

**Si NO aparecen estos logs:** ❌ PROBLEMA DE AUTO-CONFIGURACIÓN

---

### Paso 4: Verificar que se Registran Clases

**En tu SearchClientHandler:**
```java
public Mono<ServerResponse> searchClient(ServerRequest request) {
    useCase.initializeTimer();
    
    return procesamiento()
        .doOnNext(ignore -> {
            // ← SIN ESTA LÍNEA, NO HAY CLASES REGISTRADAS
            useCase.registerClassName("com.example.Clase");
        });
}
```

**Si NO hay `registerClassName()` calls:** ❌ PROBLEMA #3

---

### Paso 5: Verificar Logging Level

**En application.yml:**
```yaml
logging:
  level:
    co.com.bancolombia: DEBUG
```

**Si el nivel es ERROR o superior:** ❌ Los logs NO se imprimirán

---

## 🚨 PROBLEMAS MÁS COMUNES

### ❌ PROBLEMA #1: enable-class-timer-logger no está configurado

**Síntoma:** Timer nunca se inicia
**Causa:** Propiedad no existe en `application.yml`
**Solución:**
```yaml
spring:
  application:
    enable-class-timer-logger: true
```

### ❌ PROBLEMA #2: Usando WebFlux pero cambios en WebFilter Imperativo

**Síntoma:** Timer no se inicia en endpoints reactivos
**Causa:** `ReactiveLogsHandler` no tiene la integración
**Solución:** Necesita integración similar en `ReactiveLogsHandler`

### ❌ PROBLEMA #3: No se registran clases

**Síntoma:** Timer se inicia pero log vacío o no aparece
**Causa:** No hay `useCase.registerClassName()` calls
**Solución:**
```java
.doOnNext(ignore -> useCase.registerClassName("com.example.Clase"))
```

### ❌ PROBLEMA #4: Logging level muy alto

**Síntoma:** No ves los logs
**Causa:** Logging está en ERROR/WARN, no INFO/DEBUG
**Solución:**
```yaml
logging:
  level:
    co.com.bancolombia: DEBUG
```

### ❌ PROBLEMA #5: Aplicación termina antes de 10 segundos

**Síntoma:** Nunca ves el log
**Causa:** Timer aún no ha vencido cuando termina el proceso
**Solución:** Mantener aplicación ejecutándose > 10 segundos

---

## 🔍 CÓMO DEBUGGEAR

### 1. Agregar logs de debugging

**En SearchClientHandler:**
```java
public Mono<ServerResponse> searchClient(ServerRequest request) {
    System.out.println("✅ SearchClient: initializeTimer() - START");
    useCase.initializeTimer();
    System.out.println("✅ SearchClient: initializeTimer() - END");
    
    return procesamiento()
        .doOnNext(result -> {
            System.out.println("✅ SearchClient: registerClassName() - START");
            useCase.registerClassName("com.example.SearchClient");
            System.out.println("✅ SearchClient: registerClassName() - END");
        });
}
```

### 2. Verificar en logs que aparecen estos mensajes

```
✅ SearchClient: initializeTimer() - START
✅ SearchClient: initializeTimer() - END
✅ SearchClient: registerClassName() - START
✅ SearchClient: registerClassName() - END
Timer iniciado para el servicio: ecs-logs-reactive-test con timeout: PT10S
```

### 3. Esperar 10 segundos y verificar que aparece

```
Registrando log ECS de timeout para servicio: ecs-logs-reactive-test...
```

---

## 📊 DIAGRAMA DE DECISIÓN

```
¿Timer se inicia?
├─ NO  → ¿enable-class-timer-logger = true?
│       ├─ NO  → Agregar a application.yml
│       └─ SÍ  → ¿WebFilter correcto (Reactivo vs Imperativo)?
│              ├─ NO  → Usar el WebFilter correcto
│              └─ SÍ  → Verificar auto-configuración
│
└─ SÍ  → ¿Aparece log después de 10s?
        ├─ NO  → ¿Se registraron clases?
        │       ├─ NO  → Agregar registerClassName() calls
        │       └─ SÍ  → ¿Logging level es DEBUG?
        │              ├─ NO  → Cambiar a DEBUG
        │              └─ SÍ  → ¿Aplicación sigue ejecutándose?
        │                     ├─ NO  → Mantener ejecutándose > 10s
        │                     └─ SÍ  → Contactar soporte
        │
        └─ SÍ  → ✅ FUNCIONANDO CORRECTAMENTE
```

---

## ✅ CHECKLIST FINAL

Para que el ClassTimerLogger funcione correctamente:

- [ ] `spring.application.enable-class-timer-logger: true` en `application.yml`
- [ ] Usando el WebFilter correcto (Reactivo vs Imperativo)
- [ ] Al menos una llamada a `useCase.registerClassName(...)` en el flujo
- [ ] Logging level es DEBUG o menor
- [ ] Aplicación sigue ejecutándose después de hacer la petición
- [ ] Se espera al menos 10 segundos (o el timeout configurado)
- [ ] Los logs se envían a consola o fichero (no filtrados)

---

## 📞 DATOS PARA INVESTIGAR

Para ayudarte a diagnosticar, proporciona:

1. **Tu application.yml completo** (sección de spring.application y ecs)
2. **Logs de inicio de la aplicación** (primeras 50 líneas)
3. **Logs después de hacer una petición y esperar 10 segundos**
4. **Tu SearchClientHandler actualizado**
5. **Salida de:** `./gradlew clean build`

---

**Con esta guía deberías identificar dónde está el problema. 🔍**


