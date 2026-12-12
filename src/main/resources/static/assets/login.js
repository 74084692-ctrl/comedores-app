'use strict';

const aviso = document.getElementById('aviso');
const formulario = document.getElementById('formLogin');
const boton = document.getElementById('btnIngresar');

function mostrarAviso(texto, tipo) {
  aviso.className = 'alert alert-' + tipo;
  aviso.textContent = texto;
}

// Mensajes segun como se llego a esta pagina
const params = new URLSearchParams(window.location.search);
if (params.get('expirada')) {
  mostrarAviso('Tu sesion termino. Ingresa de nuevo.', 'warning');
} else if (params.get('salio')) {
  mostrarAviso('Cerraste sesion correctamente.', 'success');
}

// Pide la cookie del token CSRF antes de enviar el formulario
fetch('/api/auth/csrf', { credentials: 'same-origin' });

formulario.addEventListener('submit', async (evento) => {
  evento.preventDefault();
  const usuario = document.getElementById('usuario').value.trim();
  const clave = document.getElementById('password').value;
  if (!usuario || !clave) {
    mostrarAviso('Escribe tu usuario y tu contrasena.', 'warning');
    return;
  }

  boton.disabled = true;
  const cuerpo = new URLSearchParams({ username: usuario, password: clave });
  const resp = await Api.pedir('POST', '/api/auth/login', cuerpo, { sinRedireccion: true });

  if (resp.ok) {
    window.location.href = 'panel.html';
    return;
  }
  document.getElementById('password').value = '';
  mostrarAviso(Api.mensajeError(resp, 'No se pudo ingresar.'), 'danger');
  boton.disabled = false;
});
