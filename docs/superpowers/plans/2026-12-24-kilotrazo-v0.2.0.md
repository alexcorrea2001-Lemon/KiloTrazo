# KiloTrazo v0.2.0 — Plan de implementación

> **Para agentes:** SUB-SKILL REQUERIDA: superpowers:executing-plans (ejecución en esta sesión, con un revisor independiente al final). Los pasos usan casillas (`- [ ]`).

**Objetivo:** ver la evolución del peso y las medidas: resumen y gráfica en Inicio, calendario y estadísticas.

**Arquitectura:** los cálculos son funciones puras en `domain/calculo`, probadas sin Android. Las pantallas nuevas leen los flujos que ya existen (`PesosRepo.pesos()`, `MedidasRepo.medidas()` y `tipos()`). La base de datos no cambia: sigue en la versión 1.

**Stack:** el de la 0.1.0, sin bibliotecas nuevas. Las gráficas se dibujan con `Canvas` de Compose.

**Especificación:** https://claude.ai/artifact/S5Uqmwnnm9ctmj1zceR8np, apartados «Pantallas» y «Cálculos». Reglas del proyecto en `CLAUDE.md`.

**Fuera de esta entrega:** Google Drive (0.3); PDF, Excel y CSV (0.4); ordenar y ocultar las tarjetas de Inicio (1.0).

Rutas abreviadas: `P/` = `app/src/main/java/io/github/alexcorrea2001lemon/kilotrazo/` y `T/` = `app/src/test/java/io/github/alexcorrea2001lemon/kilotrazo/`.

## Restricciones globales

- **Versión:** `versionName "0.2.0"`, `versionCode 200`.
- **Valores:** `Int` en gramos o décimas de milímetro. Las medias se guardan como suma y cantidad, nunca como `Double` ni `Float`. Solo el dibujo de la gráfica usa `Float`.
- **Semanas:** de lunes a domingo.
- **Días vacíos:** nunca se inventa un valor. Un periodo sin registros se muestra como «Sin registros».
- **Redondeo:** las diferencias se calculan sin redondear y se redondean al mostrarlas. Las medias se muestran con un decimal.
- **Tono neutro:** mismo color al subir y al bajar. Se dice «mínimo» y «máximo», nunca «mejor» ni «peor».
- **Valores ocultos:** también se ocultan el eje, los puntos tocados y lo que lee TalkBack.
- **Todo cálculo** sobre listas va en `Dispatchers.Default`. APK de menos de 10 MB.

## Atención en la revisión

1. **Cambio de año:** la semana del lunes 31 de diciembre es una sola, aunque sus días sean de dos años (tarea 1).
2. **Un solo registro o valores todos iguales:** la gráfica dibuja un punto o una línea recta, sin fallar (tareas 2 y 3).
3. **Muchos años de datos:** 3.650 registros se calculan sin que la pantalla se congele (tarea 1).
4. **Elegir un tipo de medida y borrarlo o quedarse sin registros:** la pantalla vuelve a Peso (tarea 5).
5. **Medianoche con la app abierta:** al volver, «hoy», «hasta hoy» y el calendario son los del día nuevo (tareas 4, 5 y 6).

---

### Tarea 1: Medias, periodos y comparaciones

**Archivos:** crear `P/domain/calculo/{Serie,Periodo,Resumen}.kt`. Pruebas: `T/domain/{SerieTest,PeriodoTest,ResumenTest}.kt`.

**Interfaces — produce:**

