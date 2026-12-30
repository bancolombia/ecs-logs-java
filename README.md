<!-- fullWidth: false tocVisible: false tableWrap: true -->
# Librería de Logging ECS

![Diagram](./docs/componentes.png)

# **Descripción General**

La **Librería de Logging ECS** es una biblioteca basada en Java diseñada para generar logs estructurados que cumplen con el formato del `Elastic Common Schema (ECS)`. Soporta los paradigmas de programación imperativa y reactiva, para proyectos Java generados a partir de plantillas (scaffold). La biblioteca facilita la generación de logs con un esquema previamente definido, permitiendo un y análisis de los logs de request/response/error.

## **Módulos**

La librería está compuesta por cuatro módulos principales:

**ecs-model:** Define las estructuras de datos y el esquema necesario para que los logs cumplan con el estándar ECS. Este módulo es una dependencia para los demás módulos.\
**ecs-core:** Contiene la lógica central para construir logs en formato ECS, utilizando ecs-model para las definiciones de esquema.\
**ecs-imperative:** Proporciona funcionalidad de logging para proyectos que siguen un enfoque de programación imperativa, utilizando ecs-core.\
**ecs-reactive:** Proporciona funcionalidad de logging para proyectos que siguen un enfoque de programación reactiva (ej. Project Reactor), también utilizando ecs-core.

## **Prerrequisitos**

**Java:** Versión 25 LTS o superior.\
**Gradle:** Para la gestión de dependencias.\
**Azure DevOps:** Para pipelines de CI/CD.

## Migración a la versión 3.0.0

La versión `3.0.0` requiere Java 25 LTS o superior. Los proyectos que consuman la librería deben compilar y ejecutarse con Java 25 y Gradle 9.1.0 o superior.

## Publicación y validación local

Con JDK 25 instalado, publica los módulos en el repositorio Maven local (`~/.m2/repository`):

```bash
./gradlew clean publishToMavenLocal -Pversion=3.0.0
```

Después, compila el ejemplo reactivo usando esa versión local:

```bash
./gradlew -p examples/ecs_logs_reactive_test clean build
```

Esto no publica artefactos en Maven Central ni en el repositorio interno.

Para validar también las pruebas de mutación y los reportes que genera CI:

```bash
./gradlew clean build jacocoMergedReport --no-daemon --continue -Denv.ci=true
```

La configuración compartida de los módulos utiliza PIT 1.20.1 (ASM 9.8) y
JaCoCo 0.8.14 para analizar bytecode de Java 25. La versión del motor PIT
se configura en `main.gradle`, independientemente de la versión del plugin Gradle.

## Uso en Proyectos generados con Scaffold

La Librería de Logging ECS está diseñada para integrarse fácilmente en proyectos Java.

### Proyectos Imperativos/Reactivo

**Agregar Dependencia:** Incluye `ecs-model` en el `main.gradle` principal como se muestra posteriomente.

```
subprojects {  
	apply plugin: 'java'  
	apply plugin: 'jacoco'  
	apply plugin: 'io.spring.dependency-management'  
	apply plugin: 'info.solidsoft.pitest'
	compileJava.dependsOn validateStructure  

	java {  
	   sourceCompatibility = JavaVersion.VERSION_25
	   targetCompatibility = JavaVersion.VERSION_25
	}  

	//build.dependsOn 'pitest'  

	test {  
	   useJUnitPlatform()  
	}  

	dependencies {  
		...  

		implementation 'co.com.bancolombia:ecs-model:<library-version>'  
	}
}
```

