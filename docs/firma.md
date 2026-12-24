# Firmar y publicar KiloTrazo

La firma demuestra que una actualización viene de ti. **Si pierdes la clave, los móviles que ya tengan la app no podrán actualizarla:** habría que desinstalarla y perder los datos que no estén en una copia.

Hazlo una sola vez, en tu ordenador. Nunca subas la clave al repositorio ni la pegues en un chat.

## 1. Crear la clave

Necesitas Java, que viene con Android Studio.

```bash
keytool -genkeypair -v -keystore kilotrazo.jks -alias kilotrazo -keyalg RSA -keysize 4096 -validity 10000
```

Te pedirá una contraseña. Guarda `kilotrazo.jks` y la contraseña en dos sitios seguros, por ejemplo un gestor de contraseñas y un disco externo.

## 2. Pasarla a texto

- Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("kilotrazo.jks")) | Set-Clipboard`
- macOS: `base64 -i kilotrazo.jks | pbcopy`
- Linux: `base64 -w0 kilotrazo.jks`

## 3. Guardarla en GitHub

En el repositorio: **Settings → Secrets and variables → Actions → New repository secret**. Crea estos cuatro:

| Nombre | Valor |
|---|---|
| `KEYSTORE_BASE64` | El texto del paso 2 |
| `KEYSTORE_PASSWORD` | La contraseña |
| `KEY_ALIAS` | `kilotrazo` |
| `KEY_PASSWORD` | La misma contraseña |

## 4. Publicar

Al llegar a `main` una versión nueva, GitHub la prueba, la firma y la publica. Si falta algún secreto, no publica nada.

La versión de pruebas (`debug`) es otra app con otra firma: no se actualiza a la publicada. Para pasar tus datos de una a otra, guarda una copia y restáurala.
