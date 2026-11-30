# IMPERIUM CROSS — Requisitos funcionales y modelo entidad-relación (versión implementada)

**Proyecto:** Sistema integral de gestión de un box de CrossFit · **Versión:** 2.0 (implementada)
**Backend:** Java 17+ · Spring Boot 4 · Spring MVC · Spring Data JPA (Hibernate) · Spring Security + JWT
**Frontend:** Thymeleaf · Bootstrap 5 (navbar con desplegables, modales, acordeones, carrusel/tarjetas) · Chart.js
**Base de datos:** PostgreSQL · **Reportes:** OpenPDF

Este documento parte de la versión 1.0 (diseño inicial) y refleja lo que **quedó implementado en el código**.
Las diferencias con el diseño inicial están en la sección 6.

---

## 1. Roles y acceso

| Rol | Zona | Qué puede hacer |
|---|---|---|
| **Administrador** | `/admin/**` | Dashboard, clientes, entrenadores, nutricionistas, usuarios y roles, planes, membresías, pagos, asistencias, clases y reservas, supervisión de WOD, tienda (productos, categorías, pedidos), reportes + PDF, habilitar/deshabilitar nutrición |
| **Entrenador** | `/entrenador/**` | Su dashboard, clientes asignados y su progreso, sus clases y participantes (marca asistencia), crea/publica WOD, ve resultados |
| **Cliente** | `/cliente/**` | Sus datos permitidos, membresía y pagos, asistencias, reservar/cancelar clases, WOD y registrar resultados, progreso con gráfico, carrito y pedidos, su plan nutricional |
| **Nutricionista** (opcional) | `/nutricionista/**` | Pacientes asignados, evaluaciones con medidas corporales, planes alimenticios. **No** accede a pagos, membresías, inventario ni usuarios |

La autorización se aplica en el servidor (`SecurityConfig`) por URL y en los servicios por pertenencia
(un entrenador solo ve sus clases/clientes; un nutricionista solo a sus pacientes vigentes).

---

## 2. Trazabilidad de requisitos funcionales → implementación

