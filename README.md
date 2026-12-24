# KiloTrazo

App Android para apuntar el peso y las medidas corporales y ver su evolución. Sin objetivos, sin recordatorios, sin anuncios y sin servidores: tus datos están cifrados en tu móvil.

**En desarrollo.** La primera versión (0.1) permitirá apuntar peso y medidas, corregir el historial y guardar copias. Después llegarán las estadísticas, la sincronización con tu Google Drive y los informes.

## Compilar

Necesitas JDK 17 o posterior y el SDK de Android 35.

```bash
./gradlew testDebugUnitTest assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`.

## Documentación

- [Diseño](https://claude.ai/artifact/S5Uqmwnnm9ctmj1zceR8np) (enlace privado del propietario)
- [Plan de la versión 0.1](docs/superpowers/plans/2026-12-24-kilotrazo-v0.1.0.md)
- [Novedades](CHANGELOG.md)
- Los iconos se generan con `docs/identidad/fuente/dibujar.py` a partir de los diseños de `docs/identidad/`.

## Licencia

[MIT](LICENSE). KiloTrazo incluye código de [Sycee](https://github.com/alexcorrea2001-Lemon/Sycee).