```kotlin
data class Punto(val fecha: LocalDate, val valor: Int)
data class Media(val suma: Long, val n: Int) { val valor: Int }            // redondeo al más cercano; mitades hacia fuera
fun media(puntos: List<Punto>): Media?                                     // null si está vacía
fun diferencia(a: Media, b: Media): Int                                    // a − b, sin redondear antes
enum class Agrupacion { DIA, SEMANA, MES, ANIO }
data class Tramo(val desde: LocalDate, val hasta: LocalDate, val valor: Int, val n: Int)
fun agrupar(puntos: List<Punto>, por: Agrupacion): List<Tramo>             // en orden; los tramos vacíos no aparecen
fun lunesDe(f: LocalDate): LocalDate

sealed interface Periodo {
    data class Semana(val lunes: LocalDate) : Periodo
    data class Mes(val mes: YearMonth) : Periodo
    data class Anio(val anio: Int) : Periodo
    data object Todo : Periodo
    data class Fechas(val desde: LocalDate, val hasta: LocalDate) : Periodo
}
fun Periodo.rango(primero: LocalDate, hoy: LocalDate): ClosedRange<LocalDate>
fun Periodo.anterior(): Periodo?                                           // null en Todo; en Fechas, el mismo número de días justo antes
fun Periodo.siguiente(hoy: LocalDate): Periodo?                            // null si empezaría después de hoy
fun Periodo.enCurso(hoy: LocalDate): Boolean                               // Semana, Mes y Anio que contienen hoy
fun agrupacionPara(r: ClosedRange<LocalDate>): Agrupacion                  // hasta 92 días DIA; hasta 731 SEMANA; más MES

data class ResumenPeriodo(val media: Media, val minimo: Punto, val maximo: Punto, val cambio: Int?, val n: Int) // cambio: último − primero; null con uno solo
fun resumir(puntos: List<Punto>, r: ClosedRange<LocalDate>): ResumenPeriodo?
data class DesdeInicio(val primero: Punto, val ultimo: Punto, val diferencia: Int, val porMil: Int)
fun desdeInicio(puntos: List<Punto>): DesdeInicio?                         // null con menos de dos
fun respectoAyer(puntos: List<Punto>, hoy: LocalDate): Int?                // solo si hay registro los dos días
```

- [ ] **Paso 1: pruebas** (`d(n)` = día n de marzo de 2030; hoy es viernes 15)

```kotlin
private val p = listOf(Punto(d(15), 78_400), Punto(d(4), 79_000), Punto(d(12), 78_700), Punto(d(6), 78_800)) // desordenados a propósito
@Test fun semanas() = assertEquals(listOf(Tramo(d(4), d(10), 78_900, 2), Tramo(d(11), d(17), 78_550, 2)), agrupar(p, SEMANA))
@Test fun laSemanaQueCruzaElAnioEsUnaSola() = assertEquals(1, agrupar(listOf(Punto(LocalDate.of(2029, 12, 31), 79_000), Punto(LocalDate.of(2030, 1, 6), 78_000)), SEMANA).size)
@Test fun laDiferenciaNoArrastraRedondeos() { assertEquals(17, diferencia(Media(100, 3), Media(100, 6))); assertEquals(16, Media(100, 3).valor - Media(100, 6).valor) }
@Test fun semanaFrenteALaAnterior() = assertEquals(-350, diferencia(media(p.filter { it.fecha >= d(11) })!!, media(p.filter { it.fecha < d(11) })!!))
@Test fun desdeElInicio() = assertEquals(DesdeInicio(Punto(d(4), 79_000), Punto(d(15), 78_400), -600, -8), desdeInicio(p))
@Test fun siSeRepiteElMinimoSeDiceElMasReciente() = assertEquals(d(9), resumir(listOf(Punto(d(5), 78_000), Punto(d(9), 78_000), Punto(d(7), 79_000)), d(1)..d(15))!!.minimo.fecha)
@Test fun respectoAyerNecesitaLosDosDias() { assertNull(respectoAyer(p, d(15))); assertEquals(-300, respectoAyer(p + Punto(d(14), 78_700), d(15))) }
@Test fun unoSolo() { val r = resumir(p.take(1), d(1)..d(31))!!; assertNull(r.cambio); assertEquals(1, r.n); assertNull(desdeInicio(p.take(1))) }
@Test fun vacio() { assertNull(resumir(p, d(20)..d(25))); assertNull(media(emptyList())); assertEquals(emptyList<Tramo>(), agrupar(emptyList(), MES)) }
@Test fun rangos() { assertEquals(d(11)..d(17), Semana(d(11)).rango(d(4), d(15))); assertEquals(d(4)..d(15), Todo.rango(d(4), d(15))) }
@Test fun anteriores() { assertEquals(Mes(YearMonth.of(2030, 2)), Mes(YearMonth.of(2030, 3)).anterior()); assertEquals(Fechas(d(3), d(7)), Fechas(d(8), d(12)).anterior()); assertNull(Todo.anterior()) }
@Test fun noSePasaDeHoy() { assertNull(Semana(d(11)).siguiente(d(15))); assertEquals(Semana(d(11)), Semana(d(4)).siguiente(d(15))); assertTrue(Mes(YearMonth.of(2030, 3)).enCurso(d(15))); assertFalse(Fechas(d(1), d(15)).enCurso(d(15))) }
@Test fun agrupacionSegunElTamano() { assertEquals(DIA, agrupacionPara(d(1)..d(1).plusDays(91))); assertEquals(SEMANA, agrupacionPara(d(1)..d(1).plusDays(92))); assertEquals(MES, agrupacionPara(d(1)..d(1).plusDays(731))) }
@Test(timeout = 1_000) fun diezAniosDeRegistros() { val l = (0L until 3_650).map { Punto(d(1).plusDays(it), 78_000 + (it % 50).toInt()) }; Agrupacion.entries.forEach { agrupar(l, it) }; resumir(l, l.first().fecha..l.last().fecha) }
```