| RF | Requisito | Dónde está |
|---|---|---|
| RF-01.1 | Login con correo y contraseña | `SecurityConfig` (`usernameParameter("correo")`), `CustomUserDetailsService` |
| RF-01.2 | Cerrar sesión | `POST /logout` (con CSRF) — menú de usuario |
| RF-01.3 | Admin registra usuarios | `/admin/usuarios` (admins), `/admin/clientes`, `/admin/entrenadores`, `/admin/nutricionistas` |
| RF-01.4 | Rol por usuario | Tabla `rol` + FK `usuario.id_rol` |
| RF-01.5 | Recuperar contraseña de forma segura | `/recuperar` → token aleatorio de un solo uso, 30 min, guardado como SHA-256 (`token_recuperacion`); y contraseña temporal generada por el admin |
| RF-01.6 | Activar / desactivar cuentas | `/admin/usuarios/{id}/estado`; usuario inactivo no puede iniciar sesión |
| RF-01.7 | Restringir por rol | `SecurityConfig` + menú dinámico (`NavAdvice`) |
| RF-02.1–02.3 | Registrar, modificar, listar clientes | `AdminClienteController`, `ClienteService` |
| RF-02.4 | Buscar por DNI, nombre o correo | `ClienteRepository.buscar` (paginado) |
| RF-02.5–02.6 | Historial de membresías, pagos y asistencias | Ficha del cliente (acordeón Bootstrap) |
| RF-02.7 | Asignar entrenadores | Ficha del cliente → `AsignacionService.asignarEntrenador` |
| RF-02.8 | Desactivar sin borrar historial | `ClienteService.cambiarEstado` (también bloquea su cuenta) |
| RF-03.1–03.2 | Registrar / modificar entrenadores | `/admin/entrenadores` |
| RF-03.3–03.4 | Asignar a clientes y a clases | Ficha del cliente; formulario de clase |
| RF-03.5–03.6 | Entrenador ve clientes y clases | `/entrenador/clientes`, `/entrenador/clases` |
| RF-04.1–04.3 | Planes con precio y duración | `/admin/planes` (mensual, trimestral, semestral, anual sembrados) |
| RF-04.4–04.5 | Asignar plan, fechas inicio/vencimiento | `MembresiaService.contratar` (encadena renovaciones sin solaparse) |
| RF-04.6 | Actualizar estado | Tarea diaria `@Scheduled` 00:05 + al arrancar; activación por pago |
| RF-04.7 | Próximas a vencer | Dashboard, `/admin/membresias`, reportes (7 días) |
| RF-04.8 | Cliente ve su membresía e historial | `/cliente/membresia` |
| RF-05.1–05.3 | Registrar pagos (efectivo, Yape, Plin, transferencia), monto y fecha | `PagoService.registrar` |
| RF-05.4 | Pagos parciales | Saldo = precio − pagos confirmados |
| RF-05.5–05.6 | Historial, pendientes y anulados | `/admin/pagos` con filtro por estado; confirmar / anular |
| RF-05.7 | Pago de membresía o de pedido | FK opcionales `id_membresia` / `id_pedido` |
| RF-05.8 | Cliente ve sus pagos | `/cliente/membresia` |
| RF-06.1–06.5 | Entrada y salida con fecha y hora | `/admin/asistencias` |
| RF-06.2 | Verificar membresía vigente | `AsistenciaService.registrarEntrada` |
| RF-06.6 | Tiempo de permanencia | `Asistencia.getMinutosEntrenados()` |
| RF-06.7 | Sin ingresos duplicados | RN-06 en el servicio |
| RF-06.8 | Cliente ve sus asistencias | `/cliente/asistencias` y `GET /api/asistencias/mias` (JWT) |
| RF-07.1–07.3 | Crear clases, entrenador, horario y capacidad | `/admin/clases` |
| RF-07.4–07.6 | Ver, reservar, verificar cupos | `/cliente/clases`, `ClaseService.reservar` (bloqueo de fila `FOR UPDATE`) |
| RF-07.7–07.8 | Cancelar dentro del plazo y liberar cupo | Hasta 2 h antes; la reserva cancelada deja de ocupar cupo |
| RF-07.9–07.10 | Participantes y asistencia a clase | `/entrenador/clases/{id}` (Asistió / No asistió / Finalizar) |
| RF-08.1–08.4 | Crear WOD, ejercicios, rondas/reps/peso, publicar por fecha | `/entrenador/wods` |
| RF-08.5–08.6 | Cliente ve WOD y registra resultado | `/cliente/wods/{id}` |
| RF-08.7 | Entrenador ve resultados | Ranking en el detalle del WOD |
| RF-09.1–09.5 | Mediciones, consulta, gráfico, observaciones | `progreso.html` con Chart.js (admin, entrenador asignado, cliente) |
| RF-10.1–10.4 | Productos, precios, categorías, stock | `/admin/productos`, `/admin/categorias` |
| RF-10.5–10.9 | Catálogo, carrito, cantidades, confirmar pedido | `/tienda`, `/cliente/carrito` |
| RF-10.10 | Admin actualiza estado del pedido | `/admin/pedidos/{id}` (Pendiente → Pagado → Entregado / Cancelado) |
| RF-10.11 | Inventario al confirmar la venta | `PedidoService.confirmar` descuenta stock; cancelar lo devuelve |
| RF-10.12 | Historial de pedidos | `/cliente/pedidos` |
| RF-11.1–11.7 | Nutricionistas, asignación, evaluaciones, planes, historial | `/admin/nutricionistas`, `/nutricionista/**`, `/cliente/nutricion` |
| RF-12.1–12.7 | Clientes activos, asistencias, ingresos, vencimientos, productos vendidos, participación, filtro por fechas | `/admin/reportes` (con gráficos) |
| RF-12.8 | Informe en PDF | `GET /admin/reportes/pdf` (`ReportePdfService`, OpenPDF) |

## 3. Reglas de negocio → dónde se garantizan

