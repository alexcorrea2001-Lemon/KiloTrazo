# KiloTrazo v0.4.0 — Plan de implementación

> **Para agentes:** SUB-SKILL REQUERIDA: superpowers:executing-plans (ejecución en esta sesión, con un revisor independiente al final).

**Objetivo:** guardar los pesos en el Google Drive de la persona, en la carpeta que ella elija: una hoja de cálculo que también se puede corregir desde el ordenador, copias automáticas y recuperación en un móvil nuevo.

**Enfoque:** se parte del código de Drive de Sycee 3.0.9 (`data/drive`), que ya funciona: permiso, llamadas REST, comparación a tres bandas y retención. Cambian la carpeta (se elige), el contenido (una sola hoja), la regla de un peso por día y la escritura (de una vez).

**Tecnología nueva:** `play-services-auth` y `kotlinx-coroutines-play-services`. Drive v3 y Sheets v4 por REST con OkHttp, sin más bibliotecas de Google.

**Diseño aprobado:** https://claude.ai/artifact/S5Uqmwnnm9ctmj1zceR8np («Google Drive y Sheets», «Copias») y las pantallas «Drive» de https://claude.ai/artifact/58FcXoXk9FFmuDUyTgahnM. Donde no coincidan, manda este plan.

**Fuera de esta entrega:** PDF, Excel y CSV (0.5).

## Restricciones globales

- **Versión:** `0.4.0`, `versionCode 400`. Sale de `main` (0.3.1).
- **Opcional:** sin conectar Drive, la app funciona igual que hoy.
- **Permiso:** solo `drive.file`. La app ve lo que ella crea y la carpeta elegida, no el resto del Drive ni lo que ya hubiera en esa carpeta.
- **Sin secretos:** Google reconoce la app por su identificador y su firma. No hay claves ni identificadores de cliente en el repositorio.
- **Sin notificaciones:** errores, avisos y conflictos se ven solo dentro de la app.
- **Nada se pierde en silencio:** un conflicto no cambia nada hasta que la persona elige; lo que se borra en la hoja va a la papelera del móvil.
- **Solo peso:** la hoja no lleva medidas corporales. Altura, ajustes, papelera y medidas antiguas viajan en las copias.
- **Unidades en la hoja:** siempre kg. Un peso guardado en libras no cambia por pasar por la hoja.
- **Base de datos principal:** sigue en la versión 1. El estado de Drive va en otra, cifrada igual, que nunca entra en las copias.
- **Token:** solo en memoria. Nunca en disco ni en registros.
- **APK** de menos de 10 MB.

## Qué hay en Drive

En la carpeta elegida, o en una nueva llamada `KiloTrazo` en «Mi unidad»:

- Hoja `KiloTrazo`. Pestaña `Peso`: Fecha, Hora, Peso (kg), Notas y un identificador en una columna oculta. Pestaña `Resumen`: media, mínimo, máximo y registros de cada mes, con fórmulas; la app la escribe y nunca la lee.
- Carpeta `Copias de seguridad`.

La hoja y las carpetas creadas llevan `appProperties` (`app` = identificador de la app, `tipo` = `hoja`, `copias` o `carpeta`). Se buscan por ahí, no por el nombre: se pueden renombrar o mover.

## Atención en la revisión

1. **La hoja se edita, se ordena o se le insertan filas mientras se sincroniza:** no se escribe en la fila equivocada.
2. **Dos registros intercambian sus fechas**, en la hoja o en el móvil: no falla el límite de uno por día ni acaba nada en la papelera.
3. **Se vacía o se borra la hoja entera:** no se borran todos los pesos del móvil. Con más de 10 registros y más de la mitad borrados de golpe, se para y se pregunta.
4. **La conexión se corta entre un paso y el siguiente:** al repetir no hay duplicados ni conflictos falsos.
5. **Se retira el permiso desde la cuenta de Google, o se borra la carpeta elegida:** la app lo dice, los datos del móvil siguen y se puede volver a conectar.

## Tareas

### 1. App de prueba firmada
`app/build.gradle.kts`, `.github/workflows/ci.yml`, `docs/google-cloud.md`.

Google solo da acceso a una app con firma conocida, y la de depuración cambia en cada compilación.

- [ ] Tipo de compilación `prueba`: como `release`, con `applicationIdSuffix ".prueba"`, nombre «KiloTrazo prueba» y sin buscar actualizaciones. Se instala al lado de la app normal, sin tocar sus datos.
- [ ] CI la firma con los secretos y la deja como `kilotrazo-prueba` en las ramas `version-*`.
- [ ] Comprobar que `AuthorizationRequest.ResourceParameter.PICKER_OAUTH_TRIGGER` existe en la versión de `play-services-auth` elegida.

### 2. Comprobación con Google de verdad (necesita el proyecto de Google Cloud)
`P/data/drive/{CuentaGoogle,ApiGoogle,Nube}.kt`, `P/di/DriveModule.kt`.

```kotlin
suspend fun conectar(elegirCarpeta: Boolean): ResultadoConexion   // Conectado(token, carpetaId?), PideConsentimiento, Error
suspend fun token(renovar: Boolean): String                       // lanza NecesitaReconectar
interface Nube { /* la de Sycee */ suspend fun mover(id: String, a: String); suspend fun buscarPropios(tipo: String): List<ArchivoDrive> }
```

