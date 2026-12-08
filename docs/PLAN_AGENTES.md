# Plan de equipo y flujo de trabajo: aftrEvents

Este documento es un plan para quien lo ejecute (el orquestador o una persona). No ejecuta nada por sí mismo. Los tipos de agente vienen de la lista que dio el usuario (kotlin-specialist, mobile-app-developer, database-optimizer, security-engineer, test-automator, code-reviewer, debugger, general-purpose). No he comprobado que existan definiciones de esos agentes en este repo. Si alguno falta, sustituirlo por `general-purpose` con el mismo prompt.

## 1. Estado actual del código (leído, no supuesto)

- Pila: Kotlin 2.2.10, AGP 9.4.1, Compose BOM 2026.02.01, Room 2.8.5 con KSP 2.3.4, Navigation 2.10.2. minSdk 24, targetSdk y compileSdk 37.
- `AftrDatabase`: `version = 3`, entidades `Evento` y `Rrpp`, `exportSchema = false`, y `.fallbackToDestructiveMigration(true)`. Por tanto subir a la versión 4 sin migración es aceptable. Se pierden los datos locales. `cargarEjemplosSiVacia()` los vuelve a crear.
- `Evento` ya tiene `imagen: String`, aunque `FormularioViewModel` siempre guarda `""`. El cartel no necesita columna nueva. Ese campo guardará la ruta o URI del archivo copiado.
- `Evento` tiene `aforo`, `entradasCompradas` y `precioDesde`. `entradasRestantes()` y `estaAgotado()` salen de ahí.
- Compra actual, en `DetalleViewModel.comprar()`:
  - Hace `repo.comprarEntrada(evento)`, que lee, modifica y hace `@Update` de `Evento` con `entradasCompradas + 1`.
  - No es atómico, así que dos compras simultáneas pueden pisarse.
  - No hay entidad de entrada, ni tramos, ni datos de asistente, ni QR.
- "Mis entradas" (`EntradasScreen`, `EntradasViewModel`):
  - Lista eventos con `entradasCompradas > 0`, con un código falso `AFTR-%05d` basado en el id del evento.
  - No muestra entradas individuales.
- RRPP, estado a medio hacer:
  - Existen `Rrpp` (con FK a `Evento`, email único), `RrppDao`, `RrppRepository`, `AccesoRrppScreen` + `AccesoRrppViewModel` y `RrppEventoViewModel` (alta, activar/desactivar, `sumarVenta`).
  - `Pantalla.kt` ya declara `AccesoRrpp`, `PanelRrpp/{rrppId}` y `RrppEvento/{eventoId}`.
  - `AftrApp.kt` solo registra `Pantalla.Rrpp -> RrppScreen()`, y esa pantalla es un placeholder ("próximamente").
  - Faltan: la pantalla de gestión por evento (`RrppEventoScreen`), el panel del RRPP (`PanelRrppScreen`) y el cableado de rutas. `AccesoRrppScreen` nunca se usa.
  - No hay botón en `DetalleScreen` para gestionar RRPP, aunque existe `R.string.cd_gestionar_rrpp`.
- `AftrBottomBar.kt` no menciona RRPP. La pestaña RRPP sale de `itemsBarra` en `Pantalla.kt`.
- Manifest: sin permisos. Hacen falta `INTERNET` y `CAMERA`. `allowBackup="true"`, lo que expone la base de datos con DNI y emails. Ver la sección de seguridad.
- Tests: solo `ExampleUnitTest.kt` y `ExampleInstrumentedTest.kt`.
- `RrppEventoViewModel` usa `android.util.Patterns.EMAIL_ADDRESS`. Eso no funciona en tests unitarios JVM puros. La validación nueva debe ser Kotlin puro (Regex).
- Los 3 archivos con cambios sin commitear (`Evento.kt`, `AftrApp.kt`, `Pantalla.kt`) deben editarse sobre su contenido actual. Nadie debe hacer `git checkout` ni `git stash` sobre ellos.

## 2. Decisiones de diseño (contrato común para todos los agentes)

### 2.1 Esquema Room (versión 3 a 4, destructiva)

`@Database(entities = [Evento::class, Rrpp::class, Tramo::class, Entrada::class], version = 4, exportSchema = false)`. Se mantiene `fallbackToDestructiveMigration(true)`.

**`Tramo`** (tabla `tramos`), nuevo, en `data/local/Tramo.kt`:
- Campos:
  - `id: Long` (autoGenerate)
  - `eventoId: Long` (FK a `Evento` con CASCADE, indexado)
  - `nombre: String` (ej. "Early bird")
  - `precio: Double`
  - `cantidad: Int`
  - `vendidas: Int = 0`
  - `orden: Int`
- Reglas:
  - Tramo activo = el de menor `orden` con `vendidas < cantidad`.
  - `agotado` = `vendidas >= cantidad`.
  - Invariante `0 <= vendidas <= cantidad`.

**`Entrada`** (tabla `entradas`), nuevo, en `data/local/Entrada.kt`:
- Campos:
  - `id: Long`
  - `codigo: String` (UUID v4 con `UUID.randomUUID().toString()`, **índice único**)
  - `eventoId` (FK CASCADE, indexado)
  - `tramoId` (FK, indexado)
  - `rrppId: Long?` (opcional, atribución)
  - `nombre`, `apellidos`, `documento`, `email`
  - `precioPagado: Double`
  - `estado: String` (`"VALIDA"` o `"USADA"`; mejor un `enum class EstadoEntrada` con `TypeConverter` o guardado como String)
  - `fechaCompra: Long` (epoch ms)
  - `fechaValidacion: Long?` (epoch ms)

**Cambios en `Evento`**:
- Sin columnas nuevas. `imagen` guarda la ruta del archivo copiado.
- `aforo` y `entradasCompradas` se mantienen como contadores agregados:
  - `aforo` pasa a ser la suma de las `cantidad` de los tramos cuando existan tramos.
  - `entradasCompradas` se incrementa en la misma transacción de compra.
  - Si un evento no tiene tramos, la compra se rechaza con un mensaje. El formulario debe crear un tramo por defecto con `precioDesde` y `aforo`, para no romper el flujo actual.
- `precioDesde` se recalcula como el mínimo precio entre los tramos no agotados.

