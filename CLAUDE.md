# KiloTrazo — Instrucciones del proyecto

App Android de seguimiento del peso y las medidas corporales. Nace de Sycee y comparte su arquitectura.

## Reglas

- **Valores:** peso en gramos (`Int`) y medidas en décimas de milímetro (`Int`). Nunca `Double` ni `Float`.
- **Un registro por día:** un peso activo por fecha y una medida activa por tipo y fecha. Lo garantiza la base de datos, no solo la interfaz.
- **Nada se pierde en silencio:** lo sustituido y lo borrado va a la papelera (30 días) y se puede deshacer.
- **Tono neutro:** subidas y bajadas usan el mismo color. Nada de «mejor», «peor», objetivos, IMC, valoraciones médicas ni recordatorios.
- **Sin notificaciones** de ningún tipo.
- **Repositorio público:** ningún secreto, keystore ni dato real. Las pruebas usan datos inventados.
- **Pruebas antes que código** en toda regla de cálculo, de datos y de sincronización.
- **Textos** en español, con coma decimal y signo `−` (U+2212).
- **Rendimiento:** nada pesado en el hilo principal, APK de menos de 10 MB y respeto a «Quitar animaciones».
- **Accesibilidad:** contraste AA, texto grande y TalkBack.
- **Versiones:** `vX.Y.Z`; una versión se publica cuando su número llega a `main`.
- **Iconos:** no se editan los XML a mano; se cambia `docs/identidad/fuente/dibujar.py`. Los nombres de `Logo` y sus alias no se cambian nunca.