| RN | Regla | Servicio | Base de datos |
|---|---|---|---|
| RN-01 | Un único rol por usuario | `UsuarioService.crearCuenta` | `usuario.id_rol NOT NULL` |
| RN-02 | Cliente con cuenta asociada | `ClienteService.registrar / registrarPublico` | `cliente.id_usuario UNIQUE` |
| RN-03 | Varias membresías en el tiempo | `MembresiaService` | 1:N cliente–membresía |
| RN-04 | Membresía con un único plan | — | `membresia.id_plan NOT NULL` |
| RN-05 | Se activa al validar el pago | `MembresiaService.evaluarActivacion` | estado `PENDIENTE_PAGO` → `ACTIVA` |
| RN-06 | Sin nueva entrada con salida pendiente | `AsistenciaService.registrarEntrada` | — |
| RN-07 | Ingreso con membresía vigente | `AsistenciaService.registrarEntrada` | — |
| RN-08 | Capacidad máxima de la clase | `ClaseService.reservar` (con bloqueo) | `ck_clase_capacidad` |
| RN-09 | Sin reserva duplicada | `ClaseService.reservar` | `uk_reserva_clase_cliente` |
| RN-10 | Una asignación principal vigente | `AsignacionService.asignarEntrenador` | — |
| RN-11 | Resultado ligado a cliente y WOD | `WodService.registrarResultado` | `uk_resultado_wod_cliente` |
| RN-12 | Pedido conserva el precio | `PedidoService.confirmar` | `detalle_pedido.precio_unitario` |
| RN-13 | Sin ventas sobre el stock | `PedidoService` (bloqueo `FOR UPDATE`) | `ck_producto_stock` |
| RN-14 | Pago de membresía **o** pedido | `PagoService.registrar` + `@PrePersist` | `ck_pago_una_operacion` |
| RN-15 | Datos nutricionales privados | `NutricionService.pacienteAutorizado` (el admin no los ve) | — |
| RN-16 | No se borran históricos | Todo se desactiva / anula / cancela | — |

Los CHECK y UNIQUE de la columna "Base de datos" se probaron en PostgreSQL 16 (ver `imperium_cross_postgresql.sql`).

---

## 4. Modelo entidad-relación detallado (3 diagramas)

### 4.1 Diagrama administrativo

```mermaid
erDiagram
    ROL ||--o{ USUARIO : asigna
    USUARIO ||--o| CLIENTE : representa
    USUARIO ||--o| ENTRENADOR : representa
    USUARIO ||--o| NUTRICIONISTA : representa
    USUARIO ||--o{ TOKEN_RECUPERACION : solicita
    CLIENTE ||--o{ ASIGNACION_ENTRENADOR : tiene
    ENTRENADOR ||--o{ ASIGNACION_ENTRENADOR : atiende
    PLAN ||--o{ MEMBRESIA : define
    CLIENTE ||--o{ MEMBRESIA : contrata
    MEMBRESIA ||--o{ PAGO : recibe
    CLIENTE ||--o{ ASISTENCIA : registra
    USUARIO ||--o{ ASISTENCIA : "registra (id_usuario_registro)"

    ROL { bigint id_rol PK
          varchar nombre UK
          varchar descripcion }
    USUARIO { bigint id_usuario PK
              bigint id_rol FK
              varchar correo UK
              varchar password_hash
              boolean estado
              timestamp fecha_creacion }
    CLIENTE { bigint id_cliente PK
              bigint id_usuario FK
              varchar dni UK
              varchar nombres
              varchar apellidos
              varchar telefono
              date fecha_nacimiento
              varchar direccion
              date fecha_registro
              boolean estado }
    ENTRENADOR { bigint id_entrenador PK
                 bigint id_usuario FK
                 varchar dni UK
                 varchar especialidad
                 boolean estado }
    ASIGNACION_ENTRENADOR { bigint id_asignacion PK
                            bigint id_cliente FK
                            bigint id_entrenador FK
                            date fecha_inicio
                            date fecha_fin
                            boolean estado
                            boolean es_principal }
    PLAN { bigint id_plan PK
           varchar nombre UK
           int duracion_dias
           numeric precio
           boolean estado }
    MEMBRESIA { bigint id_membresia PK
                bigint id_cliente FK
                bigint id_plan FK
                date fecha_inicio
                date fecha_vencimiento
                numeric precio
                varchar estado }
    PAGO { bigint id_pago PK
           bigint id_membresia FK "nullable"
           bigint id_pedido FK "nullable"
           numeric monto
           timestamp fecha_pago
           varchar metodo_pago
           varchar estado
           varchar referencia_operacion }
    ASISTENCIA { bigint id_asistencia PK
                 bigint id_cliente FK
                 bigint id_usuario_registro FK
                 date fecha
                 time hora_entrada
                 time hora_salida
                 varchar observacion }
```

### 4.2 Diagrama deportivo