### 2.2 Operaciones atómicas (SQL), en `TramoDao`, `EntradaDao` y `RrppDao`

- Descontar stock:
  ```sql
  UPDATE tramos SET vendidas = vendidas + :n WHERE id = :tramoId AND vendidas + :n <= cantidad
  ```
  - Devuelve el número de filas afectadas. Si es 0, se lanza `SinStockException`.
- Validar entrada:
  ```sql
  UPDATE entradas SET estado='USADA', fechaValidacion=:ahora WHERE codigo=:codigo AND eventoId=:eventoId AND estado='VALIDA'
  ```
  - Si devuelve 1, OK. Si devuelve 0, se consulta el motivo con un `SELECT`: no existe, es de otro evento o ya está usada (incluida la fecha de uso).
- Sumar venta al RRPP: `UPDATE rrpp SET entradasVendidas = entradasVendidas + :n WHERE id = :id AND activo = 1`.
- La compra completa va en `@Transaction` (en `AftrDatabase.withTransaction` o `@Transaction` en un método del DAO). Dentro de ella: comprobar estado y evento, descontar stock del tramo, insertar N filas de `Entrada`, incrementar `Evento.entradasCompradas` y, si procede, sumar venta al RRPP.

### 2.3 Reglas de negocio (Kotlin puro, sin Android), en `domain/`

- `domain/ReglasCompra.kt`:
  - `const val MAX_ENTRADAS_POR_COMPRA = 10`
  - `fun validarCantidad(n: Int): ResultadoCantidad`: `n < 1` o `n > 10` es error.
  - `fun validarAsistente(...)`: nombre y apellidos no vacíos, email por Regex, documento DNI/NIE con letra de control.
- `domain/ResultadoCompra.kt` (sealed class): `Exito(entradas)`, `CantidadInvalida`, `SinStock(restantes)`, `TramoAgotado`, `DatosInvalidos(errores)`, `EventoInexistente`.
- `domain/ResultadoValidacion.kt` (sealed class): `Valida(entrada)`, `NoExiste`, `OtroEvento`, `YaUsada(fechaValidacion)`, `NoAutorizado`.
- El límite de 10 se aplica en tres sitios:
  - En la UI: el selector se limita a 1..10 (stepper con tope).
  - En el ViewModel: valida antes de llamar al repositorio.
  - En el repositorio, que es la defensa real. Un llamador que se salte la UI sigue fallando.

### 2.4 Contratos de repositorio (firmas que los agentes de UI pueden asumir)

```kotlin
// data/repository/CompraRepository.kt  (nuevo)
class CompraRepository(db: AftrDatabase) {
    suspend fun comprar(eventoId: Long, tramoId: Long, asistentes: List<DatosAsistente>, rrppId: Long? = null): ResultadoCompra
}
// data/repository/EntradaRepository.kt  (nuevo)
class EntradaRepository(entradaDao: EntradaDao, rrppDao: RrppDao) {
    fun misEntradas(): Flow<List<EntradaConEvento>>
    fun entradasDeEvento(eventoId: Long): Flow<List<Entrada>>
    suspend fun validar(codigo: String, eventoId: Long, rrppId: Long): ResultadoValidacion
}
// data/repository/TramoRepository.kt  (nuevo)
class TramoRepository(tramoDao: TramoDao) {
    fun deEvento(eventoId: Long): Flow<List<Tramo>>
    suspend fun crear(tramo: Tramo): Result<Long>      // valida precio >= 0, cantidad >= 1
    suspend fun eliminar(tramo: Tramo): Boolean        // false si ya tiene ventas
}
// data/storage/ImagenStorage.kt  (nuevo)
class ImagenStorage(context: Context) {
    suspend fun copiarCartel(uri: Uri): String         // devuelve la ruta absoluta en filesDir/carteles
    fun borrar(ruta: String)
}
```

`AftrApplication` expone `compraRepository`, `entradaRepository`, `tramoRepository` e `imagenStorage`, siguiendo el patrón `by lazy` actual.

### 2.5 QR

- Carga primaria:
  - URL: `https://api.qrserver.com/v1/create-qr-code/?size=300x300&margin=10&data=<UUID codificado>`.
  - Es la API de goqr.me (QR Server), gratuita y sin API key.
  - Se carga con Coil `AsyncImage`.
  - Solo se envía el UUID a un tercero. Nunca nombre, DNI ni email.
- Respaldo: si Coil falla (sin red, error HTTP), se genera el QR en local con ZXing core (`QRCodeWriter`, bitmap 300x300) en `data/qr/QrLocal.kt` y se muestra ese.
- Contenido del QR: **solo el UUID**. El escáner lo lee tal cual y llama a `validar`.
- Qué hay que verificar antes de fiarse de la API (lo hace el agente T5b al implementar, no lo he comprobado yo):
  - Límites de uso y formato de URL actuales en https://goqr.me/api/doc/create-qr-code/.
  - Que el servicio responde sobre HTTPS.

### 2.6 Dependencias nuevas (`gradle/libs.versions.toml` y `app/build.gradle.kts`)

Las versiones son **propuestas basadas en mi conocimiento y no las he verificado contra Maven**. T1 debe comprobar la última estable de cada una antes de fijarla. Si alguna no resuelve, bajar a la última que sí resuelva.

| Alias | Coordenada | Versión propuesta |
|---|---|---|
| coil-compose | `io.coil-kt.coil3:coil-compose` | 3.3.0 |
| coil-network-okhttp | `io.coil-kt.coil3:coil-network-okhttp` | 3.3.0 (misma `coil` ref; necesario para cargar URLs http en Coil 3) |
| camerax-core / camera2 / lifecycle / view | `androidx.camera:camera-*` | 1.5.1 (una sola ref `camerax`) |
| mlkit-barcode | `com.google.mlkit:barcode-scanning` | 17.3.0 (modelo empaquetado, funciona sin Play Services) |
| zxing-core | `com.google.zxing:core` | 3.5.3 |
| kotlinx-coroutines-test | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.10.2 (solo `testImplementation`) |
| androidx-room-testing, robolectric | opcionales | Solo si se quiere un test de integración del SQL atómico. Ver T3. |

