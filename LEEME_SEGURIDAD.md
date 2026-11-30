# Seguridad: Spring Security, roles y JWT

## 1. Autenticación (quién eres)
- Inicio de sesión con **correo y contraseña** (`/login`). El formulario envía `correo` y `password` con token CSRF.
- `CustomUserDetailsService` busca el usuario por correo en la tabla `usuario` y le da la autoridad `ROLE_<rol>`
  según la tabla `rol`.
- Contraseñas guardadas con **BCrypt** (`password_hash`). Nadie puede leerlas, ni el administrador.
- Cuenta desactivada → no puede entrar (mensaje "Tu cuenta está desactivada").
- **Recuperar contraseña (RF-01.5)**:
  1. `/recuperar` genera un token aleatorio de 256 bits, válido 30 minutos y de un solo uso.
     En la base solo se guarda su hash SHA-256 (`token_recuperacion`).
  2. Sin servidor de correo, el enlace aparece en la **consola del servidor**
     (`=== RECUPERAR CONTRASENA ===`). En producción se enviaría por email.
  3. El mensaje en pantalla es el mismo exista o no el correo, para no revelar qué cuentas existen.
  4. Alternativa: el administrador genera una **contraseña temporal** en Usuarios y roles.

## 2. Autorización (qué puedes hacer)

| Ruta | Rol |
|---|---|
| `/login`, `/registro`, `/recuperar`, `/restablecer`, `/css`, `/js`, `/img` | Público |
| `/admin/**` | ADMIN |
| `/entrenador/**` | ENTRENADOR |
| `/nutricionista/**` | NUTRICIONISTA |
| `/cliente/**` | CLIENTE |
| `/tienda`, `/cuenta`, `/dashboard` | Cualquier usuario autenticado |

Además, los servicios validan la **pertenencia**: un entrenador solo ve sus clases, sus WOD y sus clientes
asignados; un nutricionista solo a sus pacientes vigentes; un cliente solo sus reservas y pedidos.
Un acceso no permitido muestra la página 403.

## 3. JWT (API REST `/api/**`)
`SecurityConfig` tiene **dos cadenas**:
1. `/api/**`: sin sesión (*stateless*), CSRF desactivado (no hay cookie), valida el JWT.
2. Resto: aplicación web con sesión y CSRF.

El token se firma con **HS256** (`JWT_SECRET`, mínimo 32 caracteres) y lleva los claims
`iss`, `sub` (correo), `iat`, `exp` (60 min) y `rol`. `JwtAuthenticationConverter` convierte `rol` en `ROLE_xxx`.

| Endpoint | Rol |
|---|---|
| `POST /api/auth/login` `{ "correo", "password" }` | Público → devuelve el token |
| `GET /api/productos`, `GET /api/clases` | Cualquier rol |
| `GET /api/dashboard` | ADMIN |
| `GET /api/asistencias/mias`, `GET /api/reservas/mias`, `POST /api/reservas/{claseId}` | CLIENTE |

**JWT con Thymeleaf (S15):** al iniciar sesión, `static/js/jwt.js` pide el token a `/api/auth/login`, lo guarda en
`localStorage` y lo envía en `Authorization: Bearer` con `fetch`. Al cerrar sesión lo borra.
La pantalla técnica está **separada de los paneles de trabajo**: menú de usuario › **Demostración JWT** (`/demo/jwt`).
Muestra el header y el payload decodificados; la firma se muestra recortada y la clave secreta nunca sale del
servidor. Se puede ocultar en producción con `DEMO_PANEL_JWT=false`.

| Botón en `/demo/jwt` | Petición | Resultado esperado |
|---|---|---|
| Con token válido | `GET /api/clases` con `Authorization: Bearer <token>` | **200** y la lista de clases |
| Sin token | `GET /api/clases` sin cabecera | **401** |
| Token alterado | `GET /api/clases` con la firma modificada | **401** (firma inválida) |
| Endpoint de administrador | `GET /api/dashboard` | **200** solo con ADMIN; **403** para entrenador, nutricionista o cliente |

Un token **vencido** (más de 60 min) también responde **401**; para probarlo rápido arranca con `$env:JWT_EXPIRACION_MINUTOS="1"`, inicia sesión, espera un minuto y pulsa *Con token válido*.

### Probar con PowerShell
```powershell
$r = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"correo":"admin@imperiumcross.pe","password":"Admin#2026"}'
Invoke-RestMethod -Uri http://localhost:8080/api/dashboard -Headers @{ Authorization = "Bearer $($r.token)" }
```
Con un token de ENTRENADOR o CLIENTE, `/api/dashboard` responde **403**; sin token o con token inválido, **401**.

## 3.1 Cierre de sesión
`POST /logout` (con CSRF) hace todo esto:
- invalida la sesión HTTP y borra la cookie `JSESSIONID`;
- `jwt.js` elimina el JWT de `localStorage` al enviar el formulario y otra vez al abrir el login;
- redirige directamente a `/login`.

Para que el botón **Atrás** no muestre una página privada: todas las respuestas llevan
`Cache-Control: no-cache, no-store, must-revalidate`, y si el navegador restaura la página desde su caché
(`pageshow` con `persisted`), se recarga y Spring Security redirige al login. Conviene probarlo con los 4 roles antes de la exposición.

## 4. Otras protecciones
- **CSRF** en todos los formularios web (Thymeleaf agrega el token automáticamente).
- **Bloqueo de fila** (`SELECT ... FOR UPDATE`) al reservar clases y descontar stock: dos personas no pueden tomar el último cupo.
- **Restricciones en la base** (CHECK y UNIQUE) para RN-08, RN-09, RN-13 y RN-14, además de las validaciones en Java.
- **Sin borrado físico** (RN-16): clientes, usuarios, productos y planes se desactivan; pagos se anulan; pedidos y clases se cancelan.
