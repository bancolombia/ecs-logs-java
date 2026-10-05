# Diagrama de Flujo - ClassTimerLogger

## 1. Flujo General de Ejecución

```
┌────────────────────────────────────────────────────────────────┐
│                    APLICACIÓN CONSUMIDORA                       │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │              HTTP Request Llega                           │   │
│  └──────────────────────────────────────────────────────────┘   │
│                         ↓                                        │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │         Controller/Handler                               │   │
│  │  classTimerLoggingUseCase.initializeTimer()  ✓ START     │   │
│  └──────────────────────────────────────────────────────────┘   │
│                         ↓                                        │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │         Procesamiento - Clase 1                          │   │
│  │  classTimerLoggingUseCase.registerClassName(...)  ✓      │   │
│  └──────────────────────────────────────────────────────────┘   │
│                         ↓                                        │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │         Procesamiento - Clase 2                          │   │
│  │  classTimerLoggingUseCase.registerClassName(...)  ✓      │   │
│  └──────────────────────────────────────────────────────────┘   │
│                         ↓                                        │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │         Procesamiento - Clase 3                          │   │
│  │  classTimerLoggingUseCase.registerClassName(...)  ✓      │   │
│  └──────────────────────────────────────────────────────────┘   │
│                         ↓                                        │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │         Retornar Response al Cliente    ✓ RETURN RESPONSE│   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
└────────────────────────────────────────────────────────────────┘
                         ↑
        MAIN THREAD (no se bloquea)
        
┌────────────────────────────────────────────────────────────────┐
│               THREAD SEPARADO (Background)                      │
│                                                                  │
│  Timer iniciado             ←─────────────────┐                │
│      ↓                                        │                │
│  [Espera X segundos]              initializeTimer()            │
│  (no bloqueante)                  (retorna inmediatamente)     │
│      ↓                                        │                │
│  Timeout vence                          ↓                      │
│      ↓                                                          │
│  ┌──────────────────────────────────┐                          │
│  │  ClassTimerLogger                │                          │
│  │  ├─ Leo lista de clases acumuladas                          │
│  │  ├─ Concateno con " -> "                                    │
│  │  ├─ Creo LogRequest con detalles                            │
│  │  └─ Llamo EcsReactiveLogger.build()  ✓                      │
│  └──────────────────────────────────┘                          │
│      ↓                                                          │
│  ┌──────────────────────────────────┐                          │
│  │  Log ECS Registrado               │                          │
│  │  consumer: "ClassTimerLogger"     │                          │
│  │  method: "TIMER"                  │                          │
│  │  classes: "Clase1 -> Clase2 -> .. │                          │
│  └──────────────────────────────────┘                          │
│                                                                  │
└────────────────────────────────────────────────────────────────┘
```

---

## 2. Diagrama de Clases - Arquitectura Limpia

