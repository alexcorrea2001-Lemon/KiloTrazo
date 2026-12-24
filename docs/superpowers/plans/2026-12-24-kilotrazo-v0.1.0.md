# KiloTrazo v0.1.0 — Plan de implementación

> **Para agentes:** SUB-SKILL REQUERIDA: superpowers:subagent-driven-development o superpowers:executing-plans. Los pasos usan casillas (`- [ ]`).

**Objetivo:** primera versión instalable de KiloTrazo. Permite apuntar peso y medidas, ver y corregir el historial, y guardar y recuperar una copia.

**Arquitectura:** Android nativo con un solo módulo `app` y paquetes `ui` → `domain` → `data`. `domain` es Kotlin puro. `data` usa Room sobre SQLCipher y DataStore. La base de datos impide los duplicados con índices únicos. Las piezas útiles se copian de Sycee 3.0.9 y se adaptan.

**Stack:** las versiones de `gradle/libs.versions.toml` de Sycee 3.0.9 (Kotlin 2.1.0, AGP 8.7.3, Gradle 8.14.3, Compose BOM 2024.12.01, Hilt 2.53.1, Room 2.6.1, SQLCipher 4.6.1, WorkManager 2.10.0). Pruebas con JUnit 4, Robolectric 4.14.1 y Turbine 1.2.0.

