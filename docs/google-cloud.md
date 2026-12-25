# Conectar KiloTrazo con Google Drive

Lo hace una sola vez el propietario de la app, mejor desde un ordenador. Es gratis y no pide tarjeta. Los nombres de los menús pueden variar un poco.

No hay que copiar ninguna clave en la app ni en este repositorio: Google la reconoce por su identificador y por la huella de su firma, que son públicos.

## 1. Crear el proyecto

1. Entra en <https://console.cloud.google.com> con tu cuenta de Google.
2. Crea un proyecto llamado **KiloTrazo**. No uses el de otra app: compartirían los archivos de Drive.

## 2. Activar tres API

En **APIs y servicios → Biblioteca**, busca y activa:

- Google Drive API
- Google Sheets API
- Google Picker API

## 3. Presentar la app

En **Google Auth Platform**:

1. **Marca:** nombre `KiloTrazo`, tu correo en los dos sitios donde lo pide y, aunque no salga como obligatorio, también esto (sin ello no deja publicar):
   - Dominios autorizados: `github.com`
   - Página principal: `https://github.com/alexcorrea2001-Lemon/KiloTrazo`
   - Política de privacidad: `https://github.com/alexcorrea2001-Lemon/KiloTrazo/blob/main/docs/privacidad.md`
   - No subas un logotipo: obligaría a pasar una revisión de Google.
2. **Público:** tipo **Externo**.
3. **Acceso a los datos:** añade solo `https://www.googleapis.com/auth/drive.file`.

## 4. Crear dos clientes

En **Google Auth Platform → Clientes → Crear cliente**, tipo **Android**. Uno para la app y otro para la de prueba:

| Nombre | Nombre del paquete |
|---|---|
| KiloTrazo | `io.github.alexcorrea2001lemon.kilotrazo` |
| KiloTrazo prueba | `io.github.alexcorrea2001lemon.kilotrazo.prueba` |

La huella SHA-1 es la misma en los dos:

```
6F:92:B8:1F:6E:9D:83:8A:96:86:48:20:B7:DA:55:94:BA:56:F1:9D
```

## 5. Publicar

En **Público**, pulsa **Publicar aplicación**. Mientras siga en «Prueba», añade tu correo en **Usuarios de prueba**; funciona igual, pero Google retira el permiso cada siete días. `drive.file` no es un permiso sensible, así que no hace falta la revisión larga de Google.