- [ ] **Paso 2:** ejecutar y ver que no compilan.
- [ ] **Paso 3:** implementar. `diferencia` = (a.suma·b.n − b.suma·a.n) / (a.n·b.n), redondeada al final. Porcentaje en tanto por mil enteros.
- [ ] **Paso 4:** ejecutar. Esperado: PASS. **Paso 5:** `git commit -m "Medias, periodos y comparaciones"`

---

### Tarea 2: Eje de la gráfica y textos

**Archivos:** crear `P/domain/calculo/Eje.kt` y `P/domain/registro/TextosPeriodo.kt`; modificar `P/domain/medida/Valores.kt` y `P/ui/comun/Formato.kt`. Pruebas: `T/domain/EjeTest.kt`, `T/domain/TextosPeriodoTest.kt` y `ValoresTest.kt`.

**Interfaces — produce:**
- `fun centesimasPeso(gramos: Int, u: UnidadPeso): Long`, `fun centesimasLongitud(decimasMm: Int, u: UnidadLongitud): Long`, `fun textoCentesimas(c: Long): String` («78,5»)
- `fun eje(minimo: Long, maximo: Long, amplitudMinima: Long, tramos: Int = 4): List<Long>`: marcas en pasos de 1, 2 o 5 × 10ⁿ centésimas
- `formatearPeso` y `formatearLongitud` ganan `unDecimal: Boolean = false`; las diferencias también
- `Formato`: `fun media(tipoId: String, v: Int): String`, `fun porcentaje(porMil: Int): String`
- `fun textoPeriodo(p: Periodo, hoy: LocalDate): String`

- [ ] **Paso 1: pruebas**

