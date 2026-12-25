# KiloTrazo 0.5.0 — Rediseño de toda la app

**Objetivo:** que todas las pantallas sigan el diseño que Alejandro eligió el 25-dic-2026: la propuesta C (azul noche, número grande, botón + en el centro), con la cinta solo donde se ve o se apunta un peso y con el Historial de la propuesta A.

**Reglas:** las de `CLAUDE.md`. Subidas y bajadas en el mismo color, IMC solo como número, contraste AA, texto grande, TalkBack y «Quitar animaciones». Con cualquier color elegido, no solo con el azul de las imágenes. No se publica hasta que él lo diga.

## Tareas

1. **Reglas de cálculo, con sus pruebas antes** (`domain`): curva que nunca se sale de los pesos (`curva`), cuándo hay un hueco según lo que cada uno se pesa (`diasDeHueco`), fechas bajo la gráfica por días, meses o años (`etiquetasEje`, `lasQueCaben`), cifras del eje sin decimales de más (`textosEje`), historial por años (`GrupoAnio`) y los seis meses de Inicio (`ventanaInicio`).
2. **Colores y piezas:** un solo fondo, tarjetas sin borde, línea que se lee también en claro, botón principal con el degradado, barra de pestañas con el botón +.
3. **Gráfica:** línea fina y seguida, más tenue en los huecos, relleno suave, sin puntos salvo el último y el que se toca.
4. **Inicio:** número grande, seis meses de gráfica, y cambio, IMC y altura.
5. **Historial:** bloque de color con los años, una ficha por peso y el buscador detrás de la lupa.
6. **Un peso:** cinta a la derecha con el anterior y el siguiente; «Cambios» solo si se ha corregido algo.
7. **Borrar con animación:** la ficha se va y las demás suben; al borrar desde un peso, se recoge, y sale un dibujo de la papelera.
8. **Calendario y «Fecha y hora»:** el mismo calendario en los dos sitios. En Calendario, con el peso de cada día; en «Fecha y hora», con un punto en los días ocupados y sin abrir otra ventana.
9. **Estadísticas, Ajustes y Drive** con las mismas tarjetas. En Drive, la carpeta se cambia moviéndola desde la app de Drive: en la ventana de Google no hay forma clara de confirmar una carpeta.
10. **Comprobar:** pruebas, capturas de todas las pantallas y revisión independiente.

## Lo que más puede fallar

- Un solo peso, todos iguales, o años sin apuntar nada: gráfica, cinta y años del Historial.
- Pesarse una vez al mes: todo serían «huecos» si el límite fuera fijo.
- Valores ocultos: ni la cinta, ni el calendario, ni el eje pueden delatar el peso.
- Libras (seis cifras) y texto muy grande en las fichas y en los días del calendario.
- Borrar y deshacer enseguida, con la animación a medias.