No cambiar `agp`, `kotlin`, `ksp`, `room` ni `composeBom`.

### 2.7 Manifest

En `app/src/main/AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```
- `allowBackup`: ponerlo a `false`, o excluir `aftr.db` y `carteles/` en `res/xml/backup_rules.xml` y `res/xml/data_extraction_rules.xml`. Contienen datos personales.
- Los permisos en tiempo de ejecución se piden con `rememberLauncherForActivityResult(RequestPermission)`.
- Si el usuario deniega CAMERA, la pantalla del escáner muestra una explicación y un botón de ajustes.

### 2.8 Convenciones para evitar conflictos

- Cada agente solo toca los archivos de su lista (sección 4). Ningún otro.
- Strings: cada agente añade sus textos en **su propio archivo**, `app/src/main/res/values/strings_<feature>.xml` (por ejemplo `strings_cartel.xml`, `strings_compra.xml`, `strings_entradas.xml`, `strings_rrpp_panel.xml`, `strings_escaner.xml`, `strings_tramos.xml`). No editan `strings.xml`.
- Navegación: **solo T9** edita `AftrApp.kt`, `Pantalla.kt` y `AftrBottomBar.kt`. Los agentes de UI exponen composables con parámetros de callbacks (ver la sección 5) y T9 los cablea.
- Nombres en español y estilo del código existente (`XxxScreen` con estado + `XxxContent` sin estado, `XxxViewModel.factory(...)`).
- Los ViewModels reciben repositorios por factory y se obtienen de `(LocalContext.current.applicationContext as AftrApplication)`.

## 3. Fases, orden y paralelismo

```
Fase 1 (paralelo): T1 build/manifest/CartelImagen  ||  T2 capa de datos y dominio
Fase 2 (secuencial corto): T3 revisión de la capa de datos (database-optimizer) -> T3b tests unitarios (test-automator, puede solaparse con Fase 3)
Fase 3 (paralelo, archivos disjuntos): T4 cartel | T5a compra | T5b mis entradas+QR | T6 panel RRPP | T7 escáner | T8 tramos
Fase 4 (secuencial): T9 integración de navegación y compilación
Fase 5 (secuencial): T10 compilar y tests -> T11 seguridad (paralelo con T12 revisión de código) -> T13 correcciones (debugger) -> T14 verificación final
```

Dependencias:
- T1 y T2 no comparten archivos y no dependen entre sí. T2 no necesita las nuevas librerías. La excepción es `ImagenStorage`, que solo usa Android estándar.
- T3 necesita T2. T3b necesita T2 (usa los contratos y las reglas puras). T3b no depende de la UI.
- Fase 3 necesita T1 y T2 completos. T3 es recomendable pero no bloqueante (si T3 cambia firmas, avisará, y se reabre la tarea afectada).
- T5b necesita Coil y ZXing (T1). T7 necesita CameraX y ML Kit (T1).
- T9 necesita todos los de la Fase 3.
- T10 en adelante necesita T9.

## 4. Tareas, agentes, archivos y prompts

Contexto común que se antepone a todos los prompts (copiar tal cual):

> Proyecto Android en `C:\Users\izelc\AndroidStudioProjects\aftrEvents` (paquete `com.example.aftrevents`, Kotlin, Jetpack Compose, Room 2.8.5, Navigation, ViewModel; el código usa nombres en español). Lee primero `docs\PLAN_AGENTES.md` (secciones 1 y 2: es el contrato de diseño) y los archivos que vayas a tocar. Los archivos `data/local/Evento.kt`, `ui/navigation/AftrApp.kt` y `ui/navigation/Pantalla.kt` tienen cambios locales sin commitear del usuario: no los descartes ni hagas `git checkout`/`git stash`/`git reset`. Edita SOLO los archivos de tu lista. Tus textos van en tu propio `res/values/strings_<feature>.xml`. No ejecutes comandos que modifiquen git. Si necesitas algo fuera de tu lista, déjalo anotado al final de tu respuesta en vez de hacerlo.

### T1. Dependencias, manifest y componente de imagen

- Agente: **mobile-app-developer**
- Depende de: nada
- Archivos (propiedad exclusiva):
  - `gradle/libs.versions.toml`
  - `app/build.gradle.kts`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/res/xml/backup_rules.xml`
  - `app/src/main/res/xml/data_extraction_rules.xml`
  - `app/src/main/java/com/example/aftrevents/ui/components/CartelImagen.kt` (nuevo)
- Criterio de fin: `gradlew.bat assembleDebug` resuelve dependencias. (Aún puede fallar por el código de T2 si va en paralelo. En ese caso basta con que la sincronización de Gradle no dé errores de resolución.)
- Prompt:
  > [Contexto común]. Tarea T1. 1) En `gradle/libs.versions.toml` añade versiones y librerías para: Coil 3 (`coil-compose` y `coil-network-okhttp`), CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`), ML Kit `com.google.mlkit:barcode-scanning`, `com.google.zxing:core` y `kotlinx-coroutines-test` (solo test). Las versiones propuestas están en la sección 2.6 del plan, pero NO están verificadas: comprueba cuál es la última estable de cada una (por ejemplo consultando Maven Central o Google Maven) antes de fijarla, y si una no resuelve usa la anterior. No toques las versiones de agp, kotlin, ksp, room ni composeBom. 2) Añade las dependencias a `app/build.gradle.kts` (`implementation` y `testImplementation`). 3) En `AndroidManifest.xml` añade los permisos INTERNET y CAMERA y el `uses-feature` de cámara no requerida (sección 2.7), y pon `allowBackup="false"` (o excluye `aftr.db` y `carteles/` en los XML de backup). 4) Crea `ui/components/CartelImagen.kt`: un composable `CartelImagen(ruta: String, nombreEvento: String, modifier: Modifier)` que muestra con Coil `AsyncImage` el archivo en `ruta` (usar `File(ruta)`) con `ContentScale.Crop` y, si `ruta` está vacía o falla la carga, muestra el recuadro actual de las 4 primeras letras del nombre sobre `surfaceVariant`. 5) Ejecuta `gradlew.bat assembleDebug` y comunica el resultado, indicando si algún fallo viene de código ajeno a tus archivos.