- [ ] Pruebas con MockWebServer: 401 y token nuevo una sola vez, 403, 404, 429, 5xx, respuesta rara, más de una página de resultados, `appProperties`.
- [ ] En el móvil del propietario: elegir una carpeta suya, crear dentro la hoja y una copia, moverlas a otra y volver a encontrarlas tras reinstalar.
- [ ] **Si Google no deja escribir en una carpeta elegida:** la app crea la carpeta `KiloTrazo` y explica que se puede arrastrar a cualquier sitio desde Drive. La app la sigue por su identificador, así que el resultado es el mismo.

Esta tarea va antes que el resto porque la documentación de Google no aclara qué permiso da elegir una carpeta.

### 3. Filas y comparación (código puro)
`P/domain/sync/{FilaPeso,Reconciliador}.kt`.

```kotlin
data class PesoHoja(val fecha: LocalDate, val hora: LocalTime?, val gramos: Int, val notas: String)
data class FilaHoja(val fila: Int, val id: String?, val peso: PesoHoja?, val error: String?)
fun leerFilas(celdas: List<List<JsonElement>>, hoy: LocalDate): List<FilaHoja>
fun reconciliar(movil: Map<String, PesoHoja>, hoja: List<FilaHoja>, base: Map<String, PesoHoja>, abiertos: Set<String>): Plan
```

- [ ] Una prueba por cada fila de la tabla «Qué ocurre en cada caso» del diseño.
- [ ] Fechas y horas escritas como número o como texto; coma o punto; peso fuera de límites; fecha futura; hora vacía; fila copiada con el mismo identificador; filas desordenadas.
- [ ] Los casos 2 y 3 de «Atención en la revisión».
- [ ] Prueba al azar: 1 000 historias de cambios en los dos lados. Al terminar y resolver los conflictos, móvil y hoja son iguales, no hay fechas repetidas y sincronizar otra vez no cambia nada.

### 4. Sincronizador
`P/data/drive/{SyncDb,Sincronizador,PesosSync}.kt`.

- [ ] Orden: identificadores de las filas nuevas → móvil, en una transacción → hoja → `base`. `base` se guarda solo si todo ha ido bien.
- [ ] Antes de escribir se vuelve a leer la columna de identificadores; si algo se ha movido, se empieza de nuevo (tres intentos). Todos los cambios de la hoja van en un único `batchUpdate`, que Google aplica entero o no aplica.
- [ ] Lo que llega de la hoja queda en el historial del registro con origen `ORDENADOR`; antes de recibir cambios se guarda una copia en el móvil.
- [ ] `resolver(id, conMovil: Boolean)`: gana la versión elegida y se vuelve a sincronizar.
- [ ] Hoja borrada en Drive: se rehace desde el móvil. Pestaña o cabecera estropeada: no se toca nada y se avisa.
- [ ] Pruebas con `FakeNube`: corte en cada paso, repetición sin cambios, permiso retirado, hoja editada a mitad.

### 5. Cuándo se sincroniza
`P/data/drive/TrabajoSync.kt`, `P/KiloTrazoApp.kt`.

- [ ] 30 segundos después de un cambio; al abrir la app si hay algo pendiente, si falló o si han pasado 15 minutos; cada 12 horas, y al pulsar «Guardar ahora». Opción «Solo con wifi».

### 6. Copias y móvil nuevo
`P/data/drive/CopiasDrive.kt`, `P/domain/copia/Retencion.kt`.

- [ ] Una copia al día si hubo cambios. Se conservan 7 diarias, 4 semanales y 12 mensuales. Las antiguas solo se borran si la nueva ha subido y se puede leer.
- [ ] Móvil nuevo: se restaura la última copia y se aplican los cambios posteriores de la hoja; sin copia, se reconstruye desde la hoja.
- [ ] Móvil con pesos que se conecta a una hoja que ya existe: se comparan; los días iguales se enlazan y los distintos son conflictos.
- [ ] Volver a una copia anterior: antes se guarda el estado actual; después, móvil y hoja quedan como en ella.

### 7. Pantallas
`P/ui/drive/{DriveScreen,DriveViewModel,ConflictosScreen}.kt`, Ajustes, Inicio y bienvenida.

- [ ] Elegir dónde: una carpeta mía o una nueva. Cambiar de carpeta mueve la hoja y las copias; no crea otras.
- [ ] Ya conectado: carpeta, cuenta, última vez, copias, «Guardar ahora», «Ver en Drive» y «Dejar de usar Drive», que conserva los datos del móvil y los de Drive.
- [ ] Conflictos: las dos versiones, con su fecha, y elegir una. Avisos con el número de fila.
- [ ] Inicio: un aviso solo si hay algo que resolver o lleva días sin poder guardar. Con copias en Drive ya no sale «Guarda una copia».
- [ ] «Ya usaba KiloTrazo» en la bienvenida, para recuperar los datos.
- [ ] Valores ocultos: tampoco se ven en los conflictos. Capturas en claro, oscuro, AMOLED, texto muy grande y tablet.

### 8. Cierre
- [ ] `docs/privacidad.md`, `README.md`, `CHANGELOG.md` y `CLAUDE.md`.
- [ ] Revisión independiente de toda la rama y un pase de arreglos.
- [ ] El propietario prueba «KiloTrazo prueba» con su cuenta: conectar, corregir en el ordenador, provocar un conflicto, y borrar e instalar de nuevo para recuperar.
- [ ] Publicar solo con su visto bueno.
