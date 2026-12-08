# AFTR · App de eventos y venta de entradas (Android)

AFTR es una app Android para publicar eventos de ocio nocturno, vender entradas con QR y validarlas en la puerta. Está hecha con **Kotlin + Jetpack Compose**, arquitectura **MVVM** y base de datos local **Room**. No tiene servidor: todos los datos se guardan en el propio dispositivo.

---

## 1. Qué hace la app

| Área | Funcionalidad |
|---|---|
| **Cartelera** | Lista de eventos con cartel, fecha, lugar y precio "desde". |
| **Eventos** | Crear, editar y borrar eventos, con **foto del cartel** elegida de la galería (Photo Picker). La imagen se copia al almacenamiento interno de la app. No se puede borrar un evento que ya tenga entradas vendidas. |
| **Tramos de entradas** | Cada evento tiene tramos (Early bird, General, VIP…) con **precio y cantidad propios**. Se vende primero el tramo de menor orden que tenga stock. Un tramo agotado se marca como "Agotado". Un tramo con ventas no se puede borrar. |
| **Compra** | De **1 a 10 entradas por compra**, para limitar abusos como intentos de saturar la venta. El límite se aplica en la interfaz, en el ViewModel y en el repositorio. Hay un **formulario por asistente** (nombre, apellidos, DNI/NIE con letra de control y email), no se puede repetir un documento dentro de la misma compra y el stock se descuenta de forma atómica, así que nunca se vende más de lo disponible. |
| **QR y "Mis entradas"** | Cada entrada recibe un código **UUID v4** aleatorio. El QR se genera con la API pública **[QR Server (goqr.me)](https://goqr.me/api/)**: `https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=<código>`. Si no hay red, se genera en el propio móvil con **ZXing**. Las entradas se ven en "Mis entradas"; las usadas aparecen en rojo con la fecha de validación. |
| **Panel RRPP** | El organizador da de alta RRPP por evento, con comisión, y puede activarlos o desactivarlos. Cada RRPP entra con su email y teléfono a un panel con sus ventas, su comisión y el número de entradas validadas sobre el total. |
| **Escáner** | El RRPP escanea el QR con la cámara (**CameraX + ML Kit**) o escribe el código a mano. Validar una entrada es **una sola operación atómica** en la base de datos (`UPDATE … WHERE estado='VALIDA'`): una entrada validada **no se puede volver a usar**. Si se intenta, se muestra "YA USADA" con la fecha de la primera validación. |
| **PIN de organizador** | Crear, editar o borrar eventos y gestionar RRPP y tramos exige un PIN de 4 a 8 dígitos. Se guarda solo el hash PBKDF2 con sal, nunca el PIN. Tras 5 fallos seguidos hay que esperar, y la espera crece con cada fallo nuevo. La sesión dura 15 minutos y se puede bloquear a mano. |

---

## 2. Arquitectura y estructura

```
app/src/main/java/com/example/aftrevents/
├── AftrApplication.kt          Crea la base de datos, los repositorios y los servicios (contenedor manual de dependencias)
├── domain/                     Reglas de negocio en Kotlin puro, testeables en la JVM
│   ├── ReglasCompra.kt           MAX_ENTRADAS_POR_COMPRA = 10, validación de asistentes, DNI/NIE y email
│   ├── ResultadoCompra.kt        Exito | CantidadInvalida | SinStock | TramoAgotado | DatosInvalidos | EventoInexistente
│   ├── ResultadoValidacion.kt    Valida | NoExiste | OtroEvento | YaUsada | NoAutorizado
│   └── PinOrganizador.kt         Formato del PIN, PBKDF2 y tiempos de bloqueo
├── data/
│   ├── local/                  Room: Evento, Tramo, Entrada, Rrpp, sus DAO y AftrDatabase (versión 4)
│   ├── repository/             CompraRepository (compra en una transacción), EntradaRepository (validación atómica), TramoRepository, EventoRepository, RrppRepository
│   ├── qr/QrLocal.kt           Generación local del QR con ZXing (respaldo sin red)
│   ├── storage/ImagenStorage.kt Copia de carteles: solo imágenes, máximo 10 MB, sin recorridos de ruta
│   └── seguridad/              OrganizadorAuth (PIN, sesión y bloqueo) y AlmacenPin (SharedPreferences)
└── ui/
    ├── navigation/             AftrApp (NavHost), Pantalla (rutas) y AftrBottomBar
    ├── cartelera/  detalle/  formulario/  compra/  entradas/  tramos/
    ├── rrpp/                   Pestaña RRPP, acceso, panel y gestión por evento
    │   └── escaner/            EscanerScreen, EscanerViewModel y QrAnalyzer (CameraX + ML Kit)
    ├── organizador/            Pantalla y diálogo de PIN (ZonaOrganizador, PuertaOrganizador)
    └── components/             EventoCard, CartelImagen (Coil) y QrImage (API + respaldo ZXing)
```

**Decisiones técnicas importantes**

- **Atomicidad del stock:** `UPDATE tramos SET vendidas = vendidas + :n WHERE id = :id AND vendidas + :n <= cantidad`. La compra completa (stock, entradas, contadores y RRPP) va en una sola `withTransaction`.
- **Uso único de cada entrada:** el `UPDATE` de validación solo afecta a entradas en estado `VALIDA` del mismo evento y con un RRPP activo de ese evento. El número de filas afectadas decide el resultado, así que no hay carrera entre comprobar y marcar.
- **Privacidad:**
  - A la API del QR solo se envía el UUID, nunca datos personales, y la imagen del QR no se guarda en la caché de disco.
  - `allowBackup="false"`, y las reglas de copia de seguridad excluyen la base de datos, los carteles y el PIN.
- **Esquema de la base de datos:** la versión 4 usa migración destructiva, que es lo que ya hacía el proyecto. Antes de publicar habría que escribir migraciones reales.

**Librerías principales:** AGP 9.4.1, Kotlin 2.2.10, Compose BOM 2026.02.01, Room 2.8.5, Navigation 2.10.2, Coil 3.3.0, CameraX 1.7.0, ML Kit barcode-scanning 17.3.0 y ZXing core 3.5.3.

---

## 3. Cómo ejecutarlo

```bash
./gradlew assembleDebug          # compilar
./gradlew testDebugUnitTest      # tests unitarios (46)
./gradlew installDebug           # instalar en el emulador o dispositivo conectado
```

**Tests unitarios (46, todos pasan):**

| Clase | Tests | Qué comprueba |
|---|---|---|
| `ReglasCompraTest` | 22 | Límite de 1 a 10, DNI/NIE, email, documentos repetidos y longitudes máximas |
| `StockTramoTest` | 7 | Que no haya sobreventa, también con 60 hilos a la vez, y el avance del tramo activo |
| `ValidacionEntradaTest` | 7 | Uso único (50 validaciones simultáneas dan 1 válida y 49 "ya usada"), otro evento y RRPP no autorizado |
| `OrganizadorAuthTest` | 10 | Creación y verificación del PIN, sesión, bloqueo persistente y cambio de PIN |

Los tests usan DAO falsos que reproducen el SQL. La atomicidad del SQL real de Room quedaría cubierta con tests instrumentados o con Robolectric, que no se han añadido.

---

## 4. Prueba completa en el emulador

Se probó la app de principio a fin en el emulador (`Medium_Phone_API_37.0`), manejándola con `adb` y leyendo la interfaz con `uiautomator`:

1. **Crear el PIN.** Se rechaza si la repetición no coincide y se crea bien cuando coincide.
2. **Crear un evento con cartel.** El precio negativo se rechaza. El cartel se elige con el Photo Picker y se ve en la cartelera y en el detalle. Se crea solo el tramo "General".
3. **Comprar.** Al pulsar "+" doce veces, la cantidad se queda en 10 y el botón se desactiva. Un DNI repetido en la misma compra se rechaza. La compra de 2 entradas lleva a "Mis entradas".
4. **QR.** Se genera desde la API (comprobado que el emulador llega a `api.qrserver.com`, que responde `200 image/png`) y se ve el código completo.
5. **PIN incorrecto.** Muestra cuántos intentos quedan. Bloquear la gestión vuelve a pedir el PIN.
6. **RRPP.** Un teléfono no válido se rechaza al dar de alta. El acceso con un teléfono incorrecto falla, y con el correcto (aunque tenga espacios) entra al panel.
7. **Tramos.** Crear un tramo con precio decimal "35,5" da 35,50 €. Un tramo sin ventas se borra; uno con ventas no ("No se puede borrar… ya tiene entradas vendidas").
8. **Escáner.**
   - Pide el permiso de cámara y, al concederlo, la vista previa funciona.
   - Un código inexistente da "NO EXISTE".
   - Un código válido da "ENTRADA VÁLIDA" con nombre y tramo. El mismo código otra vez da "YA USADA" con la fecha.
   - El panel pasa a mostrar "1 de 1" validadas y "Mis entradas" muestra la entrada como usada.
9. **Borrar un evento con ventas.** Pide el PIN y después muestra el diálogo "No se puede borrar".
10. **Cierres.** No hubo ningún cierre de la app en todo el recorrido (`logcat -b crash` sin entradas de `com.example.aftrevents`).

**Fallo encontrado durante la prueba, ya corregido:**
- **Qué pasaba:** después de una compra, la pestaña "Explorar" volvía a abrir "Mis entradas".
- **Causa:** la barra inferior usaba `restoreState` también en la pestaña inicial. Cuando la barra aún no se había usado, restauraba la pila guardada de otra pestaña.
- **Corrección:** la pestaña inicial ahora vuelve a la raíz con `popBackStack` (`AftrBottomBar.kt`). Se repitió la prueba en el emulador y todas las pestañas funcionan.

**Pendiente de probar a mano:**
- **Escaneo con la cámara real:** la cámara virtual del emulador no se puede orientar desde la línea de comandos hacia un QR. La lectura con cámara solo se probó hasta la vista previa, y la validación se probó con el código escrito a mano, que usa la misma operación atómica.
- **Teléfono físico:** conviene repetir el escaneo en un móvil real.

---

## 5. Cómo se organizó el trabajo

### 5.1 Reparto de papeles

**Desarrollador del proyecto (usuario):**
- Creó el proyecto base: Compose, Room, Navigation, ViewModel, cartelera, detalle y formulario de eventos, primeras entidades `Evento` y `Rrpp`, y los commits iniciales. Tenía cambios propios sin commit en `Evento.kt`, `AftrApp.kt` y `Pantalla.kt`, que se respetaron durante todo el trabajo.
- Definió los requisitos funcionales: terminar el panel RRPP, la foto del cartel, el máximo de 10 entradas por compra como medida contra abusos, el formulario de asistentes, el QR mediante una API externa guardado en "Mis entradas", el escaneo y la validación de un solo uso, y los tramos con precio y cantidad.
- Decidió la forma de trabajar: usar el agente **agent-organizer** para planificar y lanzar varios agentes en paralelo.
- Tomó las decisiones de producto que surgieron, como añadir un **PIN de organizador** para proteger la gestión.
- Pidió la prueba completa en el emulador, este README y el commit.

**Claude Code (asistente de IA, modelo Claude Opus 5.5):**
- **Coordinación:** lanzó el agent-organizer, leyó su plan y lanzó los agentes por fases. Redactó y adaptó el prompt de cada agente a las firmas reales del código.
- **Conflictos entre agentes:** hizo de intermediario entre ellos, por ejemplo avisando al de dependencias de un choque de versiones de Kotlin y al del cartel de que al editar se perdía la imagen.
- **Verificación:** comprobó por su cuenta cada compilación y cada ejecución de tests, en lugar de fiarse solo de los informes de los agentes.
- **Revisiones:** resumió las revisiones de seguridad y de código y decidió qué corregir. Por ejemplo, mantuvo la API del QR porque era un requisito explícito, pero desactivó su caché en disco.
- **PIN de organizador:** lo implementó directamente, sin agentes: dominio, almacenamiento, interfaz, rutas protegidas y 10 tests.
- **Prueba en el emulador:** hizo la prueba de principio a fin y corrigió el fallo de navegación que encontró.
- **Documentación:** redactó este README.

### 5.2 Fases y agentes

El plan detallado, con la matriz de qué archivos tocaba cada agente, está en [`docs/PLAN_AGENTES.md`](docs/PLAN_AGENTES.md).

| Fase | Tarea | Agente | Resultado |
|---|---|---|---|
| 0 | Planificación | `agent-organizer` | Leyó el código y escribió `docs/PLAN_AGENTES.md`, con diseño, fases, propiedad de archivos y un prompt por tarea |
| 1 | T1 · Dependencias, manifest, `CartelImagen` | `mobile-app-developer` | Coil, CameraX, ML Kit y ZXing; permisos; copias de seguridad desactivadas. Bajó Coil a 3.3.0 porque 3.6.3 arrastraba un kotlin-stdlib 2.4 incompatible |
| 1 | T2 · Entidades, DAO, dominio, repositorios | `kotlin-specialist` | Tablas `Tramo` y `Entrada`, base de datos v4, SQL atómico, `CompraRepository` y `EntradaRepository` |
| 2 | T3 · Revisión de esquema y concurrencia | `database-optimizer` | Corrigió escrituras que pisaban datos (`actualizarFicha`, `fijarActivo`) |
| 2 | T3b · Tests unitarios | `test-automator` | 33 tests iniciales con DAO falsos |
| 3 | T4 · Cartel del evento | `mobile-app-developer` | Photo Picker, copia interna, conservar el cartel al editar y tramo "General" por defecto |
| 3 | T5a · Compra (límite 10 y asistentes) | `mobile-app-developer` | Selector de 1 a 10 y formulario por entrada |
| 3 | T5b · Mis entradas con QR | `kotlin-specialist` | QR por API con respaldo ZXing; estado usada |
| 3 | T6 · Panel RRPP | `mobile-app-developer` | Pestaña RRPP, gestión por evento y panel personal |
| 3 | T7 · Escáner | `kotlin-specialist` | CameraX, ML Kit, permisos, pausa entre lecturas y código manual |
| 3 | T8 · Gestión de tramos | `mobile-app-developer` | Pantalla de tramos |
| 4 | T9 · Navegación e integración | `kotlin-specialist` | Rutas, `guardar` devuelve el id y primer build completo en verde |
| 5 | T11 · Revisión de seguridad | `security-engineer` | Solo lectura: teléfono vacío, QR en caché, DNI repetido, borrado en cascada… |
| 5 | T12 · Revisión de código | `code-reviewer` | Solo lectura: navegación al girar el móvil, doble pulsación, estados de carga, escáner… |
| 5 | T13 · Correcciones | `debugger` | Aplicó 20 correcciones (S1–S9 y C1–C11) y dejó 36 tests en verde |
| — | PIN de organizador, prueba en el emulador y README | Claude Code directamente | Sin agentes |

Las fases 1 y 3 se ejecutaron **en paralelo**. Para evitar conflictos:
- Cada agente tenía asignada una carpeta en exclusiva y su propio `strings_<funcionalidad>.xml`.
- Solo el agente de integración (T9) tocaba la navegación.
- Todos recibieron la instrucción de no revertir los cambios del desarrollador sin commit.

### 5.3 Prompts utilizados

**Petición original del desarrollador:**

> en este proyecto falta terminar el panel de rrpp, falta que a los eventos se les pueda añadir fotos del cartel, quiero que el comprar entradas tenga un maximo de 10 por compra, para evitar un ataque denegacion de servicios, que tenga un formulario para rellenar los datos del asistente y que mediante una api que tienes que buscar genere un qr y se le guarde la entrada en mi entradas, en el panel del rrpp pueda escanear ese qr y validar la entrada, y esa entrada una vez validada no se pueda volvr a usar, que por evento se pueda sacar tramos de las entradas y que se pueda elegir el precio y la cantidad de entradas por tramo, y comprueba que todo funciona usando el agente @agent-organizer para lanzar multiples agentes para desarrollarlo

**Peticiones posteriores:**
- *"añade un PIN de organizador para proteger la gestión"*
- *"lanza el emulador para verlo"*
- *"con el emulador haz una prueba completa del programa comprobando que funciona todo, si no detectas errores quiero que redactes un readme explicando el proyecto completo, como lo hemos organizado, cual ha sido tu implicacion y cual ha sido la mia, los agentes y promts utilizados y que hagas el commit"*

**Prompt al `agent-organizer` (resumen fiel):**

> Planifica el trabajo sobre la app Android (Kotlin, Compose, Room, Navigation, ViewModel). No descartes los cambios sin commit de `Evento.kt`, `AftrApp.kt` y `Pantalla.kt`. Lee el código entero (entidades, DAO, versión de la base de datos, repositorios, ViewModels, pantallas, rutas, rol RRPP y cómo funcionan hoy la compra y "Mis entradas"). Escribe `docs/PLAN_AGENTES.md` con:
> - las subtareas y el agente adecuado para cada una;
> - las dependencias entre tareas y cuáles pueden ir en paralelo sin tocar los mismos archivos;
> - los cambios en Room y la estrategia de migración;
> - las dependencias nuevas con su versión y los permisos del manifest;
> - qué archivos son de cada agente;
> - una fase final de verificación.
>
> Los requisitos son: (1) terminar el panel RRPP; (2) cartel del evento desde la galería, copiado al almacenamiento interno; (3) máximo de 10 entradas por compra en la interfaz y en el ViewModel/repositorio; (4) formulario por asistente con validación; (5) QR mediante una API externa a investigar (QR Server), cargado con Coil, con un UUID imposible de adivinar y respaldo con ZXing; (6) escáner con CameraX y ML Kit con validación atómica VALIDA→USADA; (7) tramos con precio y cantidad sin sobreventa; (8) que compile y pasen los tests del límite de 10, del stock y del uso único. Devuelve las fases con un prompt autocontenido para cada tarea.

**Prompts a los agentes de desarrollo.** Siguen todos el mismo patrón; los textos completos de cada tarea están en `docs/PLAN_AGENTES.md`, sección 4:

> Proyecto Android en `…\aftrEvents` (Kotlin, Compose, Room). Lee `docs/PLAN_AGENTES.md` (secciones 1, 2 y 5) y ejecuta la tarea **Tn**. Firmas reales de la capa de datos: `<firmas concretas>`. Solo toca `<sus carpetas>` y su `strings_<funcionalidad>.xml`. Hay otros agentes trabajando en paralelo en `<otras carpetas>`: no edites sus archivos, ni `ui/navigation/*`, gradle o el manifest. `Evento.kt`, `AftrApp.kt` y `Pantalla.kt` tienen cambios del usuario sin commit: consérvalos. Al terminar compila con `gradlew.bat :app:compileDebugKotlin`, ignora los errores de archivos ajenos que estén a medias e informa de los archivos tocados y de la API que expones.

**Mensajes de coordinación enviados durante la ejecución:**
- **A T1:** *"con tus dependencias el classpath arrastra kotlin-stdlib 2.4.x y el compilador es Kotlin 2.2 → baja a versiones compatibles (Coil 3.3.0, coroutines-test 1.10.2, ZXing 3.5.3) y verifica que compila"*.
- **A T4:** *"FormularioViewModel enviaba `imagen = ""`, así que editar un evento borraría el cartel: conserva la ruta actual. Un evento nuevo se crea sin tramos: crea un tramo General por defecto. Si ya tiene tramos, oculta los campos de aforo y precio"*.

**Prompt de integración (T9):**
- Cablear todas las pantallas con sus firmas reales, añadir las rutas `Compra`, `Escaner/{rrppId}/{eventoId}` y `Tramos/{eventoId}`, y hacer que tras la compra se vaya a Entradas con `popUpTo`.
- Hacer que `EventoRepository.guardar` devuelva el id y quitar `sumarVenta` si nadie lo usa.
- Arreglar cualquier error de compilación del módulo, sin quitar funcionalidad, hasta que `assembleDebug` y `testDebugUnitTest` terminen en verde.

**Prompts de revisión (T11 y T12, solo lectura):**
- **Seguridad:** límite de 10 aplicado en el repositorio, UUID con SecureRandom, validación sin carreras, que a la API solo salga el UUID, datos personales en copias de seguridad y registros, permisos, acceso RRPP, recorridos de ruta en `ImagenStorage` y componentes exportados. Lista priorizada con archivo:línea.
- **Código:** solo fallos reales (compra, escáner y ciclo de vida, orden de argumentos en la navegación, conservar el cartel, claves de ViewModel, IO en el hilo principal, textos duplicados).

**Prompt de correcciones (T13):** la lista de los 20 hallazgos aceptados, S1–S9 de seguridad y C1–C11 de código, cada uno con su archivo y la corrección esperada. Además, una restricción explícita: mantener la API del QR como fuente principal, porque es un requisito del desarrollador, y solo desactivar su caché en disco.

---

## 6. Limitaciones conocidas

- **Sin servidor:** el límite de 10 es por compra, no por persona; repitiendo compras se pueden conseguir más entradas. Un sistema real necesitaría un servidor que aplique la regla y un pago real; la compra es simulada.
- **Acceso RRPP:** se entra con email y teléfono, que son datos conocidos por otras personas, no secretos.
- **PIN de organizador:**
  - No se puede recuperar; si se olvida, hay que borrar los datos de la app.
  - Lo fija quien abre primero la gestión.
  - El bloqueo por intentos depende del reloj del dispositivo.
- **QR por API de terceros:** el código de la entrada viaja a `api.qrserver.com`. Quien tenga acceso a los registros de ese servicio podría usar la entrada antes que su comprador.
- **Datos personales sin cifrar:** la base de datos local no está cifrada (no se usa SQLCipher).
- **Migración destructiva:** al subir la versión del esquema se pierden los datos.