### T2. Entidades, DAOs, base de datos, reglas de dominio y repositorios

- Agente: **kotlin-specialist**
- Depende de: nada
- Archivos (propiedad exclusiva):
  - `data/local/Tramo.kt`, `data/local/TramoDao.kt`, `data/local/Entrada.kt`, `data/local/EntradaDao.kt` (nuevos)
  - `data/local/AftrDatabase.kt`, `data/local/RrppDao.kt`, `data/local/EventoDao.kt`
  - `data/local/Evento.kt` (solo si es imprescindible. Respeta los cambios del usuario, lee `git diff` antes. Preferible no tocarlo.)
  - `domain/ReglasCompra.kt`, `domain/ResultadoCompra.kt`, `domain/ResultadoValidacion.kt` (nuevos, Kotlin puro sin imports de `android.*`)
  - `data/repository/CompraRepository.kt`, `EntradaRepository.kt`, `TramoRepository.kt` (nuevos)
  - `data/repository/EventoRepository.kt` (quitar `comprarEntrada`, actualizar `cargarEjemplosSiVacia` para crear tramos de ejemplo)
  - `data/repository/RrppRepository.kt`
  - `data/storage/ImagenStorage.kt` (nuevo)
  - `AftrApplication.kt`
- Criterio de fin: el módulo compila (`gradlew.bat compileDebugKotlin`) con los DAOs y entidades KSP generados. Las firmas coinciden con la sección 2.4.
- Prompt:
  > [Contexto común]. Tarea T2. Implementa la capa de datos y dominio según las secciones 2.1 a 2.4 del plan. Entidades `Tramo` y `Entrada` con las claves foráneas e índices descritos (`codigo` con índice único). Sube `AftrDatabase` a `version = 4` manteniendo `fallbackToDestructiveMigration(true)` (el proyecto ya lo usa) y registra `tramoDao()` y `entradaDao()`. Operaciones atómicas: descuento de stock con `UPDATE ... WHERE vendidas + :n <= cantidad` comprobando filas afectadas; validación con `UPDATE ... WHERE estado='VALIDA'` comprobando filas afectadas; suma de ventas del RRPP con `UPDATE` incremental. `CompraRepository.comprar` debe ejecutar todo dentro de una única transacción Room (`db.withTransaction { ... }`): comprobar cantidad (1..10, constante `MAX_ENTRADAS_POR_COMPRA` en `domain/ReglasCompra.kt`), que `asistentes.size == cantidad`, validar cada asistente con las reglas puras (nombre, apellidos, email por Regex, documento DNI/NIE con letra de control; NO uses `android.util.Patterns` porque no funciona en tests JVM), comprobar que el tramo pertenece al evento y está activo (menor `orden` con stock), descontar stock, generar un `UUID.randomUUID().toString()` por entrada e insertar, incrementar `Evento.entradasCompradas`, y sumar la venta al RRPP si `rrppId != null`. Devuelve `ResultadoCompra` (sealed). Una compra que supere el stock del tramo activo se rechaza entera (no se reparte entre tramos). `EntradaRepository.validar(codigo, eventoId, rrppId)` debe: comprobar que el RRPP existe, está activo y es del mismo evento (si no, `NoAutorizado`), hacer el UPDATE atómico, y si afecta 0 filas consultar el motivo (`NoExiste`, `OtroEvento`, `YaUsada(fecha)`). Hace `trim()` al código recibido. `ImagenStorage.copiarCartel(uri)` copia el contenido a `context.filesDir/carteles/<uuid>.jpg` en `Dispatchers.IO` con `contentResolver.openInputStream`, y devuelve la ruta absoluta. Añade a `AftrApplication` los `by lazy` de los nuevos repositorios e `imagenStorage`. Actualiza `cargarEjemplosSiVacia` para crear tramos de ejemplo (por ejemplo "Early bird", "General") por evento. Deja de usar `Evento.conEntradaComprada()` en el flujo de compra. Los contratos públicos deben ser exactamente los de la sección 2.4 (otros agentes los usan en paralelo). Compila con `gradlew.bat compileDebugKotlin` y arregla los errores de tus archivos.

### T3. Revisión de esquema, índices y concurrencia

- Agente: **database-optimizer**
- Depende de: T2
- Archivos: solo lectura. Reporta hallazgos y, si el arreglo es pequeño y está dentro de los archivos de T2, puede editar `data/local/*Dao.kt`, `Tramo.kt` y `Entrada.kt`, mientras T2 haya terminado.
- Prompt:
  > [Contexto común]. Tarea T3 (revisión). Revisa `data/local/Tramo.kt`, `Entrada.kt`, sus DAOs, `AftrDatabase.kt` y `data/repository/CompraRepository.kt` y `EntradaRepository.kt`. Comprueba: (a) índices en FKs y en `codigo` único, (b) que el descuento de stock y el cambio VALIDA a USADA son un único `UPDATE` condicional y que la compra va en una sola transacción, (c) que no queda ningún leer-modificar-escribir sobre `Evento.entradasCompradas` ni sobre `Tramo.vendidas` fuera de una transacción, (d) CASCADE al borrar evento y qué pasa con las entradas, (e) consultas de "mis entradas" con join a `Evento` sin N+1. Si encuentras algo, corrígelo si es pequeño o descríbelo con archivo y línea. Ejecuta `gradlew.bat compileDebugKotlin`.

### T3b. Tests unitarios de la lógica central

