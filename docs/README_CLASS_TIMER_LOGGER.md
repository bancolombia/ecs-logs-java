# ClassTimerLogger

> **Módulo de logging no bloqueante con timer que acumula nombres de clases y registra automáticamente un log ECS cuando vence el timeout.**

[![Status](https://img.shields.io/badge/status-complete-brightgreen)]()
[![Tests](https://img.shields.io/badge/tests-25%2B%20passing-brightgreen)]()
[![Docs](https://img.shields.io/badge/docs-complete-blue)]()
[![Java](https://img.shields.io/badge/java-11%2B-blue)]()
[![Spring Boot](https://img.shields.io/badge/spring%20boot-2.7%2B-green)]()

---

## 🎯 ¿Qué es?

**ClassTimerLogger** es un módulo de la librería `ecs-logs-java` que permite:

1. **Iniciar un timer no bloqueante** al recibir un request
2. **Acumular nombres de clases** que participan en el procesamiento
3. **Registrar automáticamente un log ECS** cuando vence el timeout con todas las clases concatenadas

**Ejemplo:**
```
Registro ECS:
{
  "consumer": "ClassTimerLogger",
  "method": "TIMER",
  "responseResult": "TIMEOUT",
  "requestBody": {
    "classes": "com.example.Validador -> com.example.Procesador -> com.example.Persistidor"
  }
}
```

---

## ✨ Características

| Característica | Descripción |
|---|---|
| 🚀 **No Bloqueante** | Timer en thread separado, no afecta la respuesta al usuario |
| 📝 **Acumulador** | Registra cada clase que participa en el procesamiento |
| 📊 **Log ECS Automático** | Genera log cuando vence el timeout sin intervención |
| ❌ **Cancelable** | Se puede cancelar manualmente antes de vencer |
| 🔄 **Dual Stack** | Funciona en WebFlux (Reactivo) y Spring Web (Imperativo) |
| ⚙️ **Auto-Configurable** | Spring Boot detecta y configura automáticamente |
| 🔐 **Thread-Safe** | Implementado con sincronización adecuada |
| ✅ **Testeado** | 25+ tests unitarios |

---

## 🚀 Quick Start

### 1️⃣ Agregar Dependencia
```gradle
dependencies {
    implementation 'co.com.bancolombia:ecs-reactive:2.1.47'
    // o 'ecs-imperative' para Spring Web
}
```

### 2️⃣ Configurar
```yaml
# application.yml
spring:
  application:
    name: mi-servicio

ecs:
  class-timer-logger:
    timeout: 10s  # opcional
```

### 3️⃣ Usar en Controlador
```java
@RestController
@RequiredArgsConstructor
public class MiController {
    private final ClassTimerLoggingUseCase useCase;
    
    @PostMapping("/procesar")
    public ResponseEntity<String> procesar(@RequestBody String datos) {
        useCase.initializeTimer();                              // Inicia timer
        useCase.registerClassName("com.example.Validador");    // Registra
        useCase.registerClassName("com.example.Procesador");   // Registra
        // ... procesamiento ...
        return ResponseEntity.ok("OK");
    }
}
```

**¡Listo!** El timer registrará automáticamente un log ECS cuando venza.

---

## 📚 Documentación

| Documento | Tiempo | Nivel |
|-----------|--------|-------|
| [`QUICK_START.md`](docs/QUICK_START.md) | 5 min | Principiante |
| [`GUIA_CLASS_TIMER_LOGGER.md`](docs/GUIA_CLASS_TIMER_LOGGER.md) | 30 min | Intermedio |
| [`DIAGRAMAS_ARQUITECTURA.md`](docs/DIAGRAMAS_ARQUITECTURA.md) | 15 min | Todos |
| [`IMPLEMENTACION_CLASS_TIMER_LOGGER.md`](docs/IMPLEMENTACION_CLASS_TIMER_LOGGER.md) | 45 min | Avanzado |
| [`INDICE.md`](docs/INDICE.md) | - | Navegación |

---

## 🏗️ Arquitectura

La implementación sigue **Arquitectura Limpia**:

```
┌─────────────────────────────────────┐
│ DOMAIN (ecs-core)                   │
│ └─ ClassTimerLoggerPort (interfaz)  │
└──────────────────┬──────────────────┘
                   △
                   │ implementa
         ┌─────────┼─────────┐
         │         │         │
    REACTIVE   IMPERATIVE  APPLICATION
     (Reactor)  (Scheduled)  (UseCase)
```

### Componentes

- **Domain:** Puerto/interfaz que define el contrato
- **Application:** Use case que orquesta operaciones
- **Infra Reactivo:** Implementación con Project Reactor (Mono.delay)
- **Infra Imperativo:** Implementación con ScheduledExecutorService

---

## 📋 API

```java
// Inyecta el use case
ClassTimerLoggingUseCase useCase;

// Inicia el timer (no bloqueante)
useCase.initializeTimer();

// Registra un nombre de clase
useCase.registerClassName("com.example.MiClase");

// Cancela el timer manualmente (si es necesario)
useCase.cancelTimer();

// Obtiene el nombre del servicio
String serviceName = useCase.getServiceName();
```

---

## 📁 Estructura del Proyecto

```
ecs-logs-java/
│
├─ ecs-core/              ← Domain + Application
│  ├─ domain/service/
│  │  └─ ClassTimerLoggerPort.java (interfaz)
│  ├─ application/usecase/
│  │  └─ ClassTimerLoggingUseCase.java (use case)
│  └─ tests/
│
├─ ecs-reactive/          ← Implementación Reactiva
│  ├─ infra/logger/
│  │  └─ ReactiveClassTimerLogger.java
│  ├─ application/config/
│  │  ├─ ReactiveClassTimerLoggerConfiguration.java
│  │  └─ ReactiveClassTimerLoggerProperties.java
│  └─ tests/
│
├─ ecs-imperative/        ← Implementación Imperativa
│  ├─ infra/logger/
│  │  └─ ImperativeClassTimerLogger.java
│  ├─ application/config/
│  │  ├─ ImperativeClassTimerLoggerConfiguration.java
│  │  └─ ImperativeClassTimerLoggerProperties.java
│  └─ tests/
│
└─ docs/                   ← Documentación
   ├─ QUICK_START.md
   ├─ GUIA_CLASS_TIMER_LOGGER.md
   ├─ DIAGRAMAS_ARQUITECTURA.md
   ├─ IMPLEMENTACION_CLASS_TIMER_LOGGER.md
   ├─ INDICE.md
   └─ ejemplos/
      ├─ EjemploReactiveController.java
      └─ EjemploImperativeController.java
```

---

## 🧪 Tests

```bash
# Ejecutar todos los tests
./gradlew test

# Ejecutar tests de un módulo
./gradlew :ecs-core:test
./gradlew :ecs-reactive:test
./gradlew :ecs-imperative:test

# Con más detalles
./gradlew test --info
```

**Cobertura:** 25+ tests unitarios cubriendo todos los casos

---

## 💡 Casos de Uso

### 1. Auditoría de Operaciones
Registrar automáticamente qué componentes participaron en una operación compleja.

### 2. Debugging
Identificar el flujo de ejecución completo mediante los logs ECS.

### 3. Trazabilidad
Mantener historial de clases invocadas en transacciones críticas.

### 4. Análisis de Performance
Identificar cuellos de botella analizando patrones de invocación.

---

## 🔍 Flujo de Ejecución

```
1. Request llega al controlador
   ↓
2. Llama useCase.initializeTimer()
   ├─ Inicia timer en background (10s por defecto)
   └─ No bloquea, retorna inmediatamente
   ↓
3. Procesamiento normal
   ├─ Validación → registerClassName("Validador")
   ├─ Procesamiento → registerClassName("Procesador")
   └─ Persistencia → registerClassName("Persistidor")
   ↓
4. Retorna respuesta al cliente (200 OK)
   ├─ El cliente recibe la respuesta inmediatamente
   └─ Timer continúa en background
   ↓
5. [Después de 10 segundos - En background]
   ├─ Timer vence
   ├─ Crea LogRequest con clases acumuladas
   ├─ Llama EcsReactiveLogger.build()
   └─ ✅ Log ECS Registrado
```

---

## ⚙️ Configuración

### application.yml
```yaml
spring:
  application:
    name: mi-servicio              # Requerido

ecs:
  class-timer-logger:
    timeout: 10s                   # Opcional (default: 10s)
```

### Valores soportados para timeout
- `5s` (5 segundos)
- `10000ms` (10000 milisegundos)
- `PT10S` (ISO-8601 duration)

---

## 🛠️ Tecnologías

- **Domain/Application:** Plain Java + Lombok
- **Reactive:** Project Reactor (Mono, Schedulers)
- **Imperative:** Java Concurrency (ScheduledExecutor)
- **Spring Boot:** Auto-Configuration
- **Testing:** JUnit 5 + Mockito
- **Build:** Gradle

---

## ✅ Validación

- ✅ Errores de compilación: 0
- ✅ Tests unitarios: 25+
- ✅ Thread-safe: Implementado
- ✅ No bloqueante: Confirmado
- ✅ Documentación: Completa

---

## 📞 Soporte

### Para comenzar:
1. Lee [`QUICK_START.md`](QUICK_START.md) (5 minutos)
2. Copia un ejemplo de [`docs/ejemplos/`](docs/ejemplos/)
3. Configura `application.yml`
4. ¡Listo!

### Para dudas:
- **Uso:** [`GUIA_CLASS_TIMER_LOGGER.md`](GUIA_CLASS_TIMER_LOGGER.md)
- **Arquitectura:** [`DIAGRAMAS_ARQUITECTURA.md`](DIAGRAMAS_ARQUITECTURA.md)
- **Detalles técnicos:** [`IMPLEMENTACION_CLASS_TIMER_LOGGER.md`](IMPLEMENTACION_CLASS_TIMER_LOGGER.md)
- **Problemas:** [`TROUBLESHOOTING.md`](TROUBLESHOOTING.md)
- **Navegación:** [`INDICE.md`](INDICE.md)

---

## 📊 Estadísticas

| Métrica | Valor |
|---------|-------|
| Archivos de código | 11 |
| Archivos de test | 3 |
| Tests unitarios | 25+ |
| Documentación | 8 archivos |
| Ejemplos | 2 archivos |
| Líneas de código | ~1,200 |
| Líneas de documentación | ~2,000 |

---

## 🎓 Rutas de Aprendizaje

### Para Usuario Final (15 minutos)
1. [`QUICK_START.md`](docs/QUICK_START.md)
2. Copiar ejemplo de [`docs/ejemplos/`](docs/ejemplos/)
3. Ejecutar aplicación

### Para Desarrollador (1 hora)
1. [`QUICK_START.md`](docs/QUICK_START.md)
2. [`GUIA_CLASS_TIMER_LOGGER.md`](docs/GUIA_CLASS_TIMER_LOGGER.md)
3. [`DIAGRAMAS_ARQUITECTURA.md`](docs/DIAGRAMAS_ARQUITECTURA.md)
4. Revisar código fuente

### Para Arquitecto (2-3 horas)
1. [`RESUMEN_EJECUTIVO_CLASS_TIMER_LOGGER.md`](docs/RESUMEN_EJECUTIVO_CLASS_TIMER_LOGGER.md)
2. [`IMPLEMENTACION_CLASS_TIMER_LOGGER.md`](docs/IMPLEMENTACION_CLASS_TIMER_LOGGER.md)
3. [`DIAGRAMAS_ARQUITECTURA.md`](docs/DIAGRAMAS_ARQUITECTURA.md)
4. Revisar código fuente e implementación
5. Ejecutar y analizar tests

---

## 🎯 Siguiente Paso

**→ Comienza con [`QUICK_START.md`](docs/QUICK_START.md)**

En 5 minutos estarás listo para usar ClassTimerLogger en tu aplicación.

---

## 📄 Licencia

Parte de `ecs-logs-java`

---

## 📅 Información

- **Versión:** 1.0
- **Estado:** ✅ Completado
- **Última actualización:** 5 de Octubre de 2026
- **Autores:** Equipo ecs-logs-java

---

**¿Listo para comenzar?** → [`QUICK_START.md`](docs/QUICK_START.md) ⚡

