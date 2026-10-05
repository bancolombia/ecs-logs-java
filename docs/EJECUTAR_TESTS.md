# 🧪 Ejecutar Tests - ClassTimerLogger

## Comandos Rápidos

### Ejecutar TODOS los tests
```bash
./gradlew test
```

### Ejecutar tests de un módulo específico
```bash
# Tests de ecs-core
./gradlew :ecs-core:test

# Tests de ecs-reactive
./gradlew :ecs-reactive:test

# Tests de ecs-imperative
./gradlew :ecs-imperative:test
```

### Ejecutar test específico
```bash
# Ejecutar una clase de test
./gradlew test --tests "*ClassTimerLoggingUseCaseTest"

# Ejecutar un método específico
./gradlew test --tests "*ClassTimerLoggerTest.testStartInitializesTimer"
```

### Con salida detallada
```bash
./gradlew test --info
./gradlew test --debug
```

### Ver reporte de tests
```bash
# HTML report
./gradlew test --html

# XML report
./gradlew test --junitXml
```

---

## Tests Disponibles

### ecs-core (Domain + Application)
```
ClassTimerLoggingUseCaseTest
├─ testInitializeTimerCallsStartOnPort()
├─ testRegisterClassNameCallsAddClassNameOnPort()
├─ testRegisterClassNameThrowsExceptionWhenNullClassName()
├─ testRegisterClassNameThrowsExceptionWhenBlankClassName()
├─ testCancelTimerCallsCancelOnPort()
└─ testGetServiceNameReturnsServiceNameFromPort()

TOTAL: 6 tests
```

### ecs-reactive (Reactivo)
```
ReactiveClassTimerLoggerTest
├─ testConstructorWithValidParameters()
├─ testConstructorThrowsExceptionWithNullServiceName()
├─ testConstructorThrowsExceptionWithBlankServiceName()
├─ testConstructorThrowsExceptionWithNullTimeout()
├─ testConstructorThrowsExceptionWithZeroTimeout()
├─ testAddClassNameAddsValidClassName()
├─ testAddClassNameIgnoresNullClassName()
├─ testAddClassNameIgnoresBlankClassName()
├─ testStartInitializesTimer()
├─ testCancelStopsTimer()
└─ testGetServiceNameReturnsCorrectValue()
    ... + más

TOTAL: 11 tests
```

### ecs-imperative (Imperativo)
```
ImperativeClassTimerLoggerTest
├─ testConstructorWithValidParameters()
├─ testConstructorThrowsExceptionWithNullServiceName()
├─ testConstructorThrowsExceptionWithBlankServiceName()
├─ testConstructorThrowsExceptionWithNullTimeout()
├─ testConstructorThrowsExceptionWithZeroTimeout()
├─ testAddClassNameAddsValidClassName()
├─ testAddClassNameIgnoresNullClassName()
├─ testAddClassNameIgnoresBlankClassName()
├─ testStartInitializesTimer()
├─ testCancelStopsTimer()
└─ testShutdownClosesExecutorService()
    ... + más

TOTAL: 10 tests
```

---

## Ejecución Paso a Paso

### Paso 1: Compilar el proyecto
```bash
./gradlew clean build -x test
```
✅ Verifica que no hay errores de compilación

### Paso 2: Ejecutar todos los tests
```bash
./gradlew test
```
✅ Ejecuta todos los 25+ tests

### Paso 3: Ver resultados
```
BUILD SUCCESSFUL

Test Results:
├─ ecs-core:test ..................... PASSED
├─ ecs-reactive:test ................ PASSED
└─ ecs-imperative:test .............. PASSED

Total: 25 tests
Passed: 25
Failed: 0
```

---

## Estructura de Test

### Cada test sigue el patrón AAA

```java
@Test
public void testEjemplo() {
    // ARRANGE - Preparar datos
    String serviceName = "test-service";
    Duration timeout = Duration.ofSeconds(2);
    
    // ACT - Ejecutar el código
    logger = new ReactiveClassTimerLogger(serviceName, timeout);
    
    // ASSERT - Verificar resultados
    assertEquals("test-service", logger.getServiceName());
}
```

---

## Dependencias de Test

```
junit-jupiter (JUnit 5)
mockito (para mocking)
reactor-test (para tests reactivos)
```

Todas ya están incluidas en `build.gradle`

---

## Verificar Cobertura

### Generar reporte de cobertura
```bash
./gradlew test jacocoTestReport
```

### Ver reporte HTML
```bash
open build/reports/jacoco/test/html/index.html
```

---

## Troubleshooting de Tests

