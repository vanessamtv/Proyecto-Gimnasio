# IMPERIUM CROSS — Sistema integral de gestión de un box de CrossFit

Aplicación web con **Spring Boot 4**, **Spring Security + JWT**, **Thymeleaf + Bootstrap 5** y **PostgreSQL**.
Cubre los 12 módulos del documento de requisitos: usuarios y roles, clientes, entrenadores, planes y
membresías, pagos, asistencias, clases y reservas, WOD, progreso físico, tienda (carrito y pedidos),
nutrición (opcional) y reportes con PDF.

- Requisitos, reglas de negocio, trazabilidad y DER en 3 diagramas: **`docs/DRF_y_DER.md`**
- Script de base de datos PostgreSQL (29 tablas + restricciones): **`docs/imperium_cross_postgresql.sql`**
- Seguridad, JWT, cierre de sesión y pruebas: **`LEEME_SEGURIDAD.md`**
- Colección de Postman lista para importar: **`docs/ImperiumCross_JWT.postman_collection.json`**

## Cómo ejecutarlo

1. Ten PostgreSQL encendido y crea en pgAdmin una base llamada **`dbimperiumcross`**
   (las tablas se crean solas; el script de `docs/` es opcional).
   > Si esa base ya tiene tablas de la versión anterior (`clientes`, `usuarios`, `ventas`...), no estorban,
   > pero para empezar limpio puedes crear otra base y usar `DB_URL` (ver abajo).
2. En una terminal, dentro de la carpeta del proyecto (donde está `pom.xml`):

**Windows (PowerShell)**
```powershell
$env:DB_PASSWORD="tu_clave_de_postgres"
$env:PORT="8089"          # opcional; por defecto 8080
./mvnw spring-boot:run
```

**Linux / macOS**
```bash
export DB_PASSWORD="tu_clave_de_postgres"
./mvnw spring-boot:run
```

3. Abre `http://localhost:8089` (o el puerto que elegiste) cuando aparezca `Started GimnasioApplication`.

Variables opcionales: `DB_URL` (por defecto `jdbc:postgresql://localhost:5432/dbimperiumcross`),
`DB_USER` (por defecto `postgres`), `JWT_SECRET`, `ADMIN_PASSWORD`, `ENTRENADOR_PASSWORD`, `NUTRICIONISTA_PASSWORD`.

## Cuentas de prueba (se crean solas al primer arranque)

Todas las personas son **ficticias** (DNI, teléfonos y correos inventados).

| Rol | Correo | Contraseña | Qué verás |
|---|---|---|---|
| Administrador | `admin@imperiumcross.pe` | `Admin#2026` | Panel con indicadores, gráficos de ingresos y asistencias, alertas |
| Entrenador 1 | `entrenador@imperiumcross.pe` | `Coach#2026` | Carlos Ramírez — Halterofilia (4 clientes) |
| Entrenador 2 | `entrenador2@imperiumcross.pe` | `Coach#2026` | Andrea Salas — Gimnasia y movilidad (4 clientes) |
| Entrenador 3 | `entrenador3@imperiumcross.pe` | `Coach#2026` | Miguel Torres — Acondicionamiento metabólico (4 clientes) |
| Nutricionista 1 | `nutricionista@imperiumcross.pe` | `Nutri#2026` | Lucía Torres — 3 pacientes con evaluaciones y planes |
| Nutricionista 2 | `nutricionista2@imperiumcross.pe` | `Nutri#2026` | Renato Paredes — 2 pacientes (1 con seguimiento pendiente) |
| Clientes 1 a 100 | `cliente1@demo.imperiumcross.pe` … `cliente100@demo.imperiumcross.pe` | `Cliente#2026` | Los 12 primeros tienen historial completo (tabla de abajo); del 13 al 100 sirven para probar la búsqueda y la paginación de 25 en 25 |

Clientes con casos útiles para la exposición:

| Cuenta | Situación |
|---|---|
| `cliente1` (Valeria Rojas) | Membresía trimestral activa, reservas próximas y una cancelada, WOD de hoy registrado, progreso, plan nutricional, un pedido entregado y otro pendiente |
| `cliente3` (Camila Vargas) | Carrito con productos sin confirmar, pedido pagado, plan nutricional |
| `cliente4` y `cliente6` | Membresía que **vence en 3–4 días** (aparecen en las alertas del administrador) |
| `cliente10` | Membresía que vence **hoy** |
| `cliente11` | Membresía **vencida** sin renovar |
| `cliente12` | Membresía **pendiente de pago** con un abono por Yape por confirmar |

Los datos de demostración se calculan **a partir del día de arranque** (siempre hay clases próximas y
asistencias recientes) y se cargan **una sola vez**. Incluyen 11 clases (anteriores y próximas) con reservas,
7 WOD con ejercicios y resultados, asistencias de las últimas 2 semanas, mediciones, 15 productos con imagen,
6 pedidos y pagos de los últimos 5 meses. Para no cargarlos: `$env:DEMO_DATOS="false"`.
Para volver a cargarlos desde cero, usa una base vacía.

También puedes crear tu propia cuenta de cliente en **/registro** y entrar con ella al instante.

## Recorrido sugerido para la demo

1. **Admin** → panel: indicadores, gráficos y alertas de membresías por vencer.
2. Personas › Clientes: registra un cliente → **+ Membresía** (queda *pendiente de pago*) → registra el pago → *activa*.
   Si repites el mismo número de operación Yape/Plin, el sistema lo rechaza.
3. **Entrenador** (`entrenador@…`): mira su próxima clase y participantes, crea un WOD y publícalo, registra progreso.
4. **Cliente** (`cliente1@…`, en otra ventana o incógnito): reserva una clase (no se puede reservar dos veces ni
   superar la capacidad), registra su resultado del WOD, agrega productos al carrito y confirma el pedido.
5. **Nutricionista**: pacientes, comparación de mediciones (Δ peso, % grasa) y plan por comidas.
6. **Admin** › Usuarios y roles: filtra por **rol** y por **fecha de registro** (se combinan); arriba del listado se ven el total y la cantidad por rol, calculados en PostgreSQL.
7. **Admin**: asistencias con historial filtrable, cobra el pedido (descuenta stock) y descarga **Reportes › PDF**.
8. Menú de usuario › **Demostración JWT** (`/demo/jwt`): token decodificado y pruebas 200 / 401 / 403.
9. **Cerrar sesión** y pulsar *Atrás* en el navegador: vuelve al login, no muestra la página anterior.

## Estructura

```
src/main/java/pe/edu/utp/gimnasio
├─ config/       SecurityConfig (2 cadenas: web + JWT), JwtConfig, NavAdvice, DataInitializer
├─ model/        29 entidades JPA según el DER
├─ repository/   Spring Data JPA (consultas derivadas, JPQL y bloqueos FOR UPDATE)
├─ service/      reglas de negocio RN-01 a RN-16, reportes y PDF
├─ dto/          formularios con Bean Validation y DTO de la API
└─ controller/   admin/, entrenador, cliente, nutricionista, auth, tienda y api/
src/main/resources/templates   vistas Thymeleaf por rol + fragmentos reutilizables
docs/                          DRF + DER y script SQL de PostgreSQL
```
