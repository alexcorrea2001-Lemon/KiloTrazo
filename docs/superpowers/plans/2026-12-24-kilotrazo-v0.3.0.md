# KiloTrazo v0.3.0 — Plan de implementación

> **Para agentes:** SUB-SKILL REQUERIDA: superpowers:executing-plans (ejecución en esta sesión, con un revisor independiente al final).

**Objetivo:** nuevo diseño «El trazo», altura e IMC, apuntar el peso con una cinta, y solo peso: las medidas corporales dejan de verse.

**Diseño aprobado:** https://claude.ai/artifact/58FcXoXk9FFmuDUyTgahnM (opción A; «Apuntar, idea 1: la cinta»; «Tu altura»).

**Fuera de esta entrega:** Google Drive con carpeta a elegir (0.4); PDF, Excel y CSV (0.5).

## Restricciones globales

- **Versión:** `versionName "0.3.0"`, `versionCode 300`. Sale de `version-0.2`.
- **Decisión del propietario que cambia una regla:** se muestra el IMC, pero solo el número. Nada de «normal», «sobrepeso», colores ni objetivos.
- **Medidas corporales:** ninguna pantalla las enseña ni las pide. No se borran: siguen en la base de datos y en las copias.
- **Altura:** en décimas de milímetro (`Int`), de 50 a 250 cm. Es opcional: sin ella no aparece el IMC. Viaja en las copias; una copia sin altura no borra la que haya.
- **IMC:** en milésimas (`Int`), calculado con el peso exacto y la altura actual. Se muestra con un decimal.
- **Valores ocultos:** también la altura, el IMC y la cinta.
- **Colores:** los del diseño por defecto; siguen los 12 acentos, el color propio, claro, oscuro, AMOLED y el tinte. Contraste AA en todos, con prueba.
- **Letra:** Barlow 400, 500 y 600 dentro del APK (licencia OFL incluida). Las otras tres siguen en Ajustes. APK de menos de 10 MB.
- **Datos:** la base de datos sigue en la versión 1.

## Atención en la revisión

1. **Primer peso de todos, sin último valor:** la cinta empieza en 70 kg, pero no se puede guardar hasta moverla o escribir.
2. **Un peso con dos decimales (78,45) o en libras:** abrir y guardar sin tocar no lo cambia ni una décima de gramo.
3. **Valores ocultos:** la cinta no puede delatar el peso por su posición ni por sus números.
4. **Actualizar desde la 0.1 o la 0.2 con medidas apuntadas:** nada falla, nada se borra y una copia nueva las incluye.
5. **Un solo registro, valores iguales o huecos largos:** el trazo de Inicio se dibuja sin fallar ni inventar.

## Tareas

### 1. Altura e IMC
`P/domain/calculo/Imc.kt`, `P/domain/medida/Valores.kt`, `P/data/ajustes/AjustesRepo.kt`, `P/data/copia/CopiaLocal.kt`, `P/ui/comun/Formato.kt`.

```kotlin
const val TIPO_IMC = "imc"
val LIMITES_ALTURA = 5_000..25_000
fun imcMilesimas(gramos: Int, altura: Int): Int
fun formatearImc(milesimas: Int): String                                   // «24,7»
fun formatearAltura(altura: Int, u: UnidadLongitud): String                // «1,78 m» o «5′ 10″»
// Ajustes.altura: Int? ; AjustesRepo.altura(v: Int?) ; AjustesDto.altura: Int? ; Formato.altura(v)
```

- [ ] Pruebas: 78 400 g y 17 800 → 24 744 → «24,7»; límites; pies y pulgadas; copia con y sin altura; altura imposible en una copia → `CopiaInvalida`; ocultos.
- [ ] Implementar y ejecutar.

### 2. Tema, letra y piezas
`P/ui/theme/{Tema,Paleta}.kt`, `res/font/barlow_*.ttf`, `P/ui/comun/{Cabecera,Hoja,Trazo,Cinta}.kt`, `docs/licencias/Barlow-OFL.txt`.

- [ ] Pruebas: contraste de texto sobre cabecera, hoja, botón principal y texto suave en los 12 acentos × claro, oscuro y AMOLED (≥ 4,5).
- [ ] `Cinta(centesimas, alCambiar, …)`: desliza, sigue con la inercia y para en una décima; vibra en cada una; para TalkBack es un control deslizante.
- [ ] `Trazo(tramos, rango)`: línea gruesa suavizada que pasa por todos los registros, sin pasarse por arriba ni por abajo.

### 3. Apuntar peso y altura
`P/ui/formulario/{FormularioPesoScreen,FormularioPesoViewModel}.kt`, `P/ui/altura/{AlturaScreen,AlturaViewModel}.kt`.

- [ ] `escribir(texto)`, `ajustar(pasos)` y `deslizar(decimas)` sustituyen al teclado propio. Se conservan todas las reglas de guardado y sus pruebas.
- [ ] Fecha, hora y nota en dos botones; tocar el número abre el teclado del móvil.
- [ ] Altura: al terminar la bienvenida, desde Ajustes y desde Inicio si falta. Se puede saltar, cambiar y quitar.

### 4. Pantallas
- [ ] Inicio, Historial, Calendario (el día elegido, debajo del mes) y Estadísticas (Peso o IMC) con el nuevo diseño.
- [ ] Fuera los formularios y ajustes de medidas; «Unidades y altura» en Ajustes.
- [ ] Capturas en claro, oscuro, AMOLED, texto muy grande, tablet y valores ocultos.

### 5. Cierre
- [ ] Novedades, README, privacidad (altura) y reglas del proyecto. CI en verde, revisión independiente y arreglos.
- [ ] Prueba del propietario. Solo se publica con su visto bueno.