**Especificación:** `docs/superpowers/specs/2026-12-24-kilotrazo-design.md` (se exporta en la tarea 1 desde https://claude.ai/artifact/S5Uqmwnnm9ctmj1zceR8np)

**Fuera de esta entrega:** calendario, estadísticas y gráficas (0.2); Drive (0.3); PDF, Excel y CSV (0.4). También quedan para la 0.2 los resúmenes semanal y mensual de Inicio y sus dos columnas en tablet. La navegación tiene por ahora dos pestañas: Inicio e Historial.

## Rutas abreviadas

- `P/` = `app/src/main/java/io/github/alexcorrea2001lemon/kilotrazo/`
- `T/` = `app/src/test/java/io/github/alexcorrea2001lemon/kilotrazo/`
- `S/` = `app/src/main/java/io/github/alexcorrea2001lemon/sycee/` en el repositorio Sycee, solo para leer y copiar

«Copiar» significa: cambiar el paquete a `…kilotrazo`, los nombres `Sycee` a `KiloTrazo` y quitar todo lo que hable de dinero.

## Restricciones globales

- **Paquete:** `io.github.alexcorrea2001lemon.kilotrazo`. `minSdk 26`, `compileSdk 35`, `targetSdk 35`; solo `arm64-v8a` en release.
- **Versión:** `versionName "0.1.0"`, `versionCode 100` (MAYOR×10000 + MENOR×100 + CORRECCIÓN).
- **Valores:** el peso es `Int` en gramos y las medidas `Int` en décimas de milímetro. Nunca se guardan como `Double` ni `Float`.
- **Límites:** peso de 2 a 500 kg; medidas de 1 a 300 cm; sin fechas futuras.
- **Unicidad:** un peso activo por fecha y una medida activa por tipo y fecha.
- **Textos:** en español. Coma decimal y signo menos `−` (U+2212). Cifras tabulares.
- **Tono neutro:** subidas y bajadas usan el mismo color. Nada de «mejor», «peor», objetivos, IMC ni recordatorios.
- **Sin notificaciones:** no se pide `POST_NOTIFICATIONS`.
- **Repositorio público:** ningún secreto, keystore ni dato real. Las pruebas usan datos inventados.
- **APK release** de menos de 10 MB.
- **Licencia:** MIT, con el aviso de copyright de Sycee conservado.

## Atención en la revisión

1. **Medianoche con el formulario abierto:** se guarda la fecha que se ve en pantalla, no la del instante de guardar (tarea 7).
2. **Doble toque en «Guardar»:** crea un solo registro (tarea 7).
3. **Girar el móvil o que Android cierre la app a medio escribir:** no se pierde lo escrito (tarea 7).
4. **Pulsar «Deshacer» cuando el día ya se ha vuelto a ocupar:** no pisa el registro nuevo; avisa (tarea 4).
5. **Ocultar un tipo de medida con datos:** sus registros siguen en el historial y en las copias (tareas 5 y 9).

## Entorno

El proyecto se compila con JDK 17 o posterior y el SDK 35. Si el entorno no puede descargar de Google, Gradle y Maven, cada paso «Ejecutar» se comprueba en GitHub Actions: se sube la rama `version-0.1` y se lee el resultado de CI. En ese caso, el paso «falla» y el paso «pasa» son dos subidas distintas.

---

### Tarea 1: Proyecto que compila con la identidad básica

**Archivos:**
- Copiar: `gradlew`, `gradlew.bat`, `gradle/wrapper/*`, `gradle.properties`, `build.gradle.kts`, `settings.gradle.kts` (`rootProject.name = "KiloTrazo"`), `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `.gitignore` (añadir `*.kilotrazo`), `.github/workflows/ci.yml`, `.github/scripts/informe_errores.py`
- Copiar a `P/`: `domain/reloj/Reloj.kt`, `ui/theme/Paleta.kt`, `ui/theme/Tema.kt`, `data/ajustes/AjustesRepo.kt`
- Crear: `P/KiloTrazoApp.kt`, `P/MainActivity.kt`, `P/di/RelojModule.kt`, `app/src/main/AndroidManifest.xml`, `res/values/*`, `res/xml/data_extraction_rules.xml`, `res/xml/locales_config.xml`
- Crear: `LICENSE`, `README.md`, `CHANGELOG.md`, `CLAUDE.md`, `docs/superpowers/specs/2026-12-24-kilotrazo-design.md`, `docs/identidad/{bascula,silueta,cinta}.jpg`
- Prueba: `T/data/BaseDatosPrueba.kt` (`RelojFijo`), `T/ui/PaletaTest.kt`, `T/data/AjustesRepoTest.kt`

**Interfaces — produce:**
- `interface Reloj { fun hoy(): LocalDate; fun ahoraMs(): Long; fun hora(): LocalTime }`
- `class RelojFijo(var fecha: LocalDate = LocalDate.of(2030, 3, 15), var ms: Long = 1_000L, var horaFija: LocalTime = LocalTime.of(8, 12)) : Reloj`
- `enum class UnidadPeso(val simbolo: String) { KG("kg"), LB("lb") }` y `enum class UnidadLongitud(val simbolo: String) { CM("cm"), IN("in") }` en `P/domain/medida/Unidades.kt`
- `enum class Logo(val nombre: String) { BASCULA("Báscula"), SILUETA("Silueta"), CINTA("Cinta métrica") }`
- `data class Ajustes(tema, modoAcento, acento, acentoPersonalizado, icono: Logo, tamanoTexto, letra, formaTarjetas, tinteFondo, compacto, vibracion, modoDiscreto, discretoTemporal, bloqueo, bloqueoTras, ocultarEnRecientes, unidadPeso: UnidadPeso, unidadLongitud: UnidadLongitud, buscarActualizaciones, actualizacionesSoloWifi, versionDisponible: String?, bienvenidaVista)`; los campos sin tipo conservan el de Sycee
- `AjustesRepo`: un `suspend fun` por ajuste, con los nombres de Sycee, más `icono(l: Logo)`, `unidadPeso(u: UnidadPeso)`, `unidadLongitud(u: UnidadLongitud)`, `ultimaCopiaLocal()` y `ultimoMantenimiento()`
- `@Composable fun KiloTrazoTheme(ajustes: Ajustes, contenido: @Composable () -> Unit)` y `LocalColoresKiloTrazo: ColoresKiloTrazo(aviso, avisoFondo, heroe, borde, textoSuave, esOscuro)`

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun colorInicialCoral() { assertEquals(Acento.CORAL, Acento.POR_DEFECTO); assertEquals(0xFFFD6365, Acento.CORAL.argb); assertEquals(12, Acento.entries.size) }
@Test fun ajustesIniciales() = runBlocking {
    val a = repo.ajustes.first()
    assertEquals(Logo.BASCULA, a.icono); assertEquals(UnidadPeso.KG, a.unidadPeso); assertEquals(UnidadLongitud.CM, a.unidadLongitud)
    assertEquals(false, a.bloqueo); assertEquals(Tema.AUTOMATICO, a.tema)
}
@Test fun lasUnidadesSeRecuerdan() = runBlocking { repo.unidadPeso(UnidadPeso.LB); assertEquals(UnidadPeso.LB, repo.ajustes.first().unidadPeso) }
```

- [ ] **Paso 2:** montar el proyecto. En `app/build.gradle.kts`: quitar ML Kit y `play.services.auth` (vuelve en la 0.3), renombrar las variables de firma a `KILOTRAZO_KEYSTORE_PATH`, `KILOTRAZO_KEYSTORE_PASSWORD`, `KILOTRAZO_KEY_ALIAS` y `KILOTRAZO_KEY_PASSWORD`, y añadir `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`. Permisos del manifiesto: `INTERNET` y `REQUEST_INSTALL_PACKAGES`. `allowBackup="false"`.
- [ ] **Paso 3:** en `ci.yml`, ejecutar en `main`, en ramas `version-*` y en cada pull request; conservar el APK de depuración 7 días con el nombre `kilotrazo-debug`.
- [ ] **Paso 4:** en `Paleta.kt`, CORAL pasa a `0xFFFD6365` y es `POR_DEFECTO`. Descripciones de `TipoLetra`: SERIFA «Aire de cuaderno», MONO «Cifras de ancho fijo». Colores de arranque: fondo `#181B3A`.
- [ ] **Paso 5:** `MainActivity` muestra el texto «KiloTrazo» dentro de `KiloTrazoTheme`. `CLAUDE.md` recoge las restricciones globales de este plan. `LICENSE` conserva «Copyright (c) 2026 alexcorrea2001-Lemon» y añade «Incluye código de Sycee, con licencia MIT».
- [ ] **Paso 6:** ejecutar `./gradlew lintDebug testDebugUnitTest assembleDebug assembleRelease`. Esperado: `BUILD SUCCESSFUL`.
- [ ] **Paso 7:** `git commit -m "Proyecto base de KiloTrazo a partir de Sycee"`

---

### Tarea 2: Unidades, lectura y formato

**Archivos:**
- Modificar: `P/domain/medida/Unidades.kt`
- Crear: `P/domain/medida/Valores.kt`, `P/domain/medida/Teclado.kt`, `P/domain/texto/Texto.kt`
- Prueba: `T/domain/ValoresTest.kt`, `T/domain/TecladoTest.kt`

**Interfaces — produce:**
- `class ValorInvalido(val motivo: String) : IllegalArgumentException(motivo)`
- `fun leerPeso(texto: String, u: UnidadPeso): Result<Int>` y `fun leerLongitud(texto: String, u: UnidadLongitud): Result<Int>`
- `fun formatearPeso(gramos: Int, u: UnidadPeso, conUnidad: Boolean = true): String` y `fun formatearLongitud(decimasMm: Int, u: UnidadLongitud, conUnidad: Boolean = true): String`
- `fun formatearDiferenciaPeso(gramos: Int, u: UnidadPeso): String` y `fun formatearDiferenciaLongitud(decimasMm: Int, u: UnidadLongitud): String`
- `fun esCambioRaro(nuevo: Int, cercano: Int?): Boolean`
- `data class EdicionValor(val texto: String, val cursor: Int)`, `fun teclear(texto: String, cursor: Int, tecla: String): EdicionValor`, `fun ajustarDecima(texto: String, pasos: Int): String`
- `fun claveTexto(s: String): String` (copiada de `S/domain/calculo/Estadisticas.kt`: minúsculas, sin tildes ni espacios sobrantes)

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun leeConComaYConPunto() { assertEquals(78_400, leerPeso("78,4", KG).getOrThrow()); assertEquals(78_450, leerPeso("78.45", KG).getOrThrow()); assertEquals(78_000, leerPeso("78,", KG).getOrThrow()) }
@Test fun leeOtrasUnidades() { assertEquals(78_381, leerPeso("172,8", LB).getOrThrow()); assertEquals(8_400, leerLongitud("84", CM).getOrThrow()); assertEquals(8_407, leerLongitud("33,1", IN).getOrThrow()) }
@Test fun formatea() { assertEquals("78,4 kg", formatearPeso(78_400, KG)); assertEquals("80,0 kg", formatearPeso(80_000, KG)); assertEquals("78,45", formatearPeso(78_450, KG, conUnidad = false)); assertEquals("101,5 cm", formatearLongitud(10_150, CM)) }
@Test fun diferencias() { assertEquals("−0,3 kg", formatearDiferenciaPeso(-300, KG)); assertEquals("+0,3 kg", formatearDiferenciaPeso(300, KG)); assertEquals("0,0 kg", formatearDiferenciaPeso(0, KG)) }
@Test fun idaYVueltaNoCambiaLoMostrado() {
    for (c in 500..110_000) { val t = "${c / 100},${(c % 100).toString().padStart(2, '0')}"; val g = leerPeso(t, LB).getOrThrow(); assertEquals(g, leerPeso(formatearPeso(g, LB, false), LB).getOrThrow()) }
    for (c in 40..11_800) { val t = "${c / 100},${(c % 100).toString().padStart(2, '0')}"; val d = leerLongitud(t, IN).getOrThrow(); assertEquals(d, leerLongitud(formatearLongitud(d, IN, false), IN).getOrThrow()) }
}
@Test fun limites() {
    assertTrue(leerPeso("1,99", KG).isFailure); assertTrue(leerPeso("2", KG).isSuccess); assertTrue(leerPeso("500", KG).isSuccess); assertTrue(leerPeso("500,01", KG).isFailure)
    assertTrue(leerLongitud("0,9", CM).isFailure); assertTrue(leerLongitud("300", CM).isSuccess); assertTrue(leerLongitud("300,1", CM).isFailure)
    listOf("", "abc", "7,8,4", "78,456", "-5").forEach { assertTrue(it, leerPeso(it, KG).isFailure) }
}
@Test fun cambioRaro() { assertFalse(esCambioRaro(88_000, 80_000)); assertTrue(esCambioRaro(88_100, 80_000)); assertTrue(esCambioRaro(71_900, 80_000)); assertFalse(esCambioRaro(8_050, null)) }
@Test fun teclado() {
    assertEquals(EdicionValor("78,4", 4), teclear("78,", 3, "4")); assertEquals("78,45", teclear("78,45", 5, "9").texto)
    assertEquals("0,", teclear("", 0, ",").texto); assertEquals("78", teclear("78,", 3, "⌫").texto)
    assertEquals("78,5", ajustarDecima("78,4", 1)); assertEquals("78,9", ajustarDecima("79", -1)); assertEquals("0,0", ajustarDecima("", -1))
}
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*ValoresTest" --tests "*TecladoTest"`. Esperado: no compila (`Unresolved reference: leerPeso`).
- [ ] **Paso 3:** implementar. Conversión con `BigDecimal` y `HALF_UP`: 1 lb = 453,59237 g; 1 in = 254 décimas de mm. Al mostrar se redondea a centésimas y se quita la segunda decimal si es cero; siempre queda al menos una. Mensajes de error: «Escribe un valor», «Usa como mucho dos decimales», «El peso debe estar entre 2 y 500 kg», «La medida debe estar entre 1 y 300 cm» (los límites se expresan en la unidad elegida). `Teclado.kt` parte de `S/domain/dinero/EdicionImporte.kt` sin operadores y con 7 caracteres como máximo.
- [ ] **Paso 4:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 5:** `git commit -m "Unidades: lectura, formato y teclado"`

---

### Tarea 3: Base de datos cifrada que impide duplicados

**Archivos:**
- Crear: `P/data/db/Entidades.kt`, `P/data/db/Daos.kt`, `P/data/db/Conversores.kt`, `P/data/db/KiloTrazoDb.kt`, `P/di/DbModule.kt`
- Copiar: `P/data/db/ClaveDb.kt` (alias `kilotrazo_db`)
- Generado y versionado: `app/schemas/…KiloTrazoDb/1.json`
- Prueba: `T/data/BaseDatosPrueba.kt` (añadir `dbPrueba()`), `T/data/KiloTrazoDbTest.kt`

**Interfaces — produce:**

```kotlin
@Entity(tableName = "pesos", indices = [Index("fecha"), Index("fechaActiva", unique = true)])
data class PesoEntity(@PrimaryKey val id: String, val fecha: LocalDate, val hora: LocalTime?, val gramos: Int, val notas: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long? = null, val fechaActiva: LocalDate? = fecha)

@Entity(tableName = "tipos_medida", indices = [Index("clave", unique = true)])
data class TipoMedidaEntity(@PrimaryKey val id: String, val nombre: String, val clave: String, val orden: Int, val visible: Boolean, val predefinido: Boolean, val createdAt: Long, val updatedAt: Long)

@Entity(tableName = "medidas", indices = [Index("tipoId"), Index("fecha"), Index("claveActiva", unique = true)])
data class MedidaEntity(@PrimaryKey val id: String, val tipoId: String, val fecha: LocalDate, val hora: LocalTime?, val decimasMm: Int, val notas: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long? = null, val claveActiva: String? = claveMedida(tipoId, fecha))

enum class Origen { MOVIL, ORDENADOR, IMPORTACION, RESTAURACION }

@Entity(tableName = "cambios", indices = [Index("entidadId")])
data class CambioEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val entidadId: String, val campo: String, val antes: String?, val despues: String?, val origen: Origen, val momento: Long)
```

- `fun claveMedida(tipoId: String, fecha: LocalDate) = "$tipoId|${fecha.toEpochDay()}"`
- `fun PesoEntity.borrado(ms: Long)` y `fun PesoEntity.recuperado(ms: Long)` (igual en `MedidaEntity`): cambian a la vez `deletedAt`, `updatedAt` y la columna única. Es la única forma permitida de borrar o recuperar.
- DAO `pesos()`, `medidas()`, `tipos()` y `cambios()`, cada uno con `guardar(x)` (`@Upsert`), `guardarNuevo(x)` (falla si ya existe; en `medidas()` se llama `guardarNueva`), `obtener(id)`, `volcar()`, `eliminar(ids: List<String>)` y `vaciar()`; además:
  - `pesos().activos(): Flow<List<PesoEntity>>` (fecha descendente), `pesos().activoEn(f: LocalDate): PesoEntity?`, `pesos().borrados(): Flow<List<PesoEntity>>`
  - `medidas().activas(): Flow<List<MedidaEntity>>`, `medidas().activa(clave: String): MedidaEntity?`, `medidas().activasEn(f: LocalDate): List<MedidaEntity>`, `medidas().borradas(): Flow<List<MedidaEntity>>`, `medidas().cuantasDe(tipoId: String): Int` (incluye borradas)
  - `tipos().todos(): Flow<List<TipoMedidaEntity>>` (por `orden`)
  - `cambios().de(entidadId: String): Flow<List<CambioEntity>>` (reciente primero)

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun dosPesosActivosElMismoDiaNoCaben() = runTest { db.pesos().guardarNuevo(peso("a", dia15)); assertThrows(SQLiteConstraintException::class.java) { runBlocking { db.pesos().guardarNuevo(peso("b", dia15)) } } }
@Test fun unBorradoDejaElDiaLibre() = runTest { db.pesos().guardar(peso("a", dia15).borrado(9)); db.pesos().guardarNuevo(peso("b", dia15)); assertEquals("b", db.pesos().activoEn(dia15)!!.id) }
@Test fun mismaMedidaElMismoDiaNoCabePeroOtraSi() = runTest {
    db.medidas().guardarNueva(medida("a", "cintura", dia15)); db.medidas().guardarNueva(medida("b", "pecho", dia15))
    assertThrows(SQLiteConstraintException::class.java) { runBlocking { db.medidas().guardarNueva(medida("c", "cintura", dia15)) } }
}
@Test fun fechaYHoraVuelvenIguales() = runTest { val p = peso("a", dia15).copy(hora = null); db.pesos().guardar(p); assertEquals(p, db.pesos().obtener("a")) }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*KiloTrazoDbTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar. `guardarNuevo` y `guardarNueva` usan `@Insert(onConflict = ABORT)`. Fecha = `toEpochDay()`; hora = minuto del día. `@Database(version = 1, exportSchema = true)`. `DbModule` copia el de Sycee con el archivo `kilotrazo.db` y **sin** `fallbackToDestructiveMigration`.
- [ ] **Paso 4:** ejecutar el mismo comando. Esperado: PASS, y existe `app/schemas/**/1.json`.
- [ ] **Paso 5:** `git add app/schemas` y el resto; `git commit -m "Base de datos: un registro por día"`

---

### Tarea 4: Reglas del peso, deshacer y papelera

**Archivos:**
- Crear: `P/data/repo/Resultados.kt`, `P/data/repo/PesosRepo.kt`, `P/data/repo/PapeleraRepo.kt`, `P/data/repo/DeshacerRepo.kt`
- Prueba: `T/data/PesosRepoTest.kt`, `T/data/PapeleraRepoTest.kt`

**Interfaces — consume:** entidades y DAO de la tarea 3, `Reloj`. **Produce:**

```kotlin
fun interface AvisoCambios { fun cambio() }              // en la 0.1 no hace nada; la 0.3 lo conecta a Drive
data class Deshacer(val pesos: List<PesoEntity>, val medidas: List<MedidaEntity>, val creados: List<String>)
sealed interface ResultadoGuardar {
    data class Guardado(val ids: List<String>, val deshacer: Deshacer) : ResultadoGuardar
    data class DiaOcupado(val existentes: List<String>) : ResultadoGuardar
    data object FechaFutura : ResultadoGuardar
}
data class DatosPeso(val fecha: LocalDate, val hora: LocalTime?, val gramos: Int, val notas: String = "")
class PesosRepo(db: KiloTrazoDb, reloj: Reloj, aviso: AvisoCambios) {
    fun pesos(): Flow<List<PesoEntity>>
    suspend fun enFecha(f: LocalDate): PesoEntity?
    suspend fun masCercano(f: LocalDate, excepto: String?): PesoEntity?   // empate: el anterior
    suspend fun guardar(d: DatosPeso, id: String? = null, sustituir: Boolean = false): ResultadoGuardar
    suspend fun borrar(id: String): Deshacer
    fun cambios(id: String): Flow<List<CambioEntity>>
}
class DeshacerRepo(db, reloj, aviso) { suspend fun deshacer(d: Deshacer): Boolean }   // false = el día se ha vuelto a ocupar; no cambia nada
class PapeleraRepo(db, reloj, aviso) {
    fun borrados(): Flow<List<Borrado>>                    // data class Borrado(id, tipoId: String?, fecha, valor: Int, diasRestantes: Int); tipoId null = peso
    suspend fun recuperar(id: String, sustituir: Boolean = false): ResultadoGuardar
    suspend fun eliminar(ids: List<String>)
    suspend fun purgar(dias: Int = 30)
}
```

- [ ] **Paso 1: escribir las pruebas** (valores inventados; `d(n)` = día n de marzo de 2030, hoy es el 15)

```kotlin
@Test fun segundoPesoDelDiaNoSeCrea() = runTest { val a = nuevo(d(15), 78_400); assertEquals(DiaOcupado(listOf(a)), repo.guardar(DatosPeso(d(15), null, 78_100))); assertEquals(1, repo.pesos().first().size) }
@Test fun sustituirMandaElAnteriorALaPapelera() = runTest { val a = nuevo(d(15), 78_400); repo.guardar(DatosPeso(d(15), null, 78_100), sustituir = true); assertNotNull(db.pesos().obtener(a)!!.deletedAt); assertEquals(78_100, repo.enFecha(d(15))!!.gramos) }
@Test fun editarNoCreaOtroYAnotaElCambio() = runTest { val a = nuevo(d(15), 78_400); repo.guardar(DatosPeso(d(15), null, 78_100), id = a); val c = repo.cambios(a).first().first { it.campo == "valor" }; assertEquals("78400" to "78100", c.antes to c.despues); assertEquals(1, repo.pesos().first().size) }
@Test fun moverAUnDiaOcupadoPregunta() = runTest { val a = nuevo(d(14), 78_400); val b = nuevo(d(15), 78_100); assertEquals(DiaOcupado(listOf(b)), repo.guardar(DatosPeso(d(15), null, 78_400), id = a)); assertEquals(d(14), db.pesos().obtener(a)!!.fecha) }
@Test fun fechaFutura() = runTest { assertEquals(FechaFutura, repo.guardar(DatosPeso(d(16), null, 78_400))) }
@Test fun masCercano() = runTest { val a = nuevo(d(10), 78_000); val b = nuevo(d(14), 79_000); assertEquals(b, repo.masCercano(d(15), null)!!.id); assertEquals(a, repo.masCercano(d(12), null)!!.id); assertEquals(a, repo.masCercano(d(14), b)!!.id) }
@Test fun deshacerCrearEditarBorrarYSustituir() = runTest { /* tras cada operación, deshacer() devuelve true y db.pesos().volcar() es igual que antes */ }
@Test fun deshacerNoPisaUnDiaOcupadoDeNuevo() = runTest { val a = nuevo(d(15), 78_400); val u = repo.borrar(a); val b = nuevo(d(15), 78_100); assertFalse(deshacer.deshacer(u)); assertEquals(b, repo.enFecha(d(15))!!.id) }
@Test fun recuperarSobreDiaOcupado() = runTest { val a = nuevo(d(15), 78_400); repo.borrar(a); val b = nuevo(d(15), 78_100); assertEquals(DiaOcupado(listOf(b)), papelera.recuperar(a)); papelera.recuperar(a, sustituir = true); assertEquals(a, repo.enFecha(d(15))!!.id); assertNotNull(db.pesos().obtener(b)!!.deletedAt) }
@Test fun purgaA30Dias() = runTest { /* borrado hace 30 días y 1 ms: desaparece con sus cambios; hace 29 días: sigue, con diasRestantes = 1 */ }
```

Los dos cuerpos con comentario se escriben con las aserciones que el comentario enumera.

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*PesosRepoTest" --tests "*PapeleraRepoTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar. Todo en `withTransaction`. `deshacer` comprueba antes que ningún registro ajeno ocupe las fechas; después quita las claves activas de los afectados, elimina los creados y reescribe las filas originales. Campos anotados: `creado`, `valor`, `fecha`, `hora`, `notas`, `borrado` y `recuperado`; `valor` se anota en gramos o décimas de mm para poder mostrarlo en cualquier unidad.
- [ ] **Paso 4:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 5:** `git commit -m "Peso: guardar, sustituir, deshacer y papelera"`

---

### Tarea 5: Medidas y tipos de medida

**Archivos:**
- Crear: `P/data/repo/MedidasRepo.kt`
- Modificar: `P/data/repo/PapeleraRepo.kt` y `P/data/repo/DeshacerRepo.kt` para medidas
- Prueba: `T/data/MedidasRepoTest.kt`

**Interfaces — produce:**

```kotlin
sealed interface ResultadoTipo { data class Hecho(val id: String) : ResultadoTipo; data object NombreRepetido : ResultadoTipo; data object NombreVacio : ResultadoTipo }
class MedidasRepo(db: KiloTrazoDb, reloj: Reloj, aviso: AvisoCambios) {
    suspend fun prepararTipos()                            // crea los cinco iniciales solo si la tabla está vacía
    fun tipos(): Flow<List<TipoMedidaEntity>>
    suspend fun crearTipo(nombre: String): ResultadoTipo
    suspend fun renombrarTipo(id: String, nombre: String): ResultadoTipo
    suspend fun mostrarTipo(id: String, visible: Boolean)
    suspend fun ordenarTipos(ids: List<String>)
    suspend fun borrarTipo(id: String): Boolean            // false si tiene registros (también en la papelera) o es predefinido
    fun medidas(): Flow<List<MedidaEntity>>
    suspend fun enFecha(f: LocalDate): List<MedidaEntity>
    /** valores: tipoId → décimas de mm. editando: ids que el formulario ya mostraba. */
    suspend fun guardar(fecha: LocalDate, hora: LocalTime?, valores: Map<String, Int>, notas: String, editando: Set<String> = emptySet(), sustituir: Boolean = false): ResultadoGuardar
    suspend fun editar(id: String, fecha: LocalDate, hora: LocalTime?, decimasMm: Int, notas: String, sustituir: Boolean = false): ResultadoGuardar
    suspend fun borrar(id: String): Deshacer
}
```

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun tiposIniciales() = runTest { repo.prepararTipos(); repo.prepararTipos(); assertEquals(listOf("Cintura", "Pecho", "Cadera", "Brazo", "Muslo"), repo.tipos().first().map { it.nombre }) }
@Test fun nombreRepetidoSinTildes() = runTest { repo.crearTipo("Gemelo"); assertEquals(NombreRepetido, repo.crearTipo("  GEMÉLO ")); assertEquals(NombreVacio, repo.crearTipo("  ")) }
@Test fun guardaVariasDeUnaVez() = runTest { val r = repo.guardar(d(15), null, mapOf("cintura" to 8_400, "pecho" to 10_150), "") as Guardado; assertEquals(2, r.ids.size) }
@Test fun unaOcupadaNoGuardaNinguna() = runTest { val a = una("cintura", d(15), 8_400); assertEquals(DiaOcupado(listOf(a)), repo.guardar(d(15), null, mapOf("cintura" to 8_300, "pecho" to 10_150), "")); assertEquals(1, repo.medidas().first().size) }
@Test fun lasQueYaMostrabaSeEditan() = runTest { val a = una("cintura", d(15), 8_400); repo.guardar(d(15), null, mapOf("cintura" to 8_300), "", editando = setOf(a)); assertEquals(8_300, db.medidas().obtener(a)!!.decimasMm) }
@Test fun tipoConHistorialNoSeBorraPeroSeOculta() = runTest { val t = (repo.crearTipo("Gemelo") as Hecho).id; val m = una(t, d(15), 3_700); repo.borrar(m); assertFalse(repo.borrarTipo(t)); repo.mostrarTipo(t, false); assertFalse(repo.tipos().first().single { it.id == t }.visible) }
@Test fun ocultarNoQuitaRegistros() = runTest { una("cintura", d(15), 8_400); repo.mostrarTipo("cintura", false); assertEquals(1, repo.medidas().first().size) }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*MedidasRepoTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar. Identificadores fijos: `cintura`, `pecho`, `cadera`, `brazo`, `muslo`; los propios usan UUID. La unicidad del nombre se comprueba con `claveTexto`.
- [ ] **Paso 4:** ejecutar el mismo comando y también `--tests "*PapeleraRepoTest"`. Esperado: PASS.
- [ ] **Paso 5:** `git commit -m "Medidas corporales y tipos propios"`

---

### Tarea 6: Los tres iconos

**Archivos:**
- Crear en `res/drawable`: `ic_app_fondo.xml` y, para cada uno de `bascula`, `silueta` y `cinta`, `ic_app_<nombre>.xml` e `ic_app_<nombre>_mono.xml`
- Crear en `res/mipmap-anydpi-v26`: `ic_kilotrazo_bascula.xml`, `ic_kilotrazo_silueta.xml`, `ic_kilotrazo_cinta.xml`
- Copiar: `P/data/icono/IconoApp.kt`, `P/ui/comun/ImagenLogo.kt`
- Modificar: `AndroidManifest.xml` (tres `activity-alias`), `res/values/themes.xml`, `P/KiloTrazoApp.kt`
- Prueba: `T/ui/IconosTest.kt`

**Interfaces — produce:**
- `object IconoApp { fun alias(l: Logo): String; fun aplicarSiCambia(context: Context, l: Logo): Boolean }`, con alias `…kilotrazo.Lanzador_BASCULA`, `Lanzador_SILUETA` y `Lanzador_CINTA`. Estos nombres no se cambian nunca: el acceso directo de la pantalla de inicio depende de ellos.
- `@Composable fun ImagenLogo(logo: Logo, modifier: Modifier = Modifier, descripcion: String? = null)`
- `fun recursoIcono(logo: Logo): Pair<Int, Int>` (fondo, figura)

- [ ] **Paso 1: escribir las pruebas** (con `@GraphicsMode(GraphicsMode.Mode.NATIVE)`)

```kotlin
@Test fun laFiguraCabeEnElRecorteRedondo() { Logo.entries.forEach { l -> val b = dibujar(recursoIcono(l).second, 432); assertTrue(l.name, radioMaximoOpaco(b) <= 132f) } } // 33 dp de 54
@Test fun soloUnAliasActivo() { IconoApp.aplicarSiCambia(ctx, Logo.CINTA); assertEquals(listOf(IconoApp.alias(Logo.CINTA)), aliasActivos()); assertFalse(IconoApp.aplicarSiCambia(ctx, Logo.CINTA)) }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*IconosTest"`. Esperado: no compila.
- [ ] **Paso 3:** redibujar como vectores de 108×108 a partir de `docs/identidad/*.jpg`. El cuadrado azul de 818 px equivale a los 72 dp visibles y la figura se reduce al 90 %.
  - Fondo: degradado diagonal de `#283267` a `#181B3A`.
  - Línea: degradado de `#FD6365` (abajo) a `#FF9C6B` (arriba), con borde azul marino donde cruza la figura.
  - Figuras: `#E9F2F9`.
  - Silueta: sin la media luna del cuello. Cinta: cinco marcas gruesas y sin el brillo de la punta.
  - Monocroma: figura y línea en blanco, separadas por un hueco transparente.
- [ ] **Paso 4:** activar BASCULA por defecto en el manifiesto y en la pantalla de arranque. `KiloTrazoApp` aplica el icono elegido al pasar a segundo plano, como `SyceeApp`.
- [ ] **Paso 5:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 6:** generar una imagen con los tres iconos a 48, 72 y 192 px en recorte redondo, junto a los originales, y enseñársela al propietario antes de seguir.
- [ ] **Paso 7:** `git commit -m "Iconos: Báscula, Silueta y Cinta métrica"`

---

### Tarea 7: Inicio y apuntar el peso

**Archivos:**
- Copiar: `P/ui/comun/{Componentes,Dialogo,Paneles,Fechas,Hecho,BotonOjo,Iconos}.kt`, `P/ui/nav/Compartido.kt`; de `S/ui/formulario/Campos.kt`, `CampoImporteGrande`, `TecladoImporte`, `SelectorFecha` y `DialogoNombre` a `P/ui/formulario/Campos.kt`
- Crear: `P/ui/nav/Rutas.kt`, `P/ui/nav/AppKiloTrazo.kt`, `P/MainViewModel.kt`, `P/ui/comun/TextosRegistro.kt`, `P/ui/inicio/{InicioViewModel,InicioScreen}.kt`, `P/ui/formulario/{FormularioPesoViewModel,FormularioPesoScreen}.kt`
- Prueba: `T/ui/FormularioPesoTest.kt`, `T/ui/InicioTest.kt`

**Interfaces — consume:** `PesosRepo`, `MedidasRepo`, `DeshacerRepo`, `PapeleraRepo`, `AjustesRepo`. **Produce:**
- `CampoValorGrande`, `TecladoValor` (nombres nuevos de `CampoImporteGrande` y `TecladoImporte`; las teclas `+` y `−` hacen `ajustarDecima`)
- `Rutas`: `INICIO`, `HISTORIAL`, `peso(id: String? = null, fecha: LocalDate? = null)`, `medidas(fecha: LocalDate? = null)`, `medida(id: String)`, `detalle(id: String)`, `AJUSTES`, `APARIENCIA`, `SEGURIDAD`, `TIPOS`, `DATOS`, `PAPELERA`, `ACERCA`
- `fun textoVariacion(diferencia: String, anterior: LocalDate, hoy: LocalDate): String`
- `data class EstadoFormPeso(val id: String?, val texto: String, val esSugerencia: Boolean, val fecha: LocalDate, val hora: LocalTime?, val notas: String, val error: String?, val aviso: AvisoForm?, val guardando: Boolean)`; `sealed interface AvisoForm { data class CambioRaro(val cercano: PesoEntity) : AvisoForm; data class Ocupado(val existente: PesoEntity) : AvisoForm }`
- `FormularioPesoViewModel`: `estado: StateFlow<EstadoFormPeso>`, `teclear(tecla: String)`, `fecha(f)`, `hora(h)`, `notas(s)`, `guardar(confirmado: Boolean = false, sustituir: Boolean = false)`, `hecho: Flow<Deshacer>`
- `MainViewModel.ofrecerDeshacer(snackbar: SnackbarHostState, texto: String, d: Deshacer)`

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun parteDelUltimoValorYLaPrimeraCifraLoSustituye() { conPeso(d(14), 78_700); val vm = form(); assertEquals("78,7", vm.texto()); vm.teclear("7"); assertEquals("7", vm.texto()) }
@Test fun masYMenosAjustanLaSugerencia() { conPeso(d(14), 78_700); val vm = form(); vm.teclear("−"); assertEquals("78,6", vm.texto()) }
@Test fun siHoyYaTienePesoLoEdita() { val a = conPeso(d(15), 78_400); assertEquals(a, form().estado.value.id) }
@Test fun aMedianocheGuardaLaFechaQueSeVe() { val vm = form(); escribir(vm, "78,4"); reloj.fecha = d(16); vm.guardar(); assertNotNull(enFecha(d(15))); assertNull(enFecha(d(16))) }
@Test fun dobleToqueGuardaUno() { val vm = form(); escribir(vm, "78,4"); vm.guardar(); vm.guardar(); assertEquals(1, db.pesos().volcar().size) }
@Test fun loEscritoSobreviveAlCierre() { val s = SavedStateHandle(); escribir(form(s), "78,4"); assertEquals("78,4", form(s).texto()) }
@Test fun unCambioRaroPreguntaYConfirmadoGuarda() { conPeso(d(14), 80_000); val vm = form(); escribir(vm, "8,05"); vm.guardar(); assertTrue(vm.estado.value.aviso is CambioRaro); assertEquals(1, cuantos()); vm.guardar(confirmado = true); assertEquals(2, cuantos()) }
@Test fun alElegirOtroDiaLaHoraQuedaVacia() { val vm = form(); vm.fecha(d(10)); assertNull(vm.estado.value.hora) }
@Test fun inicioMuestraVariacionConSuFecha() { conPeso(d(12), 78_700); conPeso(d(15), 78_400); assertEquals("−0,3 kg desde el martes", inicio().variacion) } // 12-03-2030 es martes
@Test fun textosDeVariacion() { assertEquals("0,0 kg desde ayer", textoVariacion("0,0 kg", d(14), d(15))); assertEquals("−1,0 kg desde el 1 mar 2030", textoVariacion("−1,0 kg", d(1), d(15))) }
@Test fun inicioVacio() { assertNull(inicio().ultimo); assertEquals("Apuntar el peso de hoy", inicio().textoBoton) }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*FormularioPesoTest" --tests "*InicioTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar los `ViewModel`. Con un día de la semana solo hasta 6 días atrás. `EstadoFormPeso` se guarda en `SavedStateHandle`. Si el día elegido está ocupado por otro registro, el aviso ofrece «Abrir el existente», «Sustituir» y «Cancelar».
- [ ] **Paso 4:** implementar las pantallas.
  - Inicio: último peso grande y animado, fecha, hora y variación en color neutro; botón de hoy («Apuntar…» o «Editar el peso de hoy»); cinco últimas mediciones; última medida de cada tipo visible. Sin datos: `EstadoVacio` «Apunta tu primer peso».
  - Navegación: Inicio e Historial, barra lateral desde 600 dp, y botón + con «Peso» y «Medidas».
  - Con `modoDiscreto`, los valores se muestran como `••`.
- [ ] **Paso 5:** `MainViewModel` ejecuta al abrir `prepararTipos()` y, una vez al día, `purgar()`.
- [ ] **Paso 6:** ejecutar el mismo comando y `./gradlew assembleDebug`. Esperado: PASS y `BUILD SUCCESSFUL`.
- [ ] **Paso 7:** `git commit -m "Inicio y registro del peso"`

---

### Tarea 8: Apuntar medidas y gestionar tipos

**Archivos:**
- Crear: `P/ui/formulario/{FormularioMedidasViewModel,FormularioMedidasScreen}.kt`, `P/ui/ajustes/TiposMedidaScreen.kt`, `P/ui/ajustes/TiposMedidaViewModel.kt`
- Prueba: `T/ui/FormularioMedidasTest.kt`

**Interfaces — consume:** `MedidasRepo`, `TecladoValor`. **Produce:**
- `data class CampoMedida(val tipoId: String, val nombre: String, val texto: String, val anterior: String?, val error: String?)`
- `FormularioMedidasViewModel`: `campos: StateFlow<List<CampoMedida>>`, `fecha: StateFlow<LocalDate>`, `escribir(tipoId: String, texto: String)`, `cambiarFecha(f: LocalDate)`, `guardar(sustituir: Boolean = false)`, `ocupadas: StateFlow<List<String>>` (nombres)

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun soloSalenLasVisiblesEnSuOrden() { ocultar("pecho"); assertEquals(listOf("Cintura", "Cadera", "Brazo", "Muslo"), vm().campos.value.map { it.nombre }) }
@Test fun guardaSoloLasRellenas() { val v = vm(); v.escribir("cintura", "84"); v.guardar(); assertEquals(listOf("cintura"), db.medidas().volcar().map { it.tipoId }) }
@Test fun muestraElValorAnteriorSinRellenarlo() { conMedida("cintura", d(10), 8_450); val c = vm().campos.value.first(); assertEquals("", c.texto); assertEquals("84,5 cm", c.anterior) }
@Test fun lasDeHoySeCarganParaEditar() { conMedida("cintura", d(15), 8_450); val v = vm(); assertEquals("84,5", v.campos.value.first().texto); v.escribir("cintura", "84"); v.guardar(); assertEquals(1, db.medidas().volcar().size) }
@Test fun unErrorNoGuardaNada() { val v = vm(); v.escribir("cintura", "84"); v.escribir("pecho", "999"); v.guardar(); assertEquals(0, db.medidas().volcar().size); assertNotNull(v.campos.value.first { it.tipoId == "pecho" }.error) }
@Test fun cambiarADiaOcupadoConservaLoEscritoYAvisa() { conMedida("cintura", d(10), 8_450); val v = vm(); v.escribir("cintura", "84"); v.cambiarFecha(d(10)); assertEquals("84", v.campos.value.first().texto); v.guardar(); assertEquals(listOf("Cintura"), v.ocupadas.value) }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*FormularioMedidasTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar. Vaciar un campo ya guardado no lo borra: el campo recupera su valor y una nota indica que se borra desde el historial. «Guardar» se desactiva si no hay ninguna medida rellena.
- [ ] **Paso 4:** pantalla de tipos: arrastrar para ordenar, interruptor de visible, renombrar, crear y borrar. Si `borrarTipo` devuelve `false`, mostrar «Tiene registros. Puedes ocultarla».
- [ ] **Paso 5:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 6:** `git commit -m "Registro de medidas y gestión de tipos"`

---

### Tarea 9: Historial, detalle y papelera

**Archivos:**
- Crear: `P/domain/registro/Historial.kt`, `P/ui/historial/{HistorialViewModel,HistorialScreen,DetalleScreen}.kt`, `P/ui/papelera/PapeleraScreen.kt`
- Prueba: `T/domain/HistorialTest.kt`, `T/ui/HistorialViewModelTest.kt`

**Interfaces — produce:**

```kotlin
data class FilaHistorial(val id: String, val tipoId: String?, val nombre: String, val fecha: LocalDate, val hora: LocalTime?, val valor: Int, val diferencia: Int?, val notas: String) // tipoId null = peso
data class FiltroHistorial(val texto: String = "", val desde: LocalDate? = null, val hasta: LocalDate? = null, val tipos: Set<String?> = emptySet(), val ascendente: Boolean = false) // vacío = todos
data class GrupoMes(val mes: YearMonth, val filas: List<FilaHistorial>)
fun construirHistorial(pesos: List<PesoEntity>, medidas: List<MedidaEntity>, tipos: List<TipoMedidaEntity>): List<FilaHistorial>
fun filtrarHistorial(filas: List<FilaHistorial>, f: FiltroHistorial): List<GrupoMes>
```

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun laDiferenciaEsConElAnteriorDelMismoTipo() { /* pesos 78_700 (d12) y 78_400 (d15), cintura 8_450 (d13): diferencias −300 para d15 y null para d12 y d13 */ }
@Test fun filtrarNoCambiaLasDiferencias() { /* con desde = d15, la fila de d15 conserva −300 */ }
@Test fun buscaEnNotasNombreYFecha() { listOf("viaje", "CINTURA", "marzo de 2030", "15/03/2030", "15/3").forEach { assertTrue(it, filtrarHistorial(filas, FiltroHistorial(texto = it)).isNotEmpty()) } }
@Test fun buscaSinTildes() { /* nota "Después del médico" se encuentra con "medico" */ }
@Test fun ordenAscendente() { /* meses y filas en orden ascendente; por defecto, descendente */ }
@Test fun fechasLimiteIncluidas() { /* desde = hasta = d15 devuelve solo d15 */ }
@Test fun losTiposOcultosSiguenEnElHistorial() { /* cintura con visible = false: la fila aparece con su nombre */ }
@Test fun borrarYDeshacerDevuelveLaFila() = runBlocking { /* borrar → no está; deshacer → la lista es igual que al principio */ }
```

Cada cuerpo comentado se escribe con los datos y el resultado que indica su comentario.

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*HistorialTest" --tests "*HistorialViewModelTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar `domain`. Los cálculos de listas van en `Dispatchers.Default`.
- [ ] **Paso 4:** pantallas. Historial con buscador, chips de tipo, rango de fechas y orden; deslizar para borrar con «Deshacer». El detalle muestra valor, fecha, hora, notas y cambios («Peso: 78,4 kg → 78,1 kg»), con «Editar» y «Borrar». Editar una medida abre un formulario de un solo campo con `MedidasRepo.editar`.
- [ ] **Paso 5:** papelera adaptada de Sycee: días restantes, recuperar (con la pregunta de sustituir si el día está ocupado), eliminar y vaciar con confirmación.
- [ ] **Paso 6:** si `deshacer` devuelve `false`, mostrar «No se ha podido deshacer: ese día ya tiene otro registro».
- [ ] **Paso 7:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 8:** `git commit -m "Historial, detalle y papelera"`

---

### Tarea 10: Copia y restauración

**Archivos:**
- Copiar: `P/data/copia/CifradoCopia.kt` (cabecera única `KILOTRAZO-CIFRADA-1\n`), `P/data/copia/CopiaPrevia.kt`
- Crear: `P/data/copia/CopiaLocal.kt`, `P/ui/ajustes/{DatosScreen,DatosViewModel}.kt`
- Modificar: `P/ui/inicio/InicioViewModel.kt` y `InicioScreen.kt` (tarjeta de copia)
- Prueba: `T/data/CopiaLocalTest.kt`, `T/data/CifradoCopiaTest.kt`

**Interfaces — produce:**
- `@Serializable data class Copia(val formato: String = "kilotrazo", val version: Int = 1, val creada: Long, val pesos: List<PesoDto>, val medidas: List<MedidaDto>, val tipos: List<TipoDto>, val cambios: List<CambioDto>, val ajustes: AjustesDto)`; los DTO llevan todos los campos de su entidad salvo `fechaActiva` y `claveActiva`, que se recalculan
- `AjustesDto`: tema, color, icono, letra, tamaño, tarjetas, tinte, compacto, vibración y unidades. **No** incluye bloqueo ni privacidad.
- `class CopiaInvalida(motivo: String)`, `class CopiaCifrada`
- `CopiaLocal`: `suspend fun exportar(ahora: Long, contrasena: String? = null): ByteArray`, `fun leer(bytes: ByteArray, contrasena: String? = null): Copia`, `suspend fun restaurar(c: Copia)`
- `fun convieneCopia(ultimaCopia: LocalDate?, primerRegistro: LocalDate?, hoy: LocalDate): Boolean`

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun idaYVueltaConservaTodo() = runTest { /* pesos, medidas, tipo propio oculto, papelera, cambios y ajustes: exportar, vaciar, restaurar → volcados idénticos */ }
@Test fun conContrasena() = runTest { val b = copia.exportar(1, "clave"); assertThrows(CopiaCifrada::class.java) { copia.leer(b) }; assertThrows(CopiaInvalida::class.java) { copia.leer(b, "otra") }; assertEquals(1, copia.leer(b, "clave").pesos.size) }
@Test fun rechazaLoQueNoVale() { /* vacío, texto suelto, gzip cortado, formato "sycee", version 2: CopiaInvalida */ }
@Test fun rechazaDatosIncoherentes() { /* dos pesos activos el mismo día, peso de 900 kg, medida con tipoId inexistente: CopiaInvalida */ }
@Test fun unaCopiaMalaNoTocaNada() = runTest { /* restaurar una copia inválida falla y los volcados siguen iguales */ }
@Test fun avisaAlMes() { assertFalse(convieneCopia(null, null, d(15))); assertFalse(convieneCopia(null, d(1), d(15))); assertTrue(convieneCopia(null, d(1).minusDays(16), d(15))); assertTrue(convieneCopia(d(15).minusDays(30), d(1).minusDays(90), d(15))); assertFalse(convieneCopia(d(15).minusDays(29), d(1).minusDays(90), d(15))) }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*Copia*"`. Esperado: no compila.
- [ ] **Paso 3:** implementar. `exportar` vuelve a leer los bytes generados y comprueba que son iguales a lo guardado; si no, lanza `CopiaInvalida("La copia no se ha creado bien. Inténtalo de nuevo.")`. `leer` valida límites, unicidad y tipos antes de devolver nada. `restaurar` va en una sola transacción.
- [ ] **Paso 4:** pantalla «Copias»: guardar en archivo (`KiloTrazo_copia_AAAA-MM-DD_HH-mm.kilotrazo`, contraseña opcional escrita dos veces y aviso de que no se puede recuperar) y restaurar. Antes de restaurar se muestran la fecha de la copia y cuántos registros tiene, y se guarda una copia previa en el móvil (se conservan tres).
- [ ] **Paso 5:** la tarjeta de Inicio dice «Hace un mes o más que no guardas una copia» y abre esa pantalla.
- [ ] **Paso 6:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 7:** `git commit -m "Copias de seguridad en archivo"`

---

### Tarea 11: Ajustes, apariencia y bloqueo

**Archivos:**
- Copiar: `P/ui/bloqueo/Bloqueo.kt`, `P/ui/ajustes/{AjustesComun,AparienciaScreen,ColorPersonalizado}.kt`; `SeguridadScreen` de `S/ui/ajustes/AvisosYSeguridad.kt` a `P/ui/ajustes/SeguridadScreen.kt`
- Crear: `P/ui/ajustes/{AjustesScreen,AjustesViewModel}.kt`, `P/ui/nav/Bienvenida.kt`
- Modificar: `P/MainActivity.kt`, `P/KiloTrazoApp.kt`
- Prueba: `T/ui/AjustesTest.kt`, `T/ui/CerrojoTest.kt`

**Interfaces — consume:** `AjustesRepo`, `IconoApp`, `ImagenLogo`. **Produce:** `Bloqueo`, `Cerrojo` y `PantallaBloqueo(logo: Logo)`, con los contratos de Sycee.

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun bloqueaSegunElTiempoFuera() { assertFalse(Cerrojo.debeBloquear(0, 99_999, 0)); assertTrue(Cerrojo.debeBloquear(1_000, 61_000, 60_000)); assertFalse(Cerrojo.debeBloquear(1_000, 60_999, 60_000)) }
@Test fun cambiarUnidadSoloCambiaLoMostrado() { conPeso(d(15), 78_400); vm.unidadPeso(UnidadPeso.LB); assertEquals("172,84 lb", inicio().ultimo); assertEquals(78_400, db.pesos().volcar().single().gramos) }
@Test fun lasTresOpcionesDeIcono() { /* AparienciaScreen muestra «Báscula», «Silueta» y «Cinta métrica»; tocar «Silueta» guarda Logo.SILUETA */ }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*AjustesTest" --tests "*CerrojoTest"`. Esperado: no compila.
- [ ] **Paso 3:** implementar. Ajustes, por este orden: Apariencia, Medidas y unidades, Copias, Papelera, Seguridad, Acerca de. En Apariencia se quitan la selección de color del icono y las tarjetas de Inicio (llegan en la 1.0).
- [ ] **Paso 4:** `MainActivity` integra el bloqueo, `FLAG_SECURE` y el modo discreto como en Sycee. No se puede activar el bloqueo si el móvil no tiene huella, cara ni PIN: se explica en la propia opción.
- [ ] **Paso 5:** bienvenida de dos pantallas: qué hace la app y dónde están tus datos; elegir kg o lb y cm o in. Se puede restaurar una copia desde ahí.
- [ ] **Paso 6:** ejecutar el mismo comando. Esperado: PASS.
- [ ] **Paso 7:** `git commit -m "Ajustes, apariencia, bloqueo y bienvenida"`

---

### Tarea 12: Actualizador, publicación y revisión final

**Archivos:**
- Copiar: `P/data/actualizar/{Actualizador,Instalador,TrabajoActualizaciones}.kt`, `P/di/RedModule.kt`, `P/ui/ajustes/ActualizarViewModel.kt`, `.github/workflows/release.yml`; `AcercaScreen` a `P/ui/ajustes/AcercaScreen.kt`
- Crear: `docs/privacidad.md`, `docs/firma.md`
- Modificar: `README.md`, `CHANGELOG.md`, `AndroidManifest.xml` (receptor de instalación)
- Prueba: `T/data/ActualizadorTest.kt` (copiada), `T/ui/RecorridoTest.kt`

**Interfaces — produce:** los contratos de `Actualizador` e `Instalador` de Sycee, con repositorio `alexcorrea2001-Lemon/KiloTrazo` y archivos `kilotrazo-vX.Y.Z.apk` y `.sha256`.

- [ ] **Paso 1: escribir las pruebas**

```kotlin
@Test fun buscaElInstaladorDeKiloTrazo() { /* MockWebServer: una versión con sycee-v0.2.0.apk no vale; con kilotrazo-v0.2.0.apk y su .sha256 → Disponible */ }
@Test fun huellaDistintaNoSeInstalaYSeBorra() { /* descargar() falla con DescargaInvalida y la carpeta queda vacía */ }
@Test fun recorridoCompleto() { /* Compose: apuntar 78,4 → aparece en Inicio y en Historial → borrar → Deshacer → sigue ahí */ }
```

- [ ] **Paso 2:** ejecutar `./gradlew testDebugUnitTest --tests "*ActualizadorTest" --tests "*RecorridoTest"`. Esperado: FAIL.
- [ ] **Paso 3:** adaptar los archivos. Antes de instalar se guarda una copia previa en el móvil. Acerca de muestra versión, novedades, buscar actualizaciones, privacidad y licencia con la mención a Sycee.
- [ ] **Paso 4:** en `release.yml`, usar las variables `KILOTRAZO_*`. Si falta `KEYSTORE_BASE64`, terminar bien con el aviso «Falta la firma: no se publica», para que `main` no aparezca en rojo antes de tener la clave.
- [ ] **Paso 5:** `docs/firma.md` explica cómo crear la clave en el ordenador del propietario, qué cuatro secretos rellenar y que debe guardar una copia. Nunca se genera la clave en el repositorio ni en CI.
- [ ] **Paso 6:** ejecutar `./gradlew lintDebug testDebugUnitTest assembleDebug assembleRelease`. Esperado: `BUILD SUCCESSFUL` y APK release de menos de 10 MB.
- [ ] **Paso 7:** buscar restos: `grep -rniE "sycee|euro|gasto|ingreso|tienda|sueldo" app/src/main`. Esperado: solo la mención de licencia en Acerca de.
- [ ] **Paso 8:** `git commit -m "Actualizador, privacidad y publicación de la 0.1.0"` y abrir la pull request de `version-0.1` a `main`.
- [ ] **Paso 9: prueba en el móvil del propietario** con el APK de depuración, antes de unir la rama: apuntar y editar el peso; girar la pantalla a medio escribir; bloqueo con huella; los tres iconos; temas claro, oscuro y AMOLED; texto muy grande; TalkBack en Inicio y en el formulario; guardar una copia, desinstalar, instalar y restaurar.
