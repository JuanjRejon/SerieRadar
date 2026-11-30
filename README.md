# SerieRadar

SerieRadar es una app Android en Kotlin para buscar series y consultar su ficha con la [API pública de TVmaze](https://www.tvmaze.com/api). Es una prueba técnica para practicar Clean Architecture, flujo unidireccional de datos, inyección de dependencias, concurrencia cancelable, caché y testing.

- **Búsqueda:** muestra el título y el año de estreno si está disponible. Distingue el estado inicial, la carga, los resultados, la ausencia de coincidencias y el error con reintento.
- **Detalle:** carga la serie por su ID y muestra el póster, los géneros, el idioma, la fecha de estreno y el estado. Al volver, se conservan la consulta y los resultados de búsqueda.

## Arquitectura

Las dependencias apuntan hacia **Domain**. Presentación consume interfaces de casos de uso, y Data implementa el contrato `TvShowRepository`. Koin configura qué implementaciones recibe cada clase mediante inyección por constructor.

```mermaid
flowchart LR
    Presentation["Presentación: Compose y ViewModels"] --> Domain["Dominio: casos de uso y contratos"]
    Data["Datos: repositorio y fuentes"] --> Domain
    Data --> TVmaze["TVmaze: Retrofit y OkHttp"]
    Data --> Room["Caché: Room"]
    DI["Inyección de dependencias: Koin"] -.-> Presentation
    DI -.-> Domain
    DI -.-> Data
```

| Paquete | Responsabilidad |
| --- | --- |
| [`domain`](app/src/main/java/com/juanjoserejon/serieradar/domain) | Modelos, `DomainResult`, `DomainError`, contrato del repositorio y casos de uso `SearchTvShowsUseCase` y `GetTvShowDetailUseCase`. Se puede probar en la JVM sin Android, red ni base de datos. |
| [`data`](app/src/main/java/com/juanjoserejon/serieradar/data) | `TvShowRepositoryImpl`, fuentes de datos remota y local, DTO de TVmaze, entidades de Room y mapeos. El repositorio decide cuándo usar caché o red y convierte los fallos a tipos de dominio. |
| [`presentation`](app/src/main/java/com/juanjoserejon/serieradar/presentation) | Pantallas, contratos MVI, ViewModels, navegación y tema. Los ViewModels llaman a casos de uso; los composables muestran su estado y envían acciones. |
| [`di`](app/src/main/java/com/juanjoserejon/serieradar/di) | Definiciones de Koin y fábricas para conectar las capas. Permite sustituir colaboradores en tests desde la configuración de inyección. |

### Por qué un único módulo Gradle

**SerieRadar usa un solo módulo Gradle, `:app`.** Para una prueba sencilla de dos pantallas, una estructura multimodular añadiría scripts de compilación y dependencias entre módulos para un beneficio pequeño. La separación por paquetes y contratos mantiene las responsabilidades claras y permite probarlas de forma independiente, con una estructura proporcional al alcance del ejercicio. Es una decisión para evitar complejidad y sobreingeniería.

### Inyección de dependencias

**Koin** permite declarar el grafo con un DSL de Kotlin y suministrar los colaboradores por constructor. [`MainApplication`](app/src/main/java/com/juanjoserejon/serieradar/MainApplication.kt) inicia Koin con [`appModule`](app/src/main/java/com/juanjoserejon/serieradar/di/AppModule.kt). El cliente HTTP, la base Room, las fuentes y el repositorio se comparten con `single`; los casos de uso sin estado se registran con `factory`. Cada destino resuelve su ViewModel con `koinViewModel()`.

El **Koin Compiler Plugin** usa `compileSafety = true` para comprobar el grafo al compilar. El destino de detalle pasa el ID de la ruta a Koin con `parametersOf(...)`. `@InjectedParam` indica que ese argumento del ViewModel se recibe al abrir la ficha.

## Presentación y concurrencia

**Kotlin** permite modelar datos y estados con `data class` y `sealed interface`. **Jetpack Compose** y **Material 3** permiten renderizar cada pantalla a partir de su estado y revisar sus variantes en previews con datos estáticos. Las colecciones de `kotlinx.collections.immutable` protegen las listas publicadas en el estado frente a modificaciones posteriores.

Cada pantalla sigue un flujo unidireccional (MVI):

1. La interfaz envía una `UiAction` al ViewModel mediante `onAction`.
2. El ViewModel llama al caso de uso y publica un `UiState` inmutable en un `StateFlow` de solo lectura. Compose lo observa con `collectAsStateWithLifecycle()`.
3. Las acciones puntuales de navegación se representan como `UiEffect`. Se emiten por un `Channel` y se recogen por separado mientras el destino está en `RESUMED`.

**Navigation Compose** permite mantener un ViewModel por entrada del `NavHost`. Búsqueda y Detalle son destinos con rutas tipadas. Al seleccionar un resultado solo se pasa el ID: la ficha se obtiene de forma independiente de la lista, y la entrada de búsqueda se conserva en la pila para recuperar su estado al volver.

### Búsqueda cancelable

Las **corrutinas de Kotlin** conectan el `viewModelScope` con los casos de uso y las peticiones `suspend` de Retrofit. Esto permite cancelar la llamada HTTP desde la capa que controla la interacción del usuario.

- Al cambiar la consulta, [`SearchViewModel`](app/src/main/java/com/juanjoserejon/serieradar/presentation/search/SearchViewModel.kt) cancela el `Job` anterior. Si hay texto, sustituye enseguida el contenido por el estado de carga de la nueva búsqueda. El nuevo trabajo espera **300 ms** antes de consultar, para evitar una petición por cada tecla al escribir rápido.
- Solo un trabajo activo puede publicar su respuesta (`ensureActive()`). Una respuesta tardía queda descartada aunque el usuario vuelva a escribir el mismo texto.
- Al limpiar la consulta, se cancela el trabajo en curso y se recupera el estado inicial. La cancelación se propaga sin convertirse en un error de interfaz.

## Red, caché e imágenes

### API pública de TVmaze

Se eligió **TVmaze** porque ofrece búsqueda, detalle y pósteres sin requerir cuenta, clave ni autenticación. La URL base de la API es `https://api.tvmaze.com/`.

| Operación | Endpoint | Respuesta JSON | Ejemplo |
| --- | --- | --- | --- |
| Búsqueda | `GET /search/shows?q={consulta}` | Lista de coincidencias con `score` y `show`. La app usa `show` y conserva el orden de relevancia de TVmaze. | [Buscar The Office](https://api.tvmaze.com/search/shows?q=the%20office) |
| Detalle | `GET /shows/{id}` | Objeto de la serie directamente, sin envoltorio. | [Ficha con ID 526](https://api.tvmaze.com/shows/526) |

**Retrofit** declara ambos endpoints como funciones `suspend` y codifica el parámetro `q` a partir del texto de búsqueda. **OkHttp** ejecuta las peticiones por HTTPS, permite su cancelación e identifica la app mediante `User-Agent`.

**`kotlinx.serialization`** convierte el JSON en DTO con `@Serializable` y `@SerialName`. `ignoreUnknownKeys = true` permite que TVmaze añada campos sin romper el cliente. Los DTO se convierten a modelos de dominio en [los mapeos de Data](app/src/main/java/com/juanjoserejon/serieradar/data/mapping/TvmazeMappers.kt), de modo que la interfaz no depende del formato de la API. En una lista deserializada, se conserva la primera coincidencia válida por ID y el orden de relevancia. Una lista realmente vacía es un resultado correcto; una lista no vacía con todas las filas inválidas se trata como `InvalidResponse`.

### Caché por consulta

**Room** aporta un DAO tipado y transacciones SQLite. Se usa una base **en memoria**, suficiente para conservar búsquedas durante el proceso de la app. **KSP** ejecuta el compilador de Room para generar la implementación del DAO y de la base.

El [repositorio](app/src/main/java/com/juanjoserejon/serieradar/data/repository/TvShowRepositoryImpl.kt) aplica la política:

1. Usa la misma consulta para la red y la caché: recorta espacios en los extremos y conserva mayúsculas y acentos. Las consultas en blanco no se envían.
2. Si la entrada tiene menos de **3 minutos** desde la actualización exitosa, devuelve sus resultados sin llamar a TVmaze. Una respuesta `[]` también se guarda.
3. Si la entrada no existe o ha expirado, consulta la red. Una respuesta válida reemplaza los resultados, su orden y la marca de tiempo en una transacción. Un fallo o una cancelación no renueva la entrada ni hace que datos expirados vuelvan a servirse como vigentes.

El TTL es configurable y el reloj se inyecta para comprobar la expiración y su límite exacto sin esperas reales.

### Errores y límite de peticiones

`DomainResult` distingue los éxitos de los fallos esperados. La capa de datos traduce los problemas de conexión, las respuestas inválidas y los errores HTTP a `DomainError`. Por ejemplo, un `404` de detalle muestra **«No se encontró la serie»**. Solo los errores `Recoverable` ofrecen **Reintentar**.

[TVmaze documenta](https://www.tvmaze.com/api#rate-limiting) que admite al menos 20 peticiones cada 10 segundos por IP y puede devolver `429` si se supera ese ritmo. Ante un `429`, [`TvmazeRateLimiter`](app/src/main/java/com/juanjoserejon/serieradar/data/remote/TvmazeRateLimiter.kt) aplica una pausa compartida entre búsqueda y detalle. Respeta `Retry-After` si es válido y aplica una pausa por defecto de tres segundos si no lo es o si falta. Usa un reloj monotónico para medir el plazo. El reintento es manual y la interfaz muestra un mensaje sin indicar el plazo. Las búsquedas con una entrada vigente siguen disponibles porque el repositorio lee la caché antes de recurrir a la red.

### Pósteres

**Coil** carga los pósteres en Compose con `AsyncImage` y `coil-network-okhttp`. El mapeo prefiere la URL HTTPS de `image.original` y usa `image.medium` si la original no es utilizable. Un recurso local sustituye al póster si no hay imagen o si la carga falla, para que el resto de la ficha siga siendo legible.

## Compilar y ejecutar

- Android Studio con el **SDK de compilación 37.1** y **JDK 21** para Gradle. La app admite dispositivos desde **API 24**.
- El repositorio incluye el **Gradle Wrapper**. Las versiones están centralizadas en [`gradle/libs.versions.toml`](gradle/libs.versions.toml) y el **BOM de Compose** alinea sus bibliotecas.
- No se necesita una clave de TVmaze. Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta `app` en un emulador o dispositivo Android.

```bash
./gradlew :app:assembleDebug
```

Para probar el flujo, busca **The Office**, abre el resultado de **2005**, revisa el póster y los campos de la ficha y pulsa **Volver**. La consulta y la lista deben seguir visibles.

## Pruebas

### JVM

[`app/src/test`](app/src/test) usa **JUnit Jupiter** con JUnit Platform y las anotaciones y aserciones de **`kotlin.test`**. **MockK** simula colaboradores, **Coroutines Test** permite controlar el tiempo del debounce y la cancelación, y **Turbine** comprueba los efectos de navegación que emiten los Flows.

La suite comprueba los casos de uso, la integración con Retrofit usando respuestas locales, los mapeos, los errores, el TTL y las transiciones de estado de los ViewModels. En estos tests se usa `okhttp-jvm` para ejecutar la integración HTTP en la JVM local sin depender de las clases stub de Android. La JVM de tests permite cargar el agente que usa MockK y desactiva la caché de clases compartidas (CDS), porque MockK añade clases al *bootstrap classpath*.

```bash
./gradlew :app:testDebugUnitTest
```

### Instrumentadas

[`app/src/androidTest`](app/src/androidTest) usa **AndroidX Test**, **JUnit 4** y **Compose UI Test** para comprobar la app en un emulador o dispositivo. El runner de pruebas arranca una `Application` que sustituye el repositorio en Koin para los escenarios de interfaz. Los datos son fijos y las pruebas no dependen de llamadas reales a TVmaze.

| Test | Qué comprueba |
| --- | --- |
| [`SearchDetailNavigationTest`](app/src/androidTest/java/com/juanjoserejon/serieradar/presentation/navigation/SearchDetailNavigationTest.kt) | Selección por ID entre series con el mismo título, carga de la ficha y conservación de la consulta y la lista al volver. |
| [`SearchCacheDataSourceRoomTest`](app/src/androidTest/java/com/juanjoserejon/serieradar/data/local/room/SearchCacheDataSourceRoomTest.kt) | Reemplazo de una entrada en Room con SQLite real, orden de resultados, marca de tiempo y distinción entre una entrada vacía y una ausente. |
| [`SearchRetryTest`](app/src/androidTest/java/com/juanjoserejon/serieradar/presentation/search/SearchRetryTest.kt) | Mensaje de error y botón **Reintentar** tras un fallo de conexión simulado. Tras reintentar la misma consulta, los resultados sustituyen al error. |

Con un emulador o dispositivo conectado:

```bash
./gradlew :app:connectedDebugAndroidTest
```

## Atribución de datos

La pantalla de búsqueda enlaza a **TVmaze**. En el detalle, el crédito abre la página pública de la serie que indica el campo `url`, distinta del endpoint que devuelve el JSON. Los datos de TVmaze se distribuyen bajo [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), según su [política de licencia](https://www.tvmaze.com/api#licensing). La ficha incluye el crédito y el enlace a la misma licencia para los datos adaptados que muestra la app.
