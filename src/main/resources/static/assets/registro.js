'use strict';

const campo = id => document.getElementById(id);
const aviso = campo('aviso');

function mostrarAviso(texto, tipo) {
  aviso.className = 'alert alert-' + tipo;
  aviso.textContent = texto;
}

function actualizarReglas() {
  mostrarReglas(campo('reglas'), campo('password').value, campo('usuario').value.trim());
}
campo('password').addEventListener('input', actualizarReglas);
campo('usuario').addEventListener('input', actualizarReglas);
actualizarReglas();

campo('formRegistro').addEventListener('submit', async (evento) => {
  evento.preventDefault();

  const datos = {
    usuario: campo('usuario').value.trim(),
    correo: campo('correo').value.trim(),
    nombreCompleto: campo('nombreCompleto').value.trim(),
    password: campo('password').value
  };

  // Validaciones rapidas en el navegador (el servidor las vuelve a validar)
  if (!datos.nombreCompleto || !datos.correo || !datos.usuario) {
    mostrarAviso('Completa todos los campos.', 'warning');
    return;
  }
  if (!reglasPassword(datos.password, datos.usuario).every(r => r.ok)) {
    mostrarAviso('La contrasena no cumple todas las reglas.', 'warning');
    return;
  }
  if (datos.password !== campo('confirmar').value) {
    mostrarAviso('Las contrasenas no coinciden.', 'warning');
    return;
  }
  if (!campo('acepto').checked) {
    mostrarAviso('Debes aceptar el tratamiento de tus datos para registrarte.', 'warning');
    return;
  }

  campo('btnRegistrar').disabled = true;
  const resp = await Api.pedir('POST', '/api/auth/registro', datos, { sinRedireccion: true });

  if (resp.ok) {
    campo('formRegistro').classList.add('d-none');
    mostrarAviso(Api.mensajeError(resp, 'Registro recibido.') + ' Ya puedes cerrar esta pagina.', 'success');
    return;
  }
  mostrarAviso(Api.mensajeError(resp, 'No se pudo completar el registro.'), 'danger');
  campo('btnRegistrar').disabled = false;
});
