# KiloTrazo — Instrucciones del proyecto

App Android de seguimiento del peso. Nace de Sycee y comparte su arquitectura.

## Reglas

- **Valores:** peso en gramos (`Int`), altura en décimas de milímetro (`Int`) e IMC en milésimas (`Int`). Nunca `Double` ni `Float`, salvo para dibujar.
- **Solo peso, altura e IMC:** las medidas corporales de la 0.1 y la 0.2 no se enseñan ni se piden, pero siguen en la base de datos y en las copias. No se borran.
- **Un registro por día:** un peso activo por fecha. Lo garantiza la base de datos, no solo la interfaz.
- **Nada se pierde en silencio:** lo sustituido y lo borrado va a la papelera (30 días) y se puede deshacer.
- **Tono neutro:** subidas y bajadas usan el mismo color. Nada de «mejor», «peor», objetivos, valoraciones médicas ni recordatorios. El IMC, solo como número: sin categorías ni colores.
- **Sin notificaciones** de ningún tipo.
- **Repositorio público:** ningún secreto, keystore ni dato real. Las pruebas usan datos inventados.
- **Pruebas antes que código** en toda regla de cálculo, de datos y de sincronización.
- **Textos** en español, con coma decimal y signo `−` (U+2212).
- **Google Drive:** opcional y solo con `drive.file`. La hoja se escribe de una vez, y lo que cambia en los dos lados se pregunta (`domain/sync`). Los archivos se buscan por sus `appProperties`, no por su nombre. El permiso nunca se guarda en disco.
- **Rendimiento:** nada pesado en el hilo principal, APK de menos de 10 MB y respeto a «Quitar animaciones».
- **Diseño:** fondo azul noche de una sola pieza, tarjetas sin borde y el último peso en grande (`PantallaTrazo`); el botón + en el centro de la barra (`BarraPestanas`). El bloque del color del trazo (`fondoTrazo`), en Historial y en Calendario. La cinta, solo donde se apunta o se ve un peso y en la altura. El mismo `Calendario` en su pestaña y en «Fecha y hora». Los colores salen de `coloresDe`, con prueba de contraste.
- **Accesibilidad:** contraste AA, texto grande y TalkBack.
- **Versiones:** `vX.Y.Z`; una versión se publica cuando su número llega a `main`.
- **Iconos:** no se editan los XML a mano; se cambia `docs/identidad/fuente/dibujar.py`. Los nombres de `Logo` y sus alias no se cambian nunca.