- Agente: **test-automator**
- Depende de: T2 (y T1 para `kotlinx-coroutines-test`)
- Archivos (propiedad exclusiva): `app/src/test/java/com/example/aftrevents/**` (nuevos: `domain/ReglasCompraTest.kt`, `data/CompraRepositoryTest.kt`, `data/ValidacionEntradaTest.kt`). Puede borrar `ExampleUnitTest.kt` si no aporta nada.
- Criterio de fin: `gradlew.bat testDebugUnitTest` pasa.
- Prompt:
  > [Contexto común]. Tarea T3b. Escribe tests unitarios JUnit4 en `app/src/test/...` que cubran la lógica central: (1) máximo 10: 0, 1, 10 válidos, 11 y negativos rechazados por `ReglasCompra.validarCantidad` y por `CompraRepository.comprar` (que debe devolver `CantidadInvalida` sin tocar el stock aunque la UI no lo impida); (2) stock: comprar hasta agotar, la compra siguiente da `SinStock`/`TramoAgotado`, nunca `vendidas > cantidad`, una compra mayor que el stock restante se rechaza entera; (3) un solo uso: la primera `validar` da `Valida`, la segunda `YaUsada`, un código desconocido `NoExiste`, un código de otro evento `OtroEvento`, un RRPP inactivo o de otro evento `NoAutorizado`; (4) validación de asistente (DNI/NIE con letra, email, vacíos). Los repositorios dependen de Room, así que usa fakes en memoria de los DAOs si las interfaces lo permiten, o extrae la lógica de decisión a funciones puras que puedas probar sin Android. Si no hay forma de probar la atomicidad real del SQL en JVM, dilo explícitamente en tu informe: es una limitación conocida, y se puede cubrir con un test instrumentado o con Robolectric (solo añádelo si el usuario lo aprueba, porque cambia dependencias). No uses `android.*` en estos tests. Ejecuta `gradlew.bat testDebugUnitTest` y reporta el resultado real. No modifiques código de producción: si encuentras un bug, descríbelo.

### T4. Cartel del evento (galería, copia y visualización)

- Agente: **mobile-app-developer**
- Depende de: T1, T2
- Archivos (propiedad exclusiva):
  - `ui/formulario/FormularioScreen.kt`, `FormularioUiState.kt`, `FormularioViewModel.kt`
  - `ui/components/EventoCard.kt`
  - `ui/cartelera/CarteleraScreen.kt` y `CarteleraViewModel.kt` solo si hace falta
  - `res/values/strings_cartel.xml` (nuevo)
- **No** toca `DetalleScreen.kt` (es de T5a). T5a usa `CartelImagen` allí.
- Prompt:
  > [Contexto común]. Tarea T4. Añade la foto del cartel al formulario de eventos. Usa el selector de fotos moderno: `rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia())` con `PickVisualMediaRequest(ImageOnly)`, que no requiere permisos de almacenamiento. En `FormularioUiState` añade `imagen: String` (ruta actual) y `imagenNueva: Uri?` (selección pendiente). En `FormularioViewModel`: al editar carga `e.imagen`; al guardar, si hay `imagenNueva`, llama a `imagenStorage.copiarCartel(uri)` (en `viewModelScope`), guarda la ruta resultante en `Evento.imagen` y borra el archivo anterior con `imagenStorage.borrar`; si falla la copia, muestra un error y no guardes. El `factory` debe recibir también `ImagenStorage` (de `AftrApplication.imagenStorage`). Hoy el `guardar` pone `imagen = ""`, hay que sustituirlo. En el formulario muestra una vista previa con `CartelImagen` (de `ui/components/CartelImagen.kt`, ya creado por T1) y botones "Elegir cartel" y "Quitar cartel". En `EventoCard` sustituye la miniatura de 4 letras por `CartelImagen(evento.imagen, evento.nombre, ...)` manteniendo el tamaño de 60dp. Al guardar el evento nuevo por primera vez, crea también un tramo por defecto con `precioDesde` y `aforo` usando `TramoRepository` si el evento no tiene tramos (coordínate leyendo el contrato de la sección 2.4: `TramoRepository.crear`). Conserva `entradasCompradas` al editar (ya lo hace el código). Compila con `gradlew.bat compileDebugKotlin`.

### T5a. Flujo de compra con límite de 10 y formulario de asistentes

- Agente: **mobile-app-developer** (alternativa: kotlin-specialist)
- Depende de: T1, T2
- Archivos (propiedad exclusiva):
  - `ui/detalle/DetalleScreen.kt`, `ui/detalle/DetalleViewModel.kt`
  - `ui/compra/CompraScreen.kt`, `CompraViewModel.kt`, `CompraUiState.kt` (nuevos)
  - `res/values/strings_compra.xml` (nuevo)
- Contrato de salida hacia T9:
  ```kotlin
  @Composable fun CompraScreen(eventoId: Long, onVolver: () -> Unit, onCompraHecha: () -> Unit)
  ```
  `DetalleScreen` gana el parámetro `onComprar: () -> Unit` (navega a Compra) y `onGestionarRrpp: () -> Unit` (navega a la gestión de RRPP del evento).
- Prompt:
  > [Contexto común]. Tarea T5a. Reemplaza la compra simulada. 1) En `DetalleScreen`: cambia el botón "Comprar" para que llame a un callback `onComprar` (nuevo parámetro) en vez de `vm::comprar`; añade un icono/botón `onGestionarRrpp` (hay un string `cd_gestionar_rrpp` ya definido en `strings.xml`); sustituye el recuadro del cartel por `CartelImagen(e.imagen, e.nombre, ...)`; muestra los tramos del evento y el estado "AGOTADO" cuando el evento no tiene tramo activo (deshabilita el botón); muestra el precio del tramo activo. Quita `comprar()` de `DetalleViewModel` y haz que observe tramos con `TramoRepository.deEvento`. 2) Nuevo paquete `ui/compra`: pantalla de compra con un selector de cantidad (stepper) limitado a 1..`MAX_ENTRADAS_POR_COMPRA` (10) que desactiva el "+" al llegar a 10 y al llegar al stock restante del tramo activo; una sección de datos por cada entrada (nombre, apellidos, DNI/NIE, email) con errores por campo y teclado adecuado; botón "Confirmar compra" deshabilitado mientras haya errores o se esté procesando (evita doble envío). `CompraViewModel` debe volver a validar la cantidad y los datos con `ReglasCompra` ANTES de llamar a `CompraRepository.comprar(...)` (la UI no es la defensa), y traducir cada `ResultadoCompra` a un mensaje claro (cantidad inválida, sin stock con N restantes, tramo agotado, datos inválidos). En `Exito` llama a `onCompraHecha`. Opción: campo opcional de código RRPP (`Rrpp.codigo()`) que se resuelve a `rrppId`: no lo implementes si complica la tarea y dilo en el informe. 3) No toques la navegación: T9 la cablea. Compila con `gradlew.bat compileDebugKotlin`.

### T5b. "Mis entradas" con QR