```
┌─────────────────────────────────────────────────────────────────┐
│                         DOMAIN LAYER                              │
│                                                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │  <<interface>>                                              │ │
│  │  ClassTimerLoggerPort                                       │ │
│  │  ─────────────────────────────────────────────────────────── │ │
│  │  + start(): void                                             │ │
│  │  + addClassName(className: String): void                    │ │
│  │  + cancel(): void                                           │ │
│  │  + getServiceName(): String                                 │ │
│  │  + getTimeout(): Duration                                   │ │
│  └────────────────────────────────────────────────────────────┘ │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
                              △
                              │ implements
         ┌────────────────────┼────────────────────┐
         │                    │                    │
         │                    │                    │
         ↓                    ↓                    ↓
    ┌──────────┐         ┌──────────┐    ┌────────────────────┐
    │ Reactivo │         │Imperativo│    │  APPLICATION LAYER │
    │  (Future)│         │ (Future) │    │                    │
    └──────────┘         └──────────┘    │  ┌────────────────┐ │
                                         │  │ClassTimerLogging│ │
┌─────────────────────────────────────┐ │  │UseCase         │ │
│  INFRASTRUCTURE LAYER - REACTIVE    │ │  │─────────────────│ │
│                                     │ │  │- useCase        │ │
│  ┌─────────────────────────────────┐│ │  │+ initializeTimer│ │
│  │ReactiveClassTimerLogger         ││ │  │+ registerClass  │ │
│  │─────────────────────────────────││ │  │+ cancelTimer    │ │
│  │- serviceName: String            ││ │  │+ getServiceName │ │
│  │- timeout: Duration              ││ │  └────────────────┘ │
│  │- classNames: List               ││ │                     │
│  │- timerSubscription: Disposable  ││ │                     │
│  │─────────────────────────────────││ │                     │
│  │+ start()                        ││ │                     │
│  │+ addClassName()                 ││ │                     │
│  │+ cancel()                       ││ │                     │
│  │# logEcsOnTimeout(): Mono<Void>  ││ │                     │
│  └─────────────────────────────────┘│ │                     │
│                                     │ │                     │
│  Usa:                               │ │                     │
│  ├─ Reactor.Mono.delay()            │ │                     │
│  ├─ Schedulers.boundedElastic()     │ │                     │
│  └─ EcsReactiveLogger               │ │                     │
│                                     │ │                     │
└─────────────────────────────────────┘ │                     │
                                         │                     │
┌─────────────────────────────────────┐ │                     │
│ INFRASTRUCTURE LAYER - IMPERATIVE   │ │                     │
│                                     │ │                     │
│  ┌─────────────────────────────────┐│ │                     │
│  │ImperativeClassTimerLogger       ││ │                     │
│  │─────────────────────────────────││ │                     │
│  │- serviceName: String            ││ │                     │
│  │- timeout: Duration              ││ │                     │
│  │- classNames: List               ││ │                     │
│  │- executorService: Scheduled..   ││ │                     │
│  │- timerTask: Object              ││ │                     │
│  │─────────────────────────────────││ │                     │
│  │+ start()                        ││ │                     │
│  │+ addClassName()                 ││ │                     │
│  │+ cancel()                       ││ │                     │
│  │+ shutdown()                     ││ │                     │
│  │# logEcsOnTimeout()              ││ │                     │
│  └─────────────────────────────────┘│ │                     │
│                                     │ │                     │
│  Usa:                               │ │                     │
│  ├─ ScheduledThreadPoolExecutor     │ │                     │
│  ├─ CopyOnWriteArrayList            │ │                     │
│  └─ EcsImperativeLogger             │ │                     │
│                                     │ │                     │
└─────────────────────────────────────┘ │                     │
                                         └────────────────────┘
```

---

## 3. Secuencia - Request Normal

```
Cliente         Controller      UseCase         Logger          Timer
  │                │              │               │               │
  ├──POST──────────>│              │               │               │
  │               │ initializeTimer()             │               │
  │               ├────────────────>│             │               │
  │               │                │ start()      │               │
  │               │                ├─────────────>│               │
  │               │                │             │ Inicia en     │
  │               │                │             │ background    │
  │               │                │<─────────────┤               │
  │               │<────────────────┤             │               │
  │               │                │             │               │
  │               │ registerClassName("Clase1")  │               │
  │               ├────────────────>│             │               │
  │               │                │ addClassName()              │
  │               │                ├─────────────>│               │
  │               │                │             │ Acumula        │
  │               │                │<─────────────┤               │
  │               │<────────────────┤             │               │
  │               │                │             │               │
  │               │ ... más procesamiento ...    │               │
  │               │ registerClassName("Clase2")  │               │
  │               │ registerClassName("Clase3")  │               │
  │               │                │             │               │
  │<──200 OK──────│ Retorna Response              │               │
  │               │                │             │               │
  │               │                │             │    [Esperando]│
  │               │                │             │               │
  │               │                │             │    [Timeout!] │
  │               │                │             │               │
  │               │                │             │ logEcsOnTimeout()
  │               │                │             │──────┐        │
  │               │                │             │      │        │
  │               │                │             │<─────┘        │
  │               │                │             │               │
  │               │                │             │ Registra Log  │
  │               │                │             │ ECS con       │
  │               │                │             │ todas clases  │
  │               │                │             │               │
```

---

## 4. Secuencia - Request con Error y Cancelación

```
Cliente         Controller      UseCase         Logger          Timer
  │                │              │               │               │
  ├──POST──────────>│              │               │               │
  │               │ initializeTimer()             │               │
  │               ├────────────────>│             │               │
  │               │                │ start()      │               │
  │               │                ├─────────────>│               │
  │               │                │             │ Inicia        │
  │               │                │<─────────────┤               │
  │               │<────────────────┤             │               │
  │               │                │             │               │
  │               │ registerClassName("Clase1")  │               │
  │               ├────────────────>│             │               │
  │               │                │ addClassName()              │
  │               │                ├─────────────>│               │
  │               │                │<─────────────┤               │
  │               │<────────────────┤             │               │
  │               │                │             │               │
  │               │ ¡ERROR!        │             │               │
  │               │ cancelTimer()   │             │               │
  │               ├────────────────>│             │               │
  │               │                │ cancel()     │               │
  │               │                ├─────────────>│               │
  │               │                │             │ Disposable    │
  │               │                │             │ cancelado     │
  │               │                │             │               │
  │               │                │             │ [Cancelado]   │
  │               │                │             │               │
  │<──500 Error───│ Retorna Error   │             │               │
  │               │                │             │               │
  │               │                │             │ ✓ No registra │
  │               │                │             │   log ECS     │
  │               │                │             │               │
```