```kotlin
@Test fun elEjeNoParteDeCero() = assertEquals(listOf(7750L, 7800, 7850, 7900, 7950, 8000), eje(7840, 7870, 200))
@Test fun valoresIgualesTienenEje() = assertEquals(listOf(7700L, 7750, 7800, 7850, 7900, 7950), eje(7840, 7840, 200))
@Test fun rangoAmplio() = assertEquals(listOf(6000L, 7000, 8000, 9000, 10000), eje(6500, 9120, 200))
@Test fun losDatosSiempreCaben() { for (a in 200L..50_000 step 137) for (b in longArrayOf(0, 3, 90, 2_000)) eje(a, a + b, 200).let { assertTrue(it.first() <= a && it.last() >= a + b && it.size in 3..8) } }
@Test fun mediasConUnDecimal() { assertEquals("78,6 kg", formatearPeso(78_550, KG, unDecimal = true)); assertEquals("78,55 kg", formatearPeso(78_550, KG)) }
@Test fun porcentaje() { assertEquals("−0,8 %", Formato().porcentaje(-8)); assertEquals("+3,2 %", Formato().porcentaje(32)); assertEquals("0,0 %", Formato().porcentaje(0)) }
@Test fun nombresDePeriodos() {
    assertEquals("Esta semana, hasta hoy", textoPeriodo(Semana(d(11)), d(15))); assertEquals("Del 4 al 10 de marzo", textoPeriodo(Semana(d(4)), d(15)))
    assertEquals("Marzo 2030, hasta hoy", textoPeriodo(Mes(YearMonth.of(2030, 3)), d(15))); assertEquals("2029", textoPeriodo(Anio(2029), d(15)))
    assertEquals("Del 31 dic 2029 al 6 ene 2030", textoPeriodo(Semana(LocalDate.of(2029, 12, 31)), d(15))); assertEquals("Todo", textoPeriodo(Todo, d(15)))
}
```

- [ ] **Paso 2:** ver que no compilan. **Paso 3:** implementar; si el rango es menor que `amplitudMinima`, se amplía a partes iguales por arriba y por abajo. La amplitud mínima es de 2 kg o 2 cm, expresada en la unidad elegida.
- [ ] **Paso 4:** ejecutar. Esperado: PASS. **Paso 5:** `git commit -m "Eje de las gráficas y nombres de los periodos"`

---

### Tarea 3: La gráfica

**Archivos:** crear `P/ui/graficos/{DatosGrafica,Grafica}.kt`. Pruebas: `T/ui/GraficaTest.kt`.

**Interfaces — produce:**

```kotlin
data class DatosGrafica(val tramos: List<Tramo>, val rango: ClosedRange<LocalDate>, val tipoId: String, val formato: Formato, val porDias: Boolean)
fun posicionX(f: LocalDate, r: ClosedRange<LocalDate>): Float              // 0..1 según la fecha, no según el orden
fun hayHueco(a: Tramo, b: Tramo): Boolean                                  // más de 14 días sin registros
fun tramoCercano(x: Float, d: DatosGrafica): Int?
fun descripcion(d: DatosGrafica): String
@Composable fun Grafica(d: DatosGrafica, modifier: Modifier = Modifier, alto: Dp = 200.dp, interactiva: Boolean = true)
```

- [ ] **Paso 1: pruebas**

```kotlin
@Test fun laPosicionDependeDeLaFecha() { assertEquals(0f, posicionX(d(1), d(1)..d(11))); assertEquals(0.5f, posicionX(d(6), d(1)..d(11))); assertEquals("un solo día, en el centro", 0.5f, posicionX(d(6), d(6)..d(6))) }
@Test fun masDeCatorceDiasEsUnHueco() { assertFalse(hayHueco(dia(1), dia(15))); assertTrue(hayHueco(dia(1), dia(16))) }
@Test fun seTocaElPuntoMasCercano() { assertEquals(1, tramoCercano(0.55f, datos(1 to 79_000, 6 to 78_800, 11 to 78_700))); assertNull(tramoCercano(0.5f, datos())) }
@Test fun talkBackCuentaLoImportante() = assertEquals("Gráfica con 3 registros, del 1 mar 2030 al 11 mar 2030. Primero 79,0 kg, último 78,7 kg, mínimo 78,7 kg, máximo 79,0 kg.", descripcion(datos(1 to 79_000, 6 to 78_800, 11 to 78_700)))
@Test fun conLosValoresOcultosNoSeCuentan() = assertFalse(descripcion(datos(1 to 79_000, 11 to 78_700, oculto = true)).contains("79"))
@Test fun seDibujaConUnPuntoConIgualesYVacia() { /* compose: 1 registro, 5 iguales y ninguno; no falla y la vacía dice «Sin registros» */ }
```

