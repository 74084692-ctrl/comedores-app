/*
 * api.js - Funciones comunes del frontend.
 *  - Api.pedir(): llama a la API con fetch, agrega el token CSRF y maneja la sesion vencida.
 *  - h(): crea elementos del DOM de forma SEGURA (usa textContent, nunca innerHTML),
 *         asi un texto malicioso guardado en la base de datos no puede ejecutarse (XSS).
 */
'use strict';

const Api = {
  leerCookie(nombre) {
    const par = document.cookie.split('; ').find(c => c.startsWith(nombre + '='));
    return par ? decodeURIComponent(par.split('=')[1]) : null;
  },

  async tokenCsrf() {
    let token = this.leerCookie('XSRF-TOKEN');
    if (!token) {
      await fetch('/api/auth/csrf', { credentials: 'same-origin' });
      token = this.leerCookie('XSRF-TOKEN');
    }
    return token;
  },

  /** Devuelve { ok, estado, datos }. datos es el JSON de la respuesta (o null). */
  async pedir(metodo, url, cuerpo, opciones = {}) {
    const cabeceras = { 'Accept': 'application/json' };
    const config = { method: metodo, headers: cabeceras, credentials: 'same-origin' };

    if (metodo !== 'GET') {
      cabeceras['X-XSRF-TOKEN'] = await this.tokenCsrf();
    }
    if (cuerpo instanceof URLSearchParams) {
      config.body = cuerpo; // el navegador pone application/x-www-form-urlencoded
    } else if (cuerpo !== undefined && cuerpo !== null) {
      cabeceras['Content-Type'] = 'application/json';
      config.body = JSON.stringify(cuerpo);
    }

    let respuesta;
    try {
      respuesta = await fetch(url, config);
    } catch (e) {
      return { ok: false, estado: 0, datos: { mensaje: 'No hay conexion con el servidor. Revisa tu internet e intenta de nuevo.' } };
    }

    let datos = null;
    const texto = await respuesta.text();
    if (texto) {
      try { datos = JSON.parse(texto); } catch (e) { datos = null; }
    }

    // Sesion vencida o cerrada por el administrador
    if (respuesta.status === 401 && !opciones.sinRedireccion) {
      window.location.href = 'login.html?expirada=1';
    }
    return { ok: respuesta.ok, estado: respuesta.status, datos };
  },

  get(url) { return this.pedir('GET', url); },
  post(url, cuerpo) { return this.pedir('POST', url, cuerpo); },
  put(url, cuerpo) { return this.pedir('PUT', url, cuerpo); },
  del(url) { return this.pedir('DELETE', url); },

  mensajeError(resp, porDefecto) {
    return (resp.datos && resp.datos.mensaje) || porDefecto || 'Ocurrio un error. Intenta de nuevo.';
  }
};

/** h('div', { class: 'card', onclick: fn }, 'texto', otroElemento) */
function h(etiqueta, propiedades, ...hijos) {
  const e = document.createElement(etiqueta);
  for (const [clave, valor] of Object.entries(propiedades || {})) {
    if (valor === null || valor === undefined || valor === false) continue;
    if (clave.startsWith('on') && typeof valor === 'function') {
      e.addEventListener(clave.slice(2).toLowerCase(), valor);
    } else if (clave === 'class') {
      e.className = valor;
    } else if (valor === true) {
      e.setAttribute(clave, '');
    } else {
      e.setAttribute(clave, valor);
    }
  }
  for (const hijo of hijos.flat(Infinity)) {
    if (hijo === null || hijo === undefined || hijo === false) continue;
    e.append(hijo instanceof Node ? hijo : document.createTextNode(String(hijo)));
  }
  return e;
}

function vaciar(nodo) {
  while (nodo.firstChild) nodo.removeChild(nodo.firstChild);
}

/** Reglas de contrasena iguales a las del servidor (el servidor SIEMPRE vuelve a validar). */
function reglasPassword(clave, usuario) {
  return [
    { texto: 'Entre 10 y 72 caracteres', ok: clave.length >= 10 && clave.length <= 72 },
    { texto: 'Una letra minuscula', ok: /[a-z]/.test(clave) },
    { texto: 'Una letra mayuscula', ok: /[A-Z]/.test(clave) },
    { texto: 'Un numero', ok: /\d/.test(clave) },
    { texto: 'No contiene tu usuario', ok: !usuario || !clave.toLowerCase().includes(usuario.toLowerCase()) }
  ];
}

function mostrarReglas(contenedor, clave, usuario) {
  vaciar(contenedor);
  for (const r of reglasPassword(clave, usuario)) {
    contenedor.append(h('li', { class: r.ok ? 'text-success' : 'text-muted' }, (r.ok ? '✔ ' : '• ') + r.texto));
  }
}

if (typeof module !== 'undefined') { module.exports = { Api, h, vaciar, reglasPassword }; }


// Iconos de linea (SVG dibujados con codigo, sin imagenes externas)
const RUTAS_ICONO = {
  resumen: ['M3 11l9-8 9 8v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z'],
  beneficiarios: ['M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z', 'M2.5 21c0-3.6 2.9-6.5 6.5-6.5s6.5 2.9 6.5 6.5', 'M16 4.3a3.5 3.5 0 0 1 0 6.4', 'M18 14.8c2.1.8 3.5 3 3.5 6.2'],
  raciones: ['M7 3v8', 'M4 3v5a3 3 0 0 0 6 0V3', 'M7 11v10', 'M18 21V3c-2.5 1.5-4 4.5-4 8h4'],
  insumos: ['M21 8l-9-5-9 5v8l9 5 9-5z', 'M3 8l9 5 9-5', 'M12 13v8'],
  comedores: ['M4 9l1-5h14l1 5', 'M4 9v11h16V9', 'M4 9a3 3 0 0 0 5.3 1.9 3 3 0 0 0 5.4 0A3 3 0 0 0 20 9', 'M9 20v-5h6v5'],
  usuarios: ['M8 20a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', 'M11 13l9-9', 'M16 8l3 3'],
  auditoria: ['M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z', 'M9 12l2 2 4-4'],
  cuenta: ['M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', 'M4 21c0-4 3.6-7 8-7s8 3 8 7']
};
function icono(nombre) {
  const ns = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(ns, 'svg');
  svg.setAttribute('viewBox', '0 0 24 24'); svg.setAttribute('width', '24'); svg.setAttribute('height', '24');
  svg.setAttribute('fill', 'none'); svg.setAttribute('stroke', 'currentColor'); svg.setAttribute('stroke-width', '2');
  svg.setAttribute('stroke-linecap', 'round'); svg.setAttribute('stroke-linejoin', 'round'); svg.setAttribute('aria-hidden', 'true');
  for (const d of (RUTAS_ICONO[nombre] || [])) { const p = document.createElementNS(ns, 'path'); p.setAttribute('d', d); svg.append(p); }
  return svg;
}