---

## 5. Secuencia - Stack Reactivo (WebFlux)

```
┌─────────────────────────────────────┐
│   ReactiveClassTimerLogger          │
│                                     │
│  Mono.delay(timeout)                │
│    .subscribeOn(Schedulers.         │
│      boundedElastic())              │
│    .flatMap(logEcsOnTimeout)        │
│    .onErrorResume(...)              │
│    .subscribe()                     │
│                                     │
│  ↓ Ejecuta en thread pool           │
│    diferente (no bloqueante)        │
│                                     │
│  Cuando vence:                      │
│  ├─ Lee classNames                  │
│  ├─ Crea LogRequest                 │
│  ├─ Llama EcsReactiveLogger.build()  │
│  └─ Retorna Mono<Void>              │
│                                     │
└─────────────────────────────────────┘
```

---

## 6. Secuencia - Stack Imperativo (Spring Web)

```
┌────────────────────────────────────┐
│  ImperativeClassTimerLogger        │
│                                    │
│  executorService.schedule(         │
│    logEcsOnTimeout,                │
│    timeout.toMillis(),             │
│    TimeUnit.MILLISECONDS)          │
│                                    │
│  ↓ Ejecuta en daemon thread        │
│    diferente (no bloqueante)       │
│                                    │
│  Cuando vence:                     │
│  ├─ Lee classNames                 │
│  ├─ Crea LogRequest                │
│  ├─ Llama EcsImperativeLogger...   │
│  └─ Maneja excepciones             │
│                                    │
└────────────────────────────────────┘
```

---

## 7. Estructura de Directorios Completa

```
ecs-logs-java/
│
├─ ecs-core/
│  └─ src/main/java/co/com/bancolombia/ecs/
│     ├─ domain/
│     │  └─ service/
│     │     └─ ClassTimerLoggerPort.java ⭐ (interfaz)
│     └─ application/
│        └─ usecase/
│           └─ ClassTimerLoggingUseCase.java ⭐ (orquestación)
│
├─ ecs-reactive/
│  └─ src/main/java/co/com/bancolombia/ecs/
│     ├─ infra/
│     │  └─ logger/
│     │     └─ ReactiveClassTimerLogger.java ⭐ (impl Reactor)
│     └─ application/
│        └─ config/
│           ├─ ReactiveClassTimerLoggerConfiguration.java ⭐
│           └─ ReactiveClassTimerLoggerProperties.java ⭐
│
├─ ecs-imperative/
│  └─ src/main/java/co/com/bancolombia/ecs/
│     ├─ infra/
│     │  └─ logger/
│     │     └─ ImperativeClassTimerLogger.java ⭐ (impl Scheduled)
│     └─ application/
│        └─ config/
│           ├─ ImperativeClassTimerLoggerConfiguration.java ⭐
│           └─ ImperativeClassTimerLoggerProperties.java ⭐
│
└─ docs/
   ├─ GUIA_CLASS_TIMER_LOGGER.md 📖
   ├─ IMPLEMENTACION_CLASS_TIMER_LOGGER.md 📖
   ├─ RESUMEN_EJECUTIVO_CLASS_TIMER_LOGGER.md 📖
   └─ ejemplos/
      ├─ EjemploReactiveController.java 📝
      └─ EjemploImperativeController.java 📝
```

**Leyenda:**
- ⭐ = Archivo de código nuevo
- 📖 = Documentación
- 📝 = Ejemplo de uso

---

## 8. Integración en Aplicación Consumidora

```
Tu Proyecto (Consumidor)
│
├─ pom.xml / build.gradle
│  └─ Dependencia: ecs-reactive (o ecs-imperative)
│
├─ application.yml
│  ├─ spring.application.name: "mi-servicio"
│  └─ ecs.class-timer-logger.timeout: "10s"
│
├─ controller/
│  └─ MiController.java
│     └─ @Autowired ClassTimerLoggingUseCase useCase
│        ├─ useCase.initializeTimer()
│        ├─ useCase.registerClassName("com.example.MiClase")
│        └─ useCase.cancelTimer() (en catch)
│
└─ ... resto del proyecto
```


