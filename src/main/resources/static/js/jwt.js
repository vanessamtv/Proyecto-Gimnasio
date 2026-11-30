/*
 * IMPERIUM CROSS - JWT con Thymeleaf (Semana 15)
 *
 * Thymeleaf renderiza el HTML en el servidor; el JWT vive en el cliente. La estrategia
 * vista en clase es:
 *   1. Después del login, JavaScript pide el token a la API y lo guarda en localStorage.
 *   2. Cada petición fetch a la API protegida envía el token en el encabezado
 *      "Authorization: Bearer <token>".
 *   3. Spring Security valida el token en cada solicitud (cadena /api/** sin sesión).
 *   4. Al cerrar sesión, el token se destruye en el lado del cliente.
 */
const ImperiumJWT = (() => {
    const CLAVE = 'imperium.jwt';

    // ---------- 1. Guardar / leer / borrar el token ----------
    const guardar = token => localStorage.setItem(CLAVE, token);
    const obtener = () => localStorage.getItem(CLAVE);
    const borrar = () => localStorage.removeItem(CLAVE);

    // ---------- Composición del JWT: header.payload.firma (base64url) ----------
    function base64UrlAJson(parte) {
        const base64 = parte.replace(/-/g, '+').replace(/_/g, '/');
        const relleno = base64 + '='.repeat((4 - base64.length % 4) % 4);
        const bytes = Uint8Array.from(atob(relleno), c => c.charCodeAt(0));
        return JSON.parse(new TextDecoder().decode(bytes));
    }

    function decodificar(token) {
        try {
            const [header, payload, firma] = token.split('.');
            return { header: base64UrlAJson(header), payload: base64UrlAJson(payload), firma };
        } catch (e) {
            return null;
        }
    }

    function vigente(token) {
        const datos = token && decodificar(token);
        return !!datos && datos.payload.exp * 1000 > Date.now();
    }

    // ---------- 2. fetch con "Authorization: Bearer <token>" ----------
    async function apiFetch(url, opciones = {}) {
        const token = obtener();
        const headers = new Headers(opciones.headers || {});
        if (token) headers.set('Authorization', 'Bearer ' + token);
        headers.set('Accept', 'application/json');

        const respuesta = await fetch(url, { ...opciones, headers });
        if (respuesta.status === 401) borrar(); // token vencido o inválido
        return respuesta;
    }

    // ---------- Login: obtiene el token y luego envía el formulario normal ----------
    function prepararLogin(form) {
        form.addEventListener('submit', async evento => {
            evento.preventDefault();
            borrar();
            try {
                const respuesta = await fetch(form.dataset.jwtLogin, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                    body: JSON.stringify({
                        correo: form.elements.correo.value,
                        password: form.elements.password.value
                    })
                });
                if (respuesta.ok) {
                    const datos = await respuesta.json();
                    guardar(datos.token);
                }
            } catch (e) {
                // Si la API no responde, el login web (con sesión) sigue funcionando igual.
            }
            form.submit(); // login de Spring Security con formulario (sesión + CSRF)
        });
    }

    // ---------- 4. Logout: destruye el token en el cliente ----------
    function prepararLogout() {
        document.querySelectorAll('form[action$="/logout"]').forEach(form => {
            form.addEventListener('submit', borrar);
        });
        // En la pantalla de login nunca debe quedar un token de una sesion anterior
        if (document.querySelector('form[data-jwt-login]')) borrar();
    }

    // ---------- Panel visual del token (para la demo) ----------
    const formatoFecha = segundos => new Date(segundos * 1000)
        .toLocaleString('es-PE', { dateStyle: 'short', timeStyle: 'medium' });

    function pintarPanel(panel) {
        const token = obtener();
        const estado = panel.querySelector('[data-jwt-estado]');
        const datos = token ? decodificar(token) : null;

        if (!datos) {
            estado.className = 'badge neutral';
            estado.textContent = 'Sin token';
            panel.querySelector('[data-jwt-header]').textContent = '—';
            panel.querySelector('[data-jwt-payload]').textContent =
                'No hay un token guardado. Cierra sesión y vuelve a ingresar para obtener uno.';
            panel.querySelector('[data-jwt-firma]').textContent = '—';
            panel.querySelector('[data-jwt-expira]').textContent = '—';
            return;
        }

        const ok = vigente(token);
        estado.className = ok ? 'badge success' : 'badge warning';
        estado.textContent = ok ? 'Token vigente' : 'Token vencido';

        panel.querySelector('[data-jwt-header]').textContent = JSON.stringify(datos.header, null, 2);
        panel.querySelector('[data-jwt-payload]').textContent = JSON.stringify(datos.payload, null, 2);
        // La firma se muestra recortada: no hace falta exponer el token completo en pantalla
        panel.querySelector('[data-jwt-firma]').textContent = datos.firma.slice(0, 12) + '…' + datos.firma.slice(-6);
        panel.querySelector('[data-jwt-expira]').textContent =
            formatoFecha(datos.payload.exp) + ' (rol: ' + datos.payload.rol + ')';
    }

    function prepararPanel(panel) {
        pintarPanel(panel);
    }

    /**
     * Pruebas de la guia (seccion 7):
     *  valido   -> envia el token guardado            (200, o 403 si el rol no tiene permiso)
     *  sin      -> no envia Authorization             (401)
     *  alterado -> cambia la firma del token          (401: la firma ya no coincide)
     */
    function prepararPruebas(contenedor) {
        const salida = contenedor.querySelector('[data-jwt-respuesta]');
        contenedor.querySelectorAll('[data-prueba]').forEach(boton => {
            boton.addEventListener('click', async () => {
                const tipo = boton.dataset.prueba;
                const url = boton.dataset.url;
                const token = obtener();
                const headers = { Accept: 'application/json' };

                if (tipo === 'valido' || tipo === 'alterado') {
                    if (!token) {
                        salida.textContent = 'No hay token guardado. Cierra sesion y vuelve a ingresar.';
                        return;
                    }
                    let enviado = token;
                    if (tipo === 'alterado') {
                        const ultimo = token.slice(-1);
                        enviado = token.slice(0, -1) + (ultimo === 'A' ? 'B' : 'A');
                    }
                    headers.Authorization = 'Bearer ' + enviado;
                }

                boton.disabled = true;
                salida.textContent = 'GET ' + url + ' ...';
                try {
                    const respuesta = await fetch(url, { headers });
                    const texto = await respuesta.text();
                    let cuerpo = texto;
                    try { cuerpo = JSON.stringify(JSON.parse(texto), null, 2); } catch (e) { /* no es JSON */ }
                    const explicacion = {
                        200: '200 OK: token valido y el rol tiene permiso.',
                        401: '401 Unauthorized: falta el token o no es valido (firma alterada o expirado).',
                        403: '403 Forbidden: el token es valido, pero tu rol no tiene permiso para este endpoint.'
                    }[respuesta.status] || ('HTTP ' + respuesta.status);
                    const enviado = tipo === 'sin' ? '(sin encabezado Authorization)'
                            : 'Authorization: Bearer ' + headers.Authorization.slice(7, 19) + '...';
                    salida.textContent = 'GET ' + url + '\n' + enviado + '\n\n' + explicacion + '\n\n'
                            + (cuerpo.length > 1500 ? cuerpo.slice(0, 1500) + '\n...' : cuerpo);
                } catch (e) {
                    salida.textContent = 'No se pudo contactar con la API.';
                } finally {
                    boton.disabled = false;
                }
            });
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        document.querySelectorAll('form[data-jwt-login]').forEach(prepararLogin);
        document.querySelectorAll('[data-jwt-panel]').forEach(prepararPanel);
        document.querySelectorAll('[data-jwt-pruebas]').forEach(prepararPruebas);
        prepararLogout();
    });

    return { guardar, obtener, borrar, decodificar, vigente, apiFetch };
})();