### Los tests fallan con "Cannot resolve method"
**Solución:** Ejecutar `./gradlew clean build`

### Tests se cuelgan
**Solución:** Presionar Ctrl+C, problema probable en timers no completados

### OutOfMemory en tests
**Solución:** Aumentar memoria en gradle.properties
```properties
org.gradle.jvmargs=-Xmx2048m
```

### No encuentra clases de test
**Solución:** Verificar que arquivos están en `src/test/java`

---

## Ejemplos de Comandos

### Ejecutar solo tests de reactive
```bash
./gradlew :ecs-reactive:test
```

### Ejecutar tests y generar reporte
```bash
./gradlew test --html
```

### Ejecutar con logging
```bash
./gradlew test --info 2>&1 | tee test-results.log
```

### Ejecutar en paralelo (más rápido)
```bash
./gradlew test --parallel
```

### Ejecutar y parar en primer fallo
```bash
./gradlew test --fail-fast
```

---

## Validar Específicamente

### Solo tests del use case
```bash
./gradlew test --tests "*UseCase*"
```

### Solo tests de logger
```bash
./gradlew test --tests "*TimerLogger*"
```

### Excluir tests de configuración
```bash
./gradlew test --tests "*" --exclude-test "*Configuration*"
```

---

## Benchmarks (Información)

### Tiempo esperado de ejecución
- Tests ecs-core: ~2-3 segundos
- Tests ecs-reactive: ~3-5 segundos
- Tests ecs-imperative: ~3-5 segundos
- **Total:** ~10-15 segundos

### Memory footprint
- Cada test: ~20-50 MB
- Total: <500 MB

---

## Ver Logs de Test

### Con más verbosidad
```bash
./gradlew test --info
```

### Ver logs de una clase específica
```bash
./gradlew test --tests "*UseCaseTest" --info
```

### Capturar en archivo
```bash
./gradlew test > test-output.txt 2>&1
```

---

## Integración Continua (CI)

En tu CI/CD pipeline:

```yaml
# GitHub Actions ejemplo
name: Tests
on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - uses: actions/setup-java@v2
        with:
          java-version: '11'
      - run: ./gradlew test
```

---

## Checklist Pre-Commit

Antes de hacer commit:

- [ ] `./gradlew test` ✅ todos pasan
- [ ] `./gradlew build` ✅ compila
- [ ] No hay warnings críticos
- [ ] Cobertura > 80%

---

## Tips & Tricks

### Ejecutar solo tests sin build
```bash
./gradlew test --no-build
```

### Ejecutar en modo watch (re-ejecuta al cambiar código)
```bash
./gradlew test --watch
```

### Ver árbol de dependencias de test
```bash
./gradlew :ecs-core:dependencies --configuration testCompile
```

### Limpiar y re-test
```bash
./gradlew cleanTest test
```

---

## Reportes Generados

Después de ejecutar `./gradlew test`, los reportes aparecen en:

```
build/
├─ reports/
│  └─ tests/test/
│     ├─ index.html (REPORTE PRINCIPAL)
│     ├─ classes/
│     └─ packages/
└─ test-results/
   └─ test/
      ├─ TEST-*.xml (JUnit XML format)
      └─ binary/
```

---

## Abrir Reporte HTML

### Windows
```bash
start build\reports\tests\test\index.html
```

### macOS
```bash
open build/reports/tests/test/index.html
```

### Linux
```bash
xdg-open build/reports/tests/test/index.html
```

---

## Validar Compilación Sin Tests

```bash
./gradlew build -x test
```

Útil para verificar que el código compila sin ejecutar tests.

---

## Resumen de Comandos

| Comando | Propósito |
|---------|----------|
| `./gradlew test` | Ejecutar todos los tests |
| `./gradlew test --info` | Tests con más detalles |
| `./gradlew test --tests ".*UseCase.*"` | Tests específicos |
| `./gradlew build -x test` | Build sin tests |
| `./gradlew test --parallel` | Tests en paralelo |
| `./gradlew cleanTest` | Limpiar resultados |
| `./gradlew test --fail-fast` | Parar en primer fallo |

---

## ✅ Validación Final

Para validar que todo funciona:

```bash
# 1. Compilar
./gradlew clean build -x test

# 2. Ejecutar tests
./gradlew test

# 3. Ver reporte
./gradlew test && open build/reports/tests/test/index.html

# Si TODO sale ✅, ¡listo!
```

---

**Nota:** Todos los tests son independientes y thread-safe.  
Pueden ejecutarse en paralelo sin problemas.