- [ ] **Paso 2:** ver que no compilan. **Paso 3:** implementar: línea del color de la app, puntos si hay 31 tramos o menos, tramo discontinuo donde haya hueco, rejilla con las marcas del eje y fechas del primero, el del medio y el último.
- [ ] **Paso 4:** al tocar o deslizar aparece el valor con su fecha o su semana («Media del 4 al 10 de marzo»). Hay sitio reservado para ese texto, así que nada se mueve. Se anima al aparecer y respeta «Quitar animaciones».
- [ ] **Paso 5:** ejecutar. Esperado: PASS. **Paso 6:** `git commit -m "Gráfica de evolución"`

---

### Tarea 4: Inicio completo

**Archivos:** modificar `P/ui/inicio/{InicioViewModel,InicioScreen}.kt` y `P/ui/nav/AppKiloTrazo.kt`. Pruebas: ampliar `T/ui/InicioTest.kt`.

**Interfaces — produce:** `InicioUi` gana `semana: ResumenCorto?`, `mes: ResumenCorto?` y `grafica: DatosGrafica?`; `data class ResumenCorto(val titulo: String, val media: String, val diferencia: String?)`.

- [ ] **Paso 1: pruebas**

```kotlin
@Test fun resumenDeLaSemanaYDelMes() { /* pesos d4 79_000, d6 78_800, d12 78_700, d15 78_400 y 20-feb 80_000 */
    assertEquals(ResumenCorto("Esta semana", "78,6 kg", "−0,4 kg"), inicio().semana)   // 78_550 − 78_900 = −350
    assertEquals(ResumenCorto("Este mes", "78,7 kg", "−1,3 kg"), inicio().mes) }        // 78_725 − 80_000 = −1_275
@Test fun sinSemanaAnteriorNoHayDiferencia() { /* solo d15: semana.diferencia es null */ }
@Test fun sinRegistrosEstaSemana() { /* solo d4: semana.media es "Sin registros" */ }
@Test fun laGraficaCubreTreintaDias() { /* rango del 14 de febrero al 15 de marzo; con un solo registro, grafica es null */ }
@Test fun alCambiarElDiaCambiaLaSemana() { /* reloj a lunes 18 y alVolver(): «Esta semana» pasa a "Sin registros" */ }
```

- [ ] **Paso 2:** ver que fallan. **Paso 3:** implementar. Las dos tarjetas de resumen van juntas y se apilan con el texto muy grande. Tocar un resumen o la gráfica abre Estadísticas con ese periodo.
- [ ] **Paso 4:** desde 840 dp de ancho, dos columnas: último peso, resúmenes y gráfica a la izquierda; mediciones y medidas a la derecha. El límite de 760 dp solo se quita en Inicio.
- [ ] **Paso 5:** ejecutar. Esperado: PASS. **Paso 6:** `git commit -m "Inicio: resumen semanal y mensual y gráfica"`

---

### Tarea 5: Estadísticas

**Archivos:** crear `P/ui/estadisticas/{EstadisticasViewModel,EstadisticasScreen}.kt`; modificar `Rutas.kt` y `AppKiloTrazo.kt` (cuarta pestaña). Pruebas: `T/ui/EstadisticasTest.kt`.

**Interfaces — produce:**

```kotlin
data class EstadisticasUi(val cargando: Boolean, val tipos: List<Pair<String, String>>, val tipo: String, val periodo: Periodo, val titulo: String,
    val agrupacion: Agrupacion, val grafica: DatosGrafica?, val resumen: ResumenUi?, val comparado: ComparacionUi?, val global: GlobalUi?,
    val hayAnterior: Boolean, val haySiguiente: Boolean)
data class ResumenUi(val media: String, val minimo: String, val minimoFecha: String, val maximo: String, val maximoFecha: String, val cambio: String?, val registros: Int)
data class ComparacionUi(val titulo: String, val otro: ResumenUi?, val diferenciaMedia: String?)
data class GlobalUi(val desdeInicio: String, val porcentaje: String, val primeraFecha: String, val respectoAyer: String?)
class EstadisticasViewModel(pesos, medidas, ajustes, reloj) { fun tipo(id: String); fun periodo(p: Periodo); fun mover(pasos: Int); fun agrupar(a: Agrupacion?); fun compararCon(p: Periodo?); fun alVolver() }
```