Configurar en el **whitelistedDependencies** la librería para evitar el error en la tarea de **validate-structure** de scaffold\
[validate-structure](https://bancolombia.github.io/scaffold-clean-architecture/docs/tasks/validate-structure)

En la clase de excepción ejemplo `BusinessException` o `AppException` debe extender de la clase `BusinessExceptionECS` del modelo de la librería\
ejemplo:

```
package co.com.bancolombia.model.exception;  
  
import co.com.bancolombia.ecs.model.management.BusinessExceptionECS;  
  
public class BusinessException extends BusinessExceptionECS {  
 
    ...
  
    public BusinessException(ConstantBusinessException value) {  
        super(value);  
    } 
    ... 

 }
```

En la clase de las constantes de las excepciones ejemplo `ConstantBusinessException`  debe implementar la interfaz `ErrorManagement` del modelo de la librería\
ejemplo:

```
package co.com.bancolombia.model.exception;  
  
import co.com.bancolombia.ecs.model.management.ErrorManagement;  
   
import static java.net.HttpURLConnection.HTTP_INTERNAL_ERROR;  
  
public enum ConstantBusinessException implements ErrorManagement {

    ...
    DEFAULT_EXCEPTION(HTTP_INTERNAL_ERROR,  
        CodeMessage.INITIAL_CODE_DETAIL,  
        BusinessCode.BASIC_INITIAL_CODE,  
        InternalMessage.TECHNICAL_ERROR,  
        CodeLog.LOG500_00),
   ...

}
```

### Proyectos Imperativos

**Agregar Dependencia:** Incluye `ecs-imperative` en el `build.gradle` del modulo de aplicación donde se encuentra el Main application como se muestra posteriomente.

```
dependencies {  
	... 

	implementation 'co.com.bancolombia:ecs-imperative:<library-version>'  
}       
```

Importar la configuracion de el `ImperativeLogsConfiguration` en la clase de main principal:

```
package co.com.bancolombia;  
  
import co.com.bancolombia.ecs.application.ImperativeLogsConfiguration;  
import org.springframework.boot.SpringApplication;  
import org.springframework.boot.autoconfigure.SpringBootApplication;  
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;  
import org.springframework.context.annotation.Import;  
  
@SpringBootApplication  
@ConfigurationPropertiesScan  
@Import(ImperativeLogsConfiguration.class)  
public class MainApplication {  
    public static void main(String[] args) {  
        SpringApplication.run(MainApplication.class, args);  
    }  
}
```

### Proyectos Reactivos

**Agregar Dependencia:** Incluye `ecs-reactive` en el `build.gradle` del modulo de aplicación donde se encuentra el Main application como se muestra posteriomente.

```
dependencies {  
	... 

	implementation 'co.com.bancolombia:ecs-reactive:<library-version>'  
}       
```

Importar la configuracion de el `ReactiveLogsConfiguration` en la clase de main principal:

```
package co.com.bancolombia;  
  
import co.com.bancolombia.ecs.application.ReactiveLogsConfiguration;  
import org.springframework.boot.SpringApplication;  
import org.springframework.boot.autoconfigure.SpringBootApplication;  
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;  
import org.springframework.context.annotation.Import;  
  
@SpringBootApplication  
@ConfigurationPropertiesScan  
@Import(ReactiveLogsConfiguration.class)  
public class MainApplication {  
    public static void main(String[] args) {  
        SpringApplication.run(MainApplication.class, args);  
    }  
}
```

**Salida:** Los logs se generan de manera transversal a todas las peticiones rest y errores del aplicativo en formato JSON ECS.

## Estructura del contrato de los logs:

# Variables de entorno ECS

**`Variables por default`**

```
spring:

  application:

    name: "ms_ecs"

  ecs:

    logs:

      request:

        replacement: ""

        patterns: ""

        delimiter: ""

        fields: ""

        allow-headers: ""

        excluded-paths: "/actuator"

        show: false

      response:

        replacement: ""

        delimiter: ""

        fields: ""

        patterns: ""

        show: false

      print-on-error:

        print-req-resp:

        print-req-resp-level:

      message-id:

        enable_auto_register_message_id:
```

| Variable de Entorno                                         | Descripción                                                                                    | Valor por Defecto |
| ----------------------------------------------------------- | ---------------------------------------------------------------------------------------------- | ----------------- |
| `spring.application.name`                                   | Nombre del servicio                                                                            | "ms_ecs"          |
| `spring.ecs.logs.request.replacement`                       | Reemplazos para campos en los logs de solicitudes                                              | ""                |
| `spring.ecs.logs.request.patterns`                          | Patrones a filtrar el json de las solicitudes                                                  | ""                |
| `spring.ecs.logs.request.delimiter`                         | Delimitador utilizado para separar campos en las variables de solicitudes                      | ""                |
| `spring.ecs.logs.request.fields`                            | Campos a aplicar la sanitización en los logs de solicitudes                                    | ""                |
| `spring.ecs.logs.request.allow-headers`                     | Encabezados HTTP permitidos para incluir en los logs de solicitudes                            | ""                |
| `spring.ecs.logs.request.excluded-paths`                    | Rutas excluidas del registro de solicitudes                                                    | "/actuator"       |
| `spring.ecs.logs.request.show`                              | Indica si se deben mostrar los logs de las solicitudes                                         | false             |
| `spring.ecs.logs.response.replacement`                      | Reemplazos para campos en los logs de respuestas                                               | ""                |
| `spring.ecs.logs.response.delimiter`                        | Delimitador utilizado para separar campos de las variables de respuestas                       | ""                |
| `spring.ecs.logs.response.fields`                           | Campos a aplicar la sanitización en los logs de respuestas                                     | ""                |
| `spring.ecs.logs.response.patterns`                         | Patrones a buscar en los logs de respuestas                                                    | ""                |
| `spring.ecs.logs.response.show`                             | Indica si se deben mostrar los logs de las respuestas                                          | false             |
| `spring.ecs.logs.print-on-error.print-req-resp`             | Activa la impresión condicional de request/response solo en errores                            | null              |
| `spring.ecs.logs.print-on-error.print-req-resp-level`       | Nivel único de excepción que dispara la impresión (`BusinessExceptionECS`, `Exception`, `Throwable`) | null              |
| `adapter.ecs.logs.message-id.enable_auto_register_message_id` | Controla la autogeneración del `message-id` UUID por request. Solo acepta `"true"` o `"false"` | *(no declarada)*  |

## Gestión automática de `message-id`

Esta funcionalidad permite que la librería genere y propague automáticamente un identificador único (`message-id` UUID) por cada request HTTP entrante, con comportamiento configurable vía YAML sin necesidad de cambios en el código del microservicio consumidor.

### Variable de configuración

```yaml
adapter:
  ecs:
    logs:
      message-id:
        enable_auto_register_message_id: "true"   # "true" | "false" | (omitir)
```

| Variable                                                    | Tipo   | Descripción                                                                                                    | Valor por Defecto |
| ----------------------------------------------------------- | ------ | -------------------------------------------------------------------------------------------------------------- | ----------------- |
| `spring.ecs.logs.message-id.enable_auto_register_message_id` | String | Controla la autogeneración del `message-id`. Solo acepta `"true"` o `"false"` (valores distintos fallan al arrancar) | *(no declarada)*  |

> **Por qué el tipo es `String` y no `Boolean`?** Spring Boot convierte silenciosamente `"yes"`, `"on"`, `"1"` → `true` con tipo `Boolean`. Con tipo `String` + validador explícito, cualquier valor no permitido lanza un error al iniciar la aplicación.

### Comportamiento según configuración

| Valor YAML                    | Header enviado por el cliente | Header ausente en request      | Excepción sin `message-id` previo |
| ------------------------------ | ----------------------------- | ------------------------------ | ------------------------------- |
| *(no declarada)*               | Se propaga tal como viene     | No se genera UUID (`null`)     | Se genera UUID siempre          |
| *(declarada sin valor / blanco)* | Se propaga tal como viene   | No se genera UUID (`null`)     | Se genera UUID siempre          |
| `"false"`                      | Se propaga tal como viene     | No se genera UUID (`null`)     | Se genera UUID siempre          |
| `"true"`                       | Se propaga tal como viene     | Se genera UUID automáticamente | Se genera UUID siempre          |

> El header del cliente **siempre se propaga**, independientemente del valor configurado. La diferencia entre modos solo aplica cuando el cliente **no** envía el header.

> **Clave declarada sin valor:** si el microservicio consumidor escribe `enable_auto_register_message_id:` en su YAML sin asignarle un valor, Spring Boot la enlaza como cadena vacía (`""`), no como `null`. La librería trata ese caso igual que la propiedad no declarada: **no falla al arrancar** y el comportamiento por defecto es inactivo.

> Las **excepciones siempre tienen trazabilidad**: `resolveForException` genera UUID incondicionalmente cuando no hay un `message-id` previo, sin importar el valor de `enable_auto_register_message_id`.

### Normalización del header

El header se reconoce en cualquiera de sus variantes: `message-id`, `Message-Id`, `messageId`, `message_id`. Internamente se normaliza a la clave canónica `message-id`.

---

## Impresión condicional de request/response (`print-on-error`)

Esta funcionalidad permite que el cuerpo de request y response **solo se imprima cuando ocurre un error** que coincida con los tipos configurados. Es útil para reducir el volumen de logs en peticiones exitosas sin perder visibilidad en los errores.

### Variables de configuración

```yaml
adapter:
  ecs:
    logs:
      print-on-error:
        print-req-resp: true
        print-req-resp-level: "Throwable"
```

| Variable                                             | Tipo    | Descripción                                                                                                       | Valor por Defecto  |
| ---------------------------------------------------- | ------- | ----------------------------------------------------------------------------------------------------------------- | ------------------ |
| `adapter.ecs.logs.print-on-error.print-req-resp`     | Boolean | Activa la impresión condicional de request/response solo en errores                                               | `null` (desactivado) |
| `adapter.ecs.logs.print-on-error.print-req-resp-level` | String  | Nivel único de excepción que dispara la impresión. Valores permitidos: `BusinessExceptionECS`, `Exception`, `Throwable` | `null`             |

### Comportamiento

| `print-on-error.print-req-resp` | `print-on-error.print-req-resp-level` | Resultado                                                                        |
| ----------------------------- | ----------------------------------- | -------------------------------------------------------------------------------- |
| `null` / `false`              | —                                   | Comportamiento estándar (usa `request.show`, `response.show` y sampling normalmente) |
| `true`                        | `"Throwable"`                       | Imprime request/response para cualquier `Throwable`                              |
| `true`                        | `"Exception"`                       | Imprime request/response para cualquier `Exception` (incluye `BusinessExceptionECS`) |
| `true`                        | `"BusinessExceptionECS"`            | Imprime request/response solo para `BusinessExceptionECS` y subclases            |
| `true`                        | `null` | ""                         | No imprime nada                                                                  |

### Precedencia y efectos

Cuando `print-on-error.print-req-resp: true`:

- **Desactiva `request.show` y `response.show`**: La impresión de body pasa a ser controlada exclusivamente por esta funcionalidad.
- **Suspende el sampling**: Las reglas de muestreo (`rules20XJson`, `rules40XJson`) no aplican. Los errores que coincidan con el nivel configurado siempre se imprimen.
- **Excluded paths**: Siguen funcionando normalmente (se aplican antes de la lógica de `print-on-error`).
- **Validación temprana**: Si `print-req-resp-level` tiene un valor diferente a `BusinessExceptionECS`, `Exception` o `Throwable`, la aplicación falla en la inicialización de configuración con un mensaje explícito.

### Coincidencia de errores

La coincidencia se realiza con un **nivel único jerárquico** definido en `print-on-error.print-req-resp-level`. Ejemplos:

- `"BusinessExceptionECS"` → coincide con `BusinessExceptionECS` y todas sus subclases (ej. `BusinessException` del MS consumidor)
- `"Exception"` → coincide con todas las excepciones
- `"Throwable"` → coincide con todas las implementaciones de la interfaz Throwable (ej. excepciones, errores)
- `null` o `""` → no coincide con ningún error, no se imprime nada

### Ejemplo de uso

Para imprimir request/response **solo cuando ocurra un `BusinessExceptionECS`**:

```yaml
adapter:
  ecs:
    logs:
      print-on-error:
        print-req-resp: true
        print-req-resp-level: "BusinessExceptionECS"
```

## TimerLogger

Registra las clases recorridas por una petición e imprime un log ECS si la petición supera el timeout.
**Por defecto está desactivado.**

| Variable | Default | Valores admitidos | Código |
|---|---|---|---|
| `ecs_java_enable_timer_logger` | `false` | `true` \| `false` | ECS-TL-001 |
| `ecs_java_timer_logger_timeout` | `10s` | `500ms`, `10s`, `1m`, ISO-8601. Rango `[100ms - 5m]` | ECS-TL-002 / 003 |
| `ecs_java_enable_timer_logger_aop` | `false` | `true` \| `false` | ECS-TL-005 |
| `ecs_java_timer_logger_aop_base_package` | `co.com.bancolombia` | Paquete Java válido, distinto de `co.com.bancolombia.ecs` | ECS-TL-006 / 007 |
| `ecs_java_timer_logger_depth` | `4` | `1` - `9999`; `0000` = registrar hasta el final de la petición | ECS-TL-008 |

```yaml
adapter:
  ecs:
    logs:
      timer-logger:
        ecs_java_enable_timer_logger: true
        ecs_java_timer_logger_timeout: 10s
        ecs_java_enable_timer_logger_aop: true
        ecs_java_timer_logger_aop_base_package: co.com.bancolombia
        ecs_java_timer_logger_depth: 4
```

> La profundidad acota la memoria por petición: con `4` se guardan como máximo 4 registros.
> Con `0000` la lista crece con cada clase distinta invocada hasta que la petición termina.

## Gestión de excepciones de la librería

Todas las excepciones heredan de `LibraryException` (`infra.shared.exceptions`) y llevan un código conocido
del catálogo (`ConstantLibraryException` para códigos transversales `ECS-LIB-xxx`, `ConstantLibraryException`
para `ECS-TL-xxx`).

| Tipo | Clase | Cuándo | Efecto |
|---|---|---|---|
| Validación | `ValidationException` (ej. `ValidationException`) | Un parámetro tiene un valor fuera de su dominio (`ECS-TL-0xx`) | **Detiene el arranque** de la aplicación (fail-fast) y el build si se valida en pruebas |
| Característica | `FeatureException` | Falla en tiempo de ejecución de una característica (`ECS-TL-1xx`) | **No detiene el flujo**: se imprime con `PrintLog` |

Los logs que no generan excepción se imprimen centralizados con `PrintLog`:

```java
PrintLog.print(ConstantLibraryException.NO_CLASSES_REGISTERED, requestId);
PrintLog.printException(new FeatureException(ConstantLibraryException.TIMER_EXECUTION_ERROR, error, requestId));
```

Formato estándar: `[CODIGO] [CARACTERISTICA] mensaje`, por ejemplo:

```
[ECS-TL-102] [TimerLogger] No hay clases registradas al vencer el timeout para requestId: 6f47d9ca-...
[ECS-TL-008] [TimerLogger] Valor no admitido para 'adapter.ecs.logs.timer-logger.ecs_java_timer_logger_depth': 'abc'. ...
```

El nivel (`INFO`, `WARNING`, `ERROR`, `CRITICAL`) lo define cada código del catálogo (`LogLevelError`).
Para agregar un nuevo código: añadirlo al enum de la característica respetando el rango `0xx` (validación) o `1xx` (ejecución).

# Contrato del Esquema de Logs ECS

Definición de la estructura de los logs generados por la Librería de Logging ECS. A continuación, se describe la estructura de los logs para los niveles `INFO` y `ERROR`, especificando los campos, sus tipos de datos y su obligatoriedad.

---

## Estructura General del Log

| Campo          | Tipo de Dato  | Descripción                                                      | Obligatorio |
| -------------- | ------------- | ---------------------------------------------------------------- | ----------- |
| messageId      | String (UUID) | Identificador único del mensaje en formato UUID.                 | Sí          |
| date           | String        | Fecha y hora del evento en formato `DD/MM/YYYY HH:MM:SS:SSSS`.   | Sí          |
| service        | String        | Nombre del servicio que genera el log (ej. `ms_actor`).          | Sí          |
| consumer       | String        | Identificador del consumidor o cliente que realiza la solicitud. | Sí          |
| additionalInfo | Object        | Información adicional sobre la solicitud (ver detalle abajo).    | Sí          |
| level          | String        | Nivel del log (`INFO` o `ERROR`).                                | Sí          |
| error          | Object/Null   | Detalles del error (presente en logs `ERROR`, `null` en `INFO`). | No          |

---

## Detalle de `additionalInfo`

### Campos principales

| Campo          | Tipo de Dato | Descripción                                     | Obligatorio | Notas                       |
| -------------- | ------------ | ----------------------------------------------- | ----------- | --------------------------- |
| method         | String       | Método HTTP utilizado (ej. `POST`, `GET`).      | Sí          |                             |
| uri            | String       | URI de la solicitud (ej. `/actors/retrieveUser`). | Sí          |                             |
| headers        | Object       | Cabeceras HTTP de la solicitud.                 | Sí          | Ver detalle de subcampos.   |
| requestBody    | Object       | Cuerpo de la solicitud.                         | Sí          | Varía según el tipo de log. |
| responseBody   | Object/Null  | Cuerpo de la respuesta.                         | No          | Presente en logs `INFO`.    |
| responseResult | String       | Resultado de la respuesta (ej. `OK`).           | Sí          |                             |
| responseCode   | String       | Código de estado HTTP (ej. `200`, `400`).       | Sí          |                             |

---

### Subcampos de `headers`

| Campo       | Tipo de Dato  | Descripción                      | Obligatorio | Notas                                 |
| ----------- | ------------- | -------------------------------- | ----------- | ------------------------------------- |
| code        | String        | Código del consumidor (ej. `CAP`). | No          | Coincide con `consumer` en la raíz.   |
| message-id  | String (UUID) | Identificador del mensaje.       | Sí          | Coincide con `messageId` en la raíz.  |
| aid-creator | String        | Identificador del creador.       | No          | Ej. `A8A77339260DA412B8238F21BBC1CF398` |

---

### Subcampos de `requestBody`

#### Para logs en el que nos e puede convertir el body en json

| Campo | Tipo de Dato | Descripción                              | Obligatorio |
| ----- | ------------ | ---------------------------------------- | ----------- |
| raw   | String       | Cuerpo de la solicitud como texto plano. | No          |

| Campo                 | Tipo de Dato  | Descripción                      | Obligatorio |
| --------------------- | ------------- | -------------------------------- | ----------- |
| meta                  | Object        | Metadatos de la respuesta.       | No          |
| meta.\_messageId      | String (UUID) | Identificador único del mensaje. | No          |
| meta.\_requestDateTime | String        | Fecha y hora de la solicitud.    | No          |
| data                  | Object        | Datos de la respuesta.           | No          |

---

### Subcampos de `responseBody` (Solo logs `INFO`)

#### Para logs en el que nos e puede convertir el body en json

| Campo | Tipo de Dato | Descripción                              | Obligatorio |
| ----- | ------------ | ---------------------------------------- | ----------- |
| raw   | String       | Cuerpo de la solicitud como texto plano. | No          |

| Campo                 | Tipo de Dato  | Descripción                      | Obligatorio |
| --------------------- | ------------- | -------------------------------- | ----------- |
| meta                  | Object        | Metadatos de la respuesta.       | No          |
| meta.\_messageId      | String (UUID) | Identificador único del mensaje. | No          |
| meta.\_requestDateTime | String        | Fecha y hora de la solicitud.    | No          |
| data                  | Object        | Datos de la respuesta.           | No          |

---

## Detalle de `error` (Solo logs `ERROR`)

| Campo                 | Tipo de Dato | Descripción                                | Obligatorio |
| --------------------- | ------------ | ------------------------------------------ | ----------- |
| type                  | String       | Código del error (ej. `SAER400-01-11`).    | Sí          |
| message               | String       | Mensaje descriptivo del error.             | Sí          |
| description           | String       | Descripción detallada del error.           | Sí          |
| optionalInfo          | Object       | Información adicional del error.           | No          |
| optionalInfo.OPTIONAL | String       | Detalle adicional. Ej. falta de cabeceras. | No          |

---

## Diagrama de Secuencia

### Java Reactivo

![Diagram](./docs/secuencia_reactivo.png)

---

### Java Imperativo

![Diagram](./docs/secuencia_imperativo.png)