```mermaid
erDiagram
    ENTRENADOR ||--o{ CLASE : dirige
    CLASE ||--o{ RESERVA : recibe
    CLIENTE ||--o{ RESERVA : realiza
    ENTRENADOR ||--o{ WOD : crea
    CLASE |o--o{ WOD : programa
    WOD ||--o{ DETALLE_WOD : contiene
    EJERCICIO ||--o{ DETALLE_WOD : integra
    WOD ||--o{ RESULTADO_WOD : obtiene
    CLIENTE ||--o{ RESULTADO_WOD : registra
    CLIENTE ||--o{ PROGRESO : presenta
    USUARIO ||--o{ PROGRESO : "evalua (id_usuario_registro)"

    CLASE { bigint id_clase PK
            bigint id_entrenador FK
            varchar nombre
            date fecha
            time hora_inicio
            time hora_fin
            int capacidad_maxima
            varchar estado }
    RESERVA { bigint id_reserva PK
              bigint id_clase FK
              bigint id_cliente FK
              timestamp fecha_reserva
              varchar estado }
    WOD { bigint id_wod PK
          bigint id_entrenador FK
          bigint id_clase FK "nullable"
          varchar nombre
          varchar tipo_entrenamiento
          date fecha
          int tiempo_objetivo
          varchar estado }
    EJERCICIO { bigint id_ejercicio PK
                varchar nombre UK
                varchar grupo_muscular }
    DETALLE_WOD { bigint id_detalle_wod PK
                  bigint id_wod FK
                  bigint id_ejercicio FK
                  int rondas
                  int repeticiones
                  numeric peso_referencia }
    RESULTADO_WOD { bigint id_resultado PK
                    bigint id_wod FK
                    bigint id_cliente FK
                    timestamp fecha_registro
                    int rondas_completadas
                    int repeticiones_completadas
                    varchar tiempo_realizado
                    int puntuacion }
    PROGRESO { bigint id_progreso PK
               bigint id_cliente FK
               bigint id_usuario_registro FK
               date fecha_evaluacion
               numeric peso
               numeric estatura
               numeric porcentaje_grasa }
```

### 4.3 Diagrama comercial y complementario

```mermaid
erDiagram
    CATEGORIA ||--o{ PRODUCTO : clasifica
    CLIENTE ||--o{ CARRITO : posee
    CARRITO ||--o{ DETALLE_CARRITO : contiene
    PRODUCTO ||--o{ DETALLE_CARRITO : incluye
    CLIENTE ||--o{ PEDIDO : realiza
    PEDIDO ||--|{ DETALLE_PEDIDO : contiene
    PRODUCTO ||--o{ DETALLE_PEDIDO : vendido
    PEDIDO ||--o{ PAGO : recibe
    CLIENTE ||--o{ ASIGNACION_NUTRICIONISTA : recibe
    NUTRICIONISTA ||--o{ ASIGNACION_NUTRICIONISTA : atiende
    CLIENTE ||--o{ EVALUACION_NUTRICIONAL : tiene
    NUTRICIONISTA ||--o{ EVALUACION_NUTRICIONAL : realiza
    CLIENTE ||--o{ PLAN_NUTRICIONAL : recibe
    NUTRICIONISTA ||--o{ PLAN_NUTRICIONAL : elabora
    PLAN_NUTRICIONAL ||--o{ DETALLE_PLAN_NUTRICIONAL : contiene

    PRODUCTO { bigint id_producto PK
               bigint id_categoria FK
               varchar nombre
               numeric precio
               int stock
               varchar imagen
               boolean estado }
    CARRITO { bigint id_carrito PK
              bigint id_cliente FK
              timestamp fecha_creacion
              varchar estado }
    DETALLE_CARRITO { bigint id_detalle_carrito PK
                      bigint id_carrito FK
                      bigint id_producto FK
                      int cantidad }
    PEDIDO { bigint id_pedido PK
             bigint id_cliente FK
             timestamp fecha_pedido
             numeric subtotal
             numeric total
             varchar estado
             varchar direccion_entrega }
    DETALLE_PEDIDO { bigint id_detalle_pedido PK
                     bigint id_pedido FK
                     bigint id_producto FK
                     int cantidad
                     numeric precio_unitario
                     numeric subtotal }
    EVALUACION_NUTRICIONAL { bigint id_evaluacion PK
                             bigint id_cliente FK
                             bigint id_nutricionista FK
                             date fecha_evaluacion
                             numeric peso
                             numeric estatura
                             numeric cintura_cm
                             numeric cadera_cm }
    PLAN_NUTRICIONAL { bigint id_plan_nutricional PK
                       bigint id_cliente FK
                       bigint id_nutricionista FK
                       varchar nombre
                       varchar objetivo
                       date fecha_inicio
                       date fecha_fin
                       varchar estado }
    DETALLE_PLAN_NUTRICIONAL { bigint id_detalle PK
                               bigint id_plan_nutricional FK
                               varchar tipo_comida
                               time horario
                               varchar descripcion }
```