- [ ] **Paso 1: pruebas**

```kotlin
@Test fun empiezaEnElMesDeHoyConElPeso() { /* tipo = "peso", periodo = Mes(2030-03), agrupacion = DIA */ }
@Test fun resumenDelMes() { /* 78_725 → "78,7 kg"; mínimo "78,4 kg" el "15 mar 2030"; máximo "79,0 kg" el "4 mar 2030"; cambio "−0,6 kg"; 4 registros */ }
@Test fun seComparaConElAnteriorSalvoQueSeElijaOtro() { /* por defecto febrero: "−1,3 kg"; compararCon(Semana(d(4))) cambia título y diferencia; compararCon(null) vuelve a febrero */ }
@Test fun moverNoPasaDeHoyNiDelPrimerRegistro() { /* haySiguiente falso en marzo; hayAnterior falso en febrero, el mes del primer registro */ }
@Test fun cadaMedidaTieneLasSuyas() { /* tipo("cintura") usa cm y sus registros; conserva el periodo */ }
@Test fun siElTipoDesapareceVuelveAPeso() { /* borrar su único registro → tipo = "peso" */ }
@Test fun cambiarDePeriodoReiniciaLaAgrupacion() { /* agrupar(SEMANA) en Mes; periodo(Anio(2030)) → agrupación automática */ }
@Test fun sobreviveAlCierre() { /* SavedStateHandle recupera tipo, periodo y agrupación */ }
```

- [ ] **Paso 2:** ver que no compilan. **Paso 3:** implementar el ViewModel; el periodo se guarda como texto («M:2030-03», «F:2030-03-01:2030-03-15»).
- [ ] **Paso 4:** pantalla, de arriba abajo:
  - Chips Peso y medidas con registros; chips Semana, Mes, Año, Todo y Fechas.
  - Título del periodo con flechas; al tocarlo se elige mes o año directamente.
  - Gráfica y «Ver por» día, semana, mes o año (solo las opciones que tienen sentido en ese periodo).
  - Media, mínimo, máximo y cambio.
  - Comparación en dos columnas, con «Comparar con otro».
  - Desde el primer registro: diferencia, porcentaje y fecha.
- [ ] **Paso 5:** ejecutar. Esperado: PASS. **Paso 6:** `git commit -m "Estadísticas"`

---

### Tarea 6: Calendario

**Archivos:** crear `P/ui/calendario/{CalendarioViewModel,CalendarioScreen}.kt` y `P/domain/calculo/Rejilla.kt`; modificar `Rutas.kt` y `AppKiloTrazo.kt` (Inicio, Historial, Calendario, Estadísticas). Pruebas: `T/domain/RejillaTest.kt` y `T/ui/CalendarioTest.kt`.

**Interfaces — produce:**
- `fun rejilla(mes: YearMonth): List<List<LocalDate?>>`: semanas de lunes a domingo; `null` fuera del mes
- `data class DiaUi(val fecha: LocalDate, val conPeso: Boolean, val conMedidas: Boolean, val esHoy: Boolean, val futuro: Boolean, val descripcion: String)`
- `CalendarioViewModel`: `ui: StateFlow<CalendarioUi>`, `mes(m: YearMonth)`, `elegir(f: LocalDate?)`, `alVolver()`

- [ ] **Paso 1: pruebas**

```kotlin
@Test fun marzoDe2030() { val r = rejilla(YearMonth.of(2030, 3)); assertEquals(5, r.size); assertEquals(d(1), r[0][4]); assertNull(r[0][3]); assertEquals(d(31), r[4][6]) }
@Test fun febreroBisiestoQueEmpiezaEnMartes() { assertEquals(29, rejilla(YearMonth.of(2028, 2)).flatten().count { it != null }) }
@Test fun marcasDistintasParaPesoYMedidas() { /* d12 solo peso, d13 solo medidas, d15 ambos */ }
@Test fun talkBackDiceQueHay() { /* "viernes 15 de marzo: peso y medidas"; "sábado 16 de marzo: día futuro" */ }
@Test fun elDiaElegidoEnsenaSusRegistros() { /* elegir(d(15)) → filas de peso y cintura con sus valores; un día futuro no se puede elegir */ }
@Test fun alBorrarDesdeElDetalleDesapareceLaMarca() { /* pesos.borrar → conPeso = false */ }
```

