# Política de privacidad de KiloTrazo

_Última actualización: 24 de diciembre de 2026_

KiloTrazo es una aplicación de código abierto para seguir tu peso.

## Qué datos guarda
Solo los que tú escribes: pesos, altura (si quieres), notas y ajustes. Si apuntaste medidas corporales en una versión anterior, siguen guardadas en el mismo sitio.

## Dónde se guardan
- **En tu móvil**, en una base de datos **cifrada**. La clave está protegida por el almacén de claves seguro de Android.
- **En los archivos de copia** (`.kilotrazo`) que tú decidas guardar. Solo van cifrados si les pones contraseña.
- **En unas pocas copias automáticas** que la app hace antes de restaurar, de actualizar o de aplicar correcciones hechas en tu hoja de Drive. Se quedan en su carpeta privada, cifradas, y solo se abren en este móvil.
- **En tu Google Drive, solo si lo conectas:** una hoja de cálculo con tus pesos (fecha, hora, peso y notas) y copias de seguridad con todo, en la carpeta que elijas. No van cifradas por la app: las protege tu cuenta de Google.

## Google Drive
- Es opcional. Sin conectarlo, la app funciona igual y no habla con Google.
- La app usa el permiso `drive.file`: solo ve los archivos que ella crea y la carpeta que elijas. No puede ver el resto de tu Drive.
- Los datos van directamente de tu móvil a tu Drive. El desarrollador no los recibe ni puede verlos.
- La app no conoce tu contraseña de Google y no guarda el permiso de acceso en el móvil: lo pide a Android cada vez. Sí guarda el correo de la cuenta, para saber cuál es.
- Puedes dejar de usarlo cuando quieras en **Ajustes → Google Drive**. Para retirar también el permiso, entra en https://myaccount.google.com/connections

## Qué NO hace
- No tiene servidores propios: tus datos nunca pasan por el desarrollador.
- No muestra publicidad ni usa analítica, rastreadores o ubicación.
- No vende ni comparte datos con nadie.
- Las copias automáticas de Android están desactivadas para los datos de la app.

## Conexiones a internet
- A **GitHub**, como mucho una vez al día, para comprobar si hay una versión nueva, y al descargarla. No se envía ningún dato tuyo. Puedes desactivarlo.
- A **Google**, solo si conectas tu Drive.

## Permisos
- **Instalar aplicaciones**: solo para instalar sus propias actualizaciones.
- **Huella o bloqueo del móvil**: solo si activas el bloqueo. KiloTrazo nunca ve tu huella ni tu PIN.

## Borrar tus datos
Desinstala la app para borrar todo lo que hay en el móvil. Las copias que hayas guardado fuera y lo que haya en tu Drive puedes borrarlo tú.

## Contacto
Abre una incidencia en https://github.com/alexcorrea2001-Lemon/KiloTrazo/issues
