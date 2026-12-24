# KiloTrazo

App Android para apuntar tu peso y ver cómo evoluciona. Sin objetivos, sin recordatorios, sin anuncios y sin servidores propios: tus datos están cifrados en tu móvil.

## Qué hace

- **Peso:** un registro por día, con fecha, hora y notas.
- **IMC**, si añades tu altura. Solo el número: sin categorías.
- **Historial** con buscador, filtros, papelera de 30 días y «Deshacer».
- **Calendario** con los días que tienen registros.
- **Estadísticas** con gráficas, medias y comparación entre periodos. Solo describen: ni objetivos ni valoraciones.
- **Google Drive**, si quieres: tus pesos en una hoja de cálculo que también puedes corregir desde el ordenador, copias de cada día y recuperación en un móvil nuevo. En la carpeta que tú elijas.
- **Copias de seguridad** en archivo, con contraseña si quieres.
- **Privacidad:** datos cifrados, bloqueo con huella, cara o PIN, y valores ocultos.
- **A tu gusto:** kg o lb, cm o pies, temas claro, oscuro y AMOLED, 12 colores y 3 iconos.

Más adelante llegarán los informes en PDF y Excel.

## Instalar

1. Abre [la última versión](https://github.com/alexcorrea2001-Lemon/KiloTrazo/releases/latest) desde tu móvil Android (8.0 o posterior).
2. Descarga el archivo `kilotrazo-vX.Y.Z.apk`.
3. Ábrelo y permite instalar apps de esa fuente si Android te lo pide.

Las siguientes versiones se instalan desde la propia app: **Ajustes → Acerca de → Buscar actualizaciones**.

## Compilar

Necesitas JDK 17 o posterior y el SDK de Android 35.

```bash
./gradlew testDebugUnitTest assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`.

## Documentación

- [Política de privacidad](docs/privacidad.md)
- [Plan de la versión 0.1](docs/superpowers/plans/2026-12-24-kilotrazo-v0.1.0.md)
- [Plan de la versión 0.2](docs/superpowers/plans/2026-12-24-kilotrazo-v0.2.0.md)
- [Plan de la versión 0.3](docs/superpowers/plans/2026-12-24-kilotrazo-v0.3.0.md)
- [Plan de la versión 0.4](docs/superpowers/plans/2026-12-24-kilotrazo-v0.4.0.md)
- [Conectar la app con Google Cloud](docs/google-cloud.md) (solo para quien la compile)
- [Novedades](CHANGELOG.md)
- Los iconos se generan con `docs/identidad/fuente/dibujar.py` a partir de los diseños de `docs/identidad/`.

## Licencia

[MIT](LICENSE). KiloTrazo incluye código de [Sycee](https://github.com/alexcorrea2001-Lemon/Sycee).