- [ ] **Paso 2:** ver que no compilan. **Paso 3:** implementar. Peso = punto relleno; medidas = aro. Una leyenda bajo la rejilla lo explica.
- [ ] **Paso 4:** pantalla: deslizar o flechas para cambiar de mes, tocar el título para saltar a otro mes o año y botón «Hoy». Al tocar un día se abre un panel con sus registros (tocar uno abre su detalle) y «Apuntar peso» o «Corregir el peso», y «Apuntar medidas», ya con esa fecha.
- [ ] **Paso 5:** ejecutar. Esperado: PASS. **Paso 6:** `git commit -m "Calendario"`

---

### Tarea 7: Cabos sueltos de la 0.1

**Archivos:** `P/data/copia/{CopiaPrevia,CopiaLocal}.kt`, `P/data/db/ClaveDb.kt`, `P/data/actualizar/Instalador.kt`, `P/data/repo/MedidasRepo.kt`, `P/ui/ajustes/{DatosViewModel,ActualizarViewModel}.kt`, `P/MainActivity.kt`.

- [ ] **Paso 1: pruebas**

```kotlin
@Test fun lasCopiasPreviasVanCifradas() { /* el archivo de copias/ no se lee como copia normal, pero «Volver a como estaba» lo restaura; las antiguas sin cifrar se siguen abriendo */ }
@Test fun unArchivoEnormeSeRechaza() { /* más de 50 MB: «El archivo es demasiado grande para ser una copia», sin leerlo entero */ }
@Test fun corregirUnaMedidaQueYaNoExisteSeDice() { /* ResultadoGuardar.NoExiste; el formulario dice «Ese registro ya no existe» */ }
@Test fun cancelarLaInstalacionVuelveAOfrecerla() { /* estado Instalando → Disponible al recibir STATUS_FAILURE_ABORTED */ }
```

- [ ] **Paso 2:** ver que fallan. **Paso 3:** implementar. Las copias previas se cifran con una clave aleatoria protegida por Android Keystore, como la de la base de datos.
- [ ] **Paso 4:** si la base de datos no se puede abrir porque falta la clave, mostrar una pantalla que lo explique, con «Reintentar» y «Empezar de cero». Antes de empezar de cero se confirma y el archivo antiguo se aparta sin borrarlo.
- [ ] **Paso 5:** ejecutar todo. Esperado: PASS. **Paso 6:** `git commit -m "Copias previas cifradas y errores mejor explicados"`

---

### Tarea 8: Revisión y publicación

- [ ] **Paso 1:** ampliar `CapturasTest` con Inicio, Estadísticas (mes, año y medida), Calendario y el panel del día; en claro, oscuro, texto muy grande y tablet (`w1000dp-h700dp`). Revisarlas a ojo y enseñárselas al propietario.
- [ ] **Paso 2:** actualizar las acciones de GitHub que avisan de estar obsoletas.
- [ ] **Paso 3:** versión 0.2.0 en `app/build.gradle.kts`, `CHANGELOG.md` y `README.md`.
- [ ] **Paso 4:** CI completa en verde: lint, pruebas, APK de menos de 10 MB y firma correcta.
- [ ] **Paso 5:** revisión independiente de toda la rama y corrección de lo grave y lo importante, con pruebas.
- [ ] **Paso 6: prueba del propietario** con la versión de pruebas: gráfica con el dedo, calendario, texto muy grande y valores ocultos.
- [ ] **Paso 7:** con su visto bueno, llevar `version-0.2` a `main`. En su móvil, actualizar **desde la propia app** de la 0.1.0 a la 0.2.0 y comprobar que los datos siguen ahí.