---

## 5. Estados de cada entidad

| Entidad | Estados |
|---|---|
| Membresía | `PENDIENTE_PAGO` → `ACTIVA` → `VENCIDA` · `CANCELADA` |
| Pago | `PENDIENTE` (por verificar) · `CONFIRMADO` · `ANULADO` |
| Clase | `PROGRAMADA` · `FINALIZADA` · `CANCELADA` |
| Reserva | `RESERVADA` · `ASISTIO` · `NO_ASISTIO` · `CANCELADA` |
| WOD | `BORRADOR` · `PUBLICADO` |
| Carrito | `ACTIVO` · `CONVERTIDO` |
| Pedido | `PENDIENTE` → `PAGADO` → `ENTREGADO` · `CANCELADO` |
| Plan nutricional | `ACTIVO` · `FINALIZADO` |

---

## 6. Decisiones respecto al diseño inicial (v1.0)

1. **PostgreSQL** en lugar de MySQL (es la base instalada y probada en el equipo).
2. **JWT implementado**: además del login web con sesión, la API `/api/**` es *stateless* y usa
   `Authorization: Bearer <token>` con el claim `rol` (tema de la semana 15).
3. **Complementos al DER** (no cambian las tablas del diseño):
   - `membresia.precio`: copia del precio del plan al contratar, para calcular pagos parciales y que un
     cambio de precio del plan no altere membresías ya vendidas (misma idea que RN-12).
   - `evaluacion_nutricional.cintura_cm` y `cadera_cm`: las "medidas corporales" del permiso 4.4.
   - `parametro_sistema`: guarda si el servicio de nutrición está habilitado.
   - `token_recuperacion`: enlace de un solo uso para RF-01.5. Como el proyecto no tiene servidor de
     correo, el enlace se muestra en la consola del servidor; en producción se enviaría por email.
4. **Columnas `estado`**: en perfiles, planes, categorías y productos es booleano (activo / inactivo);
   en membresías, pagos, clases, reservas, WOD y pedidos es un estado con nombre (sección 5).
5. **Una sola sede**: se eliminó el campo "local" de membresías y asistencias.


---

## Anexo — Mejoras de la versión 2.1 (guía maestra de actualización)

| Área | Cambio | Requisito / regla |
|---|---|---|
| Panel del administrador | 12 indicadores, gráfico de ingresos (membresías y tienda, 6 meses), asistencias de 14 días, alertas, últimos pagos, clientes y pedidos | RF-12 |
| Panel del entrenador | Próxima clase con participantes, WOD publicados, últimos resultados; ficha del cliente con membresía y asistencias | RF-03, RF-08, RF-09 |
| Panel del cliente | Membresía actual con días restantes, próxima clase y entrenador asignado | RF-04, RF-07 |
| Panel del nutricionista | Evaluaciones, planes activos, seguimientos pendientes (sin evaluación en 30 días), comparación Δ peso y % grasa | RF-11 |
| Tienda | Imagen por URL en listado, catálogo, detalle de producto, carrito, pedidos e historial, con imagen de respaldo | RF-10 |
| Pagos | No se acepta dos veces el mismo número de operación (Java + índice único parcial `ux_pago_operacion`) | RN-14 |
| Asistencias | Historial filtrable por cliente y fecha | RF-06 |
| Seguridad | Cierre de sesión con invalidación de sesión, borrado del JWT, `no-store` y bloqueo del botón Atrás | RF-01 |
| JWT | Pantalla técnica separada (`/demo/jwt`) con pruebas 200/401/403; firma recortada, clave nunca expuesta | RF-01 |
| Datos de demostración | 3 entrenadores, 2 nutricionistas, 12 clientes, 4 planes, 11 clases, 7 WOD, 15 productos y su historial relacionado | — |

Tabla modificada: `evaluacion_nutricional` agrega `porcentaje_grasa NUMERIC(4,1)` (2–70 %).
No se agregaron entidades nuevas.