- Agente: **kotlin-specialist**
- Depende de: T1, T2
- Archivos (propiedad exclusiva):
  - `ui/entradas/EntradasScreen.kt`, `EntradasViewModel.kt`
  - `ui/components/QrImage.kt` (nuevo)
  - `data/qr/QrLocal.kt` (nuevo)
  - `res/values/strings_entradas.xml` (nuevo)
  - `EventoDao.obtenerConEntradas` queda sin uso: no lo borres (es de T2).
- Contrato: `EntradasScreen(onEventoClick: (Long) -> Unit)` se mantiene igual.
- Prompt:
  > [Contexto común]. Tarea T5b. Rehaz "Mis entradas" para listar entradas individuales (`EntradaRepository.misEntradas()`, que devuelve `EntradaConEvento`: entrada + datos del evento) en vez de eventos. Cada tarjeta muestra el evento, fecha y lugar, nombre del asistente, tramo, estado (VALIDA o USADA, con la hora de validación si está usada) y el QR. Crea `QrImage(codigo: String, modifier: Modifier)`: carga con Coil `AsyncImage` la URL `https://api.qrserver.com/v1/create-qr-code/?size=300x300&margin=10&data=` + `Uri.encode(codigo)`; con `onError` cae al QR local generado con ZXing en `data/qr/QrLocal.kt` (`QRCodeWriter().encode(...)` a `Bitmap`, generado en `Dispatchers.Default`, cacheado con `remember(codigo)`). Antes de implementar, comprueba en la documentación oficial de QR Server (https://goqr.me/api/doc/create-qr-code/) que el formato de URL y los parámetros son los actuales y anota cualquier límite de uso. En el QR va SOLO el UUID, nunca datos personales (se envía a un tercero). Muestra también el UUID abreviado en texto. Si el estado es USADA, atenúa el QR e indica "Entrada usada". Mantén el estado vacío existente. Compila con `gradlew.bat compileDebugKotlin`.

### T6. Panel RRPP completo

- Agente: **mobile-app-developer**
- Depende de: T1, T2
- Archivos (propiedad exclusiva):
  - `ui/rrpp/RrppScreen.kt` (reemplazar el placeholder)
  - `ui/rrpp/RrppEventoScreen.kt` (nuevo)
  - `ui/rrpp/PanelRrppScreen.kt`, `PanelRrppViewModel.kt` (nuevos)
  - `ui/rrpp/AccesoRrppScreen.kt`, `AccesoRrppViewModel.kt`, `RrppEventoViewModel.kt` (ajustes)
  - `res/values/strings_rrpp_panel.xml` (nuevo)
  - `RrppScreen` es la pestaña RRPP de la barra inferior.
- Contratos de salida hacia T9:
  ```kotlin
  @Composable fun RrppScreen(onAcceso: () -> Unit, onGestionarEvento: (Long) -> Unit)   // pestaña
  @Composable fun RrppEventoScreen(eventoId: Long, onVolver: () -> Unit)                  // organizador
  @Composable fun PanelRrppScreen(rrppId: Long, onEscanear: (rrppId: Long, eventoId: Long) -> Unit, onVolver: () -> Unit)
  ```
  `AccesoRrppScreen(alEntrar: (Long) -> Unit)` ya existe y se mantiene.
- Prompt:
  > [Contexto común]. Tarea T6. Termina el panel RRPP, que hoy está a medias. Estado actual: `RrppScreen` es solo un placeholder ("próximamente"); `AccesoRrppScreen`/`AccesoRrppViewModel` y `RrppEventoViewModel` (alta, activar, sumarVenta) existen pero no tienen pantalla ni ruta (`RrppEventoScreen` y `PanelRrppScreen` no existen); `Pantalla.kt` ya declara las rutas. Haz: (1) `RrppScreen` como pantalla de entrada de la pestaña: botón "Acceso RRPP" (`onAcceso`) y lista de eventos (desde `EventoRepository.eventos`) con acción "Gestionar RRPP" (`onGestionarEvento(id)`). (2) `RrppEventoScreen`: formulario de alta (usa los campos y errores de `AltaRrppUiState` que ya existen), lista de los RRPP del evento con iniciales, código, enlace, ventas y comisión generada (strings ya existentes `rrpp_ventas`, `rrpp_vacio`, etc. en `strings.xml`), interruptor activo/inactivo y eliminar con confirmación. Quita el botón de `sumarVenta` manual si existe: las ventas ahora las suma la compra. Sustituye `android.util.Patterns` por una validación Regex pura de email. (3) `PanelRrppScreen` + `PanelRrppViewModel(rrppRepo, eventoRepo, entradaRepo, rrppId)`: saludo con el nombre (`panel_rrpp_titulo`), nombre del evento, código y enlace, entradas vendidas, comisión generada, estado activo, y un botón "Escanear entradas" (`onEscanear(rrppId, eventoId)`) habilitado solo si el RRPP está activo. Si el RRPP no existe o está inactivo, muestra un mensaje. NO implementes el escáner (es T7) ni los tramos (T8). Solo los archivos de tu lista. Compila con `gradlew.bat compileDebugKotlin`.

### T7. Escáner de QR y validación de entradas

- Agente: **kotlin-specialist** (apoyo: mobile-app-developer si hay problemas de CameraX)
- Depende de: T1, T2
- Archivos (propiedad exclusiva):
  - `ui/rrpp/escaner/EscanerScreen.kt`, `EscanerViewModel.kt`, `QrAnalyzer.kt` (nuevos)
  - `res/values/strings_escaner.xml` (nuevo)
- Contrato: `@Composable fun EscanerScreen(rrppId: Long, eventoId: Long, onVolver: () -> Unit)`.
- Prompt:
  > [Contexto común]. Tarea T7. Crea el escáner para el RRPP. Usa CameraX (`PreviewView` dentro de `AndroidView`, `ProcessCameraProvider`, `ImageAnalysis` con `STRATEGY_KEEP_ONLY_LATEST`) y ML Kit `BarcodeScanning` (solo `FORMAT_QR_CODE`) en `QrAnalyzer`. Pide el permiso CAMERA con `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`: si está denegado muestra una explicación y un botón para abrir los ajustes de la app; sin permiso no se enciende la cámara. Libera la cámara al salir (`DisposableEffect`/lifecycle). `EscanerViewModel` llama a `EntradaRepository.validar(codigo, eventoId, rrppId)` y expone el `ResultadoValidacion` como estado. Evita lecturas repetidas: ignora el mismo código durante unos segundos o hasta que el usuario cierre el resultado, y marca un flag `procesando` para que un único escaneo dispare una sola validación. Muestra un resultado claro y de color distinto para cada caso: Válida (nombre del asistente, tramo), Ya usada (con la hora de la primera validación), No existe, De otro evento, No autorizado (RRPP inactivo). Añade un botón "Siguiente" que reanuda el escaneo. Opcional si sobra tiempo: introducción manual del código como alternativa si la cámara falla. Nunca hagas la comprobación de estado con un SELECT seguido de UPDATE: usa solo `EntradaRepository.validar`, que ya es atómico. Compila con `gradlew.bat compileDebugKotlin`.

### T8. Gestión de tramos (organizador/RRPP)

- Agente: **mobile-app-developer**
- Depende de: T1, T2
- Archivos (propiedad exclusiva):
  - `ui/tramos/TramosScreen.kt`, `TramosViewModel.kt` (nuevos)
  - `res/values/strings_tramos.xml` (nuevo)
- Contrato: `@Composable fun TramosScreen(eventoId: Long, onVolver: () -> Unit)`.
- Prompt:
  > [Contexto común]. Tarea T8. Crea la pantalla para gestionar los tramos de un evento, en `ui/tramos`. Lista los tramos con nombre, precio, vendidas/cantidad y una etiqueta "AGOTADO" cuando `vendidas >= cantidad`, e indica cuál es el tramo activo. Formulario para crear un tramo (nombre, precio, cantidad) con validación (nombre no vacío, precio >= 0 con coma o punto decimal, cantidad entera >= 1) y borrado de tramos sin ventas (confirmación; si tiene ventas, mensaje de que no se puede borrar). Todo mediante `TramoRepository` (contrato en la sección 2.4); el ViewModel no escribe en DAOs directamente. Al crear o borrar tramos el repositorio mantiene `Evento.aforo` y `precioDesde` coherentes (si T2 no lo hace, repórtalo en tu informe en vez de tocar `data/`). Compila con `gradlew.bat compileDebugKotlin`.

### T9. Integración de navegación

- Agente: **kotlin-specialist**
- Depende de: T4, T5a, T5b, T6, T7, T8 (todos terminados)
- Archivos (propiedad exclusiva): `ui/navigation/AftrApp.kt`, `ui/navigation/Pantalla.kt`, `ui/navigation/AftrBottomBar.kt`
- Prompt:
  > [Contexto común]. Tarea T9. Lee primero el `git diff` de `AftrApp.kt` y `Pantalla.kt` (tienen cambios locales del usuario que debes conservar). Añade rutas en `Pantalla.kt`: `Compra/{eventoId}`, `Tramos/{eventoId}` y `Escaner/{rrppId}/{eventoId}` (con `crearRuta`). `AccesoRrpp`, `PanelRrpp` y `RrppEvento` ya existen. En `AftrApp.kt` cablea todas las pantallas con los contratos de la sección 4: `Detalle` -> `onComprar` navega a `Compra`, `onGestionarRrpp` a `RrppEvento`, y añade acceso a `Tramos` desde donde proceda (por ejemplo desde `RrppEventoScreen` o `DetalleScreen`; si no existe el callback, repórtalo en lugar de editar archivos ajenos); `Compra` -> al terminar, `navigate(Entradas)` con `popUpTo` hasta Cartelera; pestaña `Rrpp` -> `RrppScreen(onAcceso, onGestionarEvento)`; `AccesoRrpp` -> `PanelRrpp/{id}`; `PanelRrpp` -> `Escaner`. La barra inferior solo se muestra en las rutas de `itemsBarra`. Mantén la función `volver()` existente. Compila con `gradlew.bat assembleDebug` y corrige solo los errores de integración. Los errores dentro de archivos de otros agentes, repórtalos con archivo y línea.

### T10. Compilación y tests (verificación mecánica)

- Agente: **debugger**
- Depende de: T9, T3b
- Archivos: puede corregir errores de compilación en cualquier archivo, pero con cambios mínimos y anotados.
- Prompt:
  > [Contexto común]. Tarea T10. Ejecuta en Windows `gradlew.bat assembleDebug` y después `gradlew.bat testDebugUnitTest` desde la raíz del proyecto. Para cada fallo, identifica la causa raíz (no silencies errores con `!!`, `@Suppress` o borrando tests), aplica la corrección mínima y repite hasta que ambos comandos terminen en BUILD SUCCESSFUL. Si un test falla porque revela un bug real en producción (por ejemplo permitir 11 entradas, sobreventa o doble validación), corrige el código de producción, no el test. Informa de los comandos ejecutados, el resultado real, los archivos cambiados y los warnings relevantes. Si algo no se puede arreglar (por ejemplo una versión de librería que no resuelve), dilo claramente.

### T11. Revisión de seguridad

- Agente: **security-engineer**
- Depende de: T10
- Archivos: solo lectura. Lista hallazgos priorizados con archivo y línea.
- Prompt:
  > [Contexto común]. Tarea T11 (solo revisión). Revisa: (a) el límite de 10 por compra aplicado en UI, ViewModel y repositorio y que no hay otro camino que inserte entradas sin pasar por `CompraRepository`; (b) unicidad e imprevisibilidad del código (UUID v4 de `SecureRandom`, no derivado de ids ni de datos del asistente); (c) qué se envía a `api.qrserver.com` (solo el UUID, nunca PII) y que la URL va por HTTPS sin permitir cleartext; (d) datos personales (nombre, DNI, email) en Room: `allowBackup`, reglas de backup y de extracción, y logs; (e) el escáner: el estado VALIDA a USADA es atómico, el RRPP debe estar activo y pertenecer al evento, y no hay forma de que la UI marque una entrada como usada sin pasar por `validar`; (f) el acceso RRPP por email + teléfono no es autenticación fuerte: documéntalo como riesgo conocido y propón mejoras proporcionadas, sin implementarlas; (g) la ruta de copia del cartel (`ImagenStorage`) no permite escribir fuera de `filesDir/carteles` y no confía en nombres de archivo del `Uri`; (h) permiso CAMERA bien gestionado. Reporta severidad, evidencia y arreglo propuesto.

### T12. Revisión de código

- Agente: **code-reviewer** (en paralelo con T11, ambos de solo lectura)
- Depende de: T10
- Prompt:
  > [Contexto común]. Tarea T12 (solo revisión). Revisa todo el diff (`git diff` y archivos nuevos) frente a los requisitos 1 a 8 de `docs\PLAN_AGENTES.md`. Comprueba: cumple cada requisito; consistencia con el estilo del código existente (nombres en español, Screen/Content, `factory`); no hay lógica de negocio en composables; no se han perdido los cambios locales del usuario en `Evento.kt`, `AftrApp.kt` y `Pantalla.kt`; estados de carga, error y vacío; recomposiciones o fugas (cámara no liberada, `collectAsStateWithLifecycle`); strings hardcodeados; tests que de verdad prueban lo que dicen. Entrega una lista con severidad (bloqueante, importante, menor), archivo y línea.

### T13. Correcciones

- Agente: **debugger** (o **kotlin-specialist** si son cambios de diseño)
- Depende de: T11 y T12
- Prompt: "[Contexto común]. Tarea T13. Aplica las correcciones bloqueantes e importantes de los informes de seguridad y de revisión (se los pasa el orquestador pegados en este prompt). Después repite `gradlew.bat assembleDebug` y `gradlew.bat testDebugUnitTest`."

### T14. Verificación final

- Agente: **general-purpose** (o el orquestador)
- Depende de: T13
- Prompt:
  > [Contexto común]. Tarea T14. Ejecuta `gradlew.bat assembleDebug` y `gradlew.bat testDebugUnitTest` y pega el resultado final real (BUILD SUCCESSFUL y número de tests que pasaron, tomados de la salida, sin inventar). Comprueba con grep que: existe `MAX_ENTRADAS_POR_COMPRA = 10` y se usa en UI, ViewModel y repositorio; `AftrDatabase` tiene `version = 4`; el manifest tiene INTERNET y CAMERA; `git status` muestra los archivos esperados y `Evento.kt`, `AftrApp.kt` y `Pantalla.kt` conservan los cambios previos del usuario (más los nuevos). Lista qué NO se pudo verificar sin dispositivo (cámara real, carga del QR por red, selector de galería) para prueba manual.

## 5. Matriz de propiedad de archivos

| Archivo o carpeta | Propietario |
|---|---|
| `gradle/libs.versions.toml`, `app/build.gradle.kts`, `AndroidManifest.xml`, `res/xml/*backup*`, `*data_extraction*`, `ui/components/CartelImagen.kt` | T1 |
| `data/local/*` (nuevos y `AftrDatabase`, DAOs), `domain/*`, `data/repository/*`, `data/storage/*`, `AftrApplication.kt` | T2 (T3 puede corregir DAOs pequeños tras T2) |
| `app/src/test/**` | T3b |
| `ui/formulario/*`, `ui/components/EventoCard.kt`, `ui/cartelera/*`, `strings_cartel.xml` | T4 |
| `ui/detalle/*`, `ui/compra/*`, `strings_compra.xml` | T5a |
| `ui/entradas/*`, `ui/components/QrImage.kt`, `data/qr/*`, `strings_entradas.xml` | T5b |
| `ui/rrpp/*.kt` (no `escaner/`), `strings_rrpp_panel.xml` | T6 |
| `ui/rrpp/escaner/*`, `strings_escaner.xml` | T7 |
| `ui/tramos/*`, `strings_tramos.xml` | T8 |
| `ui/navigation/*` | T9 |
| `res/values/strings.xml`, `ui/theme/*`, `MainActivity.kt` | Nadie (solo lectura) |

Paralelismo seguro: las tareas T4, T5a, T5b, T6, T7 y T8 no comparten ningún archivo. T1 y T2 tampoco. T11 y T12 son de solo lectura.

Un riesgo de paralelismo: todas compilan contra el mismo módulo. Un error de compilación en el archivo de un agente rompe `compileDebugKotlin` para los demás. Cada agente debe distinguir errores propios de ajenos y reportar los ajenos sin tocarlos. Si el orquestador prefiere evitarlo, puede ejecutar la Fase 3 en secuencia sin cambiar nada más del plan.

## 6. Preguntas abiertas y riesgos

1. **Versiones de librerías**: las de la sección 2.6 no están verificadas. T1 debe comprobarlas. AGP 9.4.1 y Kotlin 2.2.10 con KSP 2.3.4 son combinaciones que ya compilan hoy en el proyecto, así que no se tocan.
2. **Compra que cruza tramos**: el plan rechaza una compra mayor que el stock restante del tramo activo. Alternativa: repartir entre tramos con precios distintos. Es una decisión de producto.
3. **Atribución de venta al RRPP**: hay un campo opcional `rrppId` en la entrada y un código RRPP opcional en la compra. No lo pidió el usuario explícitamente. T5a puede omitirlo.
4. **Autenticación RRPP**: email más teléfono no es autenticación fuerte. Cualquiera que conozca ambos datos puede validar entradas. Se documenta como riesgo (T11) y no se cambia sin decisión del usuario.
5. **Atomicidad probada en JVM**: los tests unitarios con fakes prueban las reglas, pero no el SQL real. Para probar el `UPDATE` condicional hace falta un test instrumentado o Robolectric. Pendiente de aprobación del usuario.
6. **Cobertura de Mis entradas**: tras pasar a `Entrada`, las compras antiguas (v3) desaparecen por la migración destructiva. Es aceptable porque el proyecto ya usa `fallbackToDestructiveMigration`.
7. **API de QR de terceros**: dependencia externa sin SLA. El respaldo local con ZXing cubre la falta de red, no una respuesta con QR incorrecto. Verificar condiciones de uso actuales.
8. **Sin dispositivo**: la cámara, el selector de galería y la carga de red por Coil solo se prueban manualmente.
9. **Agentes**: no he verificado qué definiciones de subagente están disponibles. Si falta alguno, usar `general-purpose` con el mismo prompt.
