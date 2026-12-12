/*
 * panel.js - Panel principal. Las vistas visibles dependen del rol, pero ESO ES SOLO COMODIDAD:
 * la seguridad real la aplica el servidor en cada peticion (ver SecurityConfig y ContextoSeguridad).
 */
'use strict';

const estado = { perfil: null, comedores: [], modal: null };
const contenedor = document.getElementById('vista');
// append nativo escribe "null" si recibe null; esta version ignora null/false
const poner = (...nodos) => contenedor.append(...nodos.flat(Infinity).filter(n => n !== null && n !== undefined && n !== false));

const esAdmin = () => estado.perfil.rol === 'ADMIN';
const puedeEscribir = () => ['ADMIN', 'RESPONSABLE'].includes(estado.perfil.rol);
const veTodosLosComedores = () => estado.perfil.rol !== 'RESPONSABLE';

const CATEGORIAS = [
  ['ADULTO_MAYOR', 'Adulto mayor'], ['NINO_ADOLESCENTE', 'Nino o adolescente'], ['GESTANTE_LACTANTE', 'Gestante o lactante'],
  ['PERSONA_CON_DISCAPACIDAD', 'Persona con discapacidad'], ['FAMILIA_VULNERABLE', 'Familia vulnerable']
];
const TIPOS_RACION = [['DESAYUNO', 'Desayuno'], ['ALMUERZO', 'Almuerzo'], ['CENA', 'Cena']];
const ROLES = [['ADMIN', 'Administrador'], ['RESPONSABLE', 'Responsable de comedor'], ['CONSULTA', 'Consulta (solo lectura)']];
const ESTADOS = [['PENDIENTE', 'Pendiente'], ['ACTIVO', 'Activo'], ['INACTIVO', 'Inactivo']];

const nombreDe = (lista, valor) => (lista.find(x => x[0] === valor) || [valor, valor])[1];
const opciones = lista => lista.map(([valor, texto]) => ({ valor, texto }));

// ---------------------------------------------------------------- utilidades de interfaz

function aviso(texto, tipo = 'success') {
  const caja = document.getElementById('avisoGlobal');
  caja.className = 'alert alert-' + tipo;
  caja.textContent = texto;
  caja.scrollIntoView({ block: 'nearest' });
  clearTimeout(aviso.temporizador);
  aviso.temporizador = setTimeout(() => caja.classList.add('d-none'), 6000);
}

function fmtFecha(valor) {
  if (!valor) return '';
  const f = Array.isArray(valor) ? new Date(valor[0], valor[1] - 1, valor[2], valor[3] || 0, valor[4] || 0, valor[5] || 0) : new Date(valor);
  return isNaN(f) ? String(valor) : f.toLocaleString('es-PE');
}

function hoyISO() {
  const f = new Date();
  return f.getFullYear() + '-' + String(f.getMonth() + 1).padStart(2, '0') + '-' + String(f.getDate()).padStart(2, '0');
}

function tabla(columnas, filas, vacio = 'No hay registros.') {
  if (!filas.length) return h('p', { class: 'text-muted my-3' }, vacio);
  return h('div', { class: 'tabla-wrap' },
    h('table', { class: 'table table-hover align-middle' },
      h('thead', {}, h('tr', {}, columnas.map(c => h('th', { scope: 'col' }, c.titulo)))),
      h('tbody', {}, filas.map(f => h('tr', {}, columnas.map(c => h('td', {}, c.valor(f))))))));
}

function insignia(texto, clase) {
  return h('span', { class: 'badge ' + clase }, texto);
}

function boton(texto, alClic, clase = 'btn-suave btn-sm') {
  return h('button', { type: 'button', class: 'btn ' + clase, onclick: alClic }, texto);
}

function titulo(texto, ...acciones) {
  return h('div', { class: 'd-flex flex-wrap justify-content-between align-items-center gap-2 mb-3' },
    h('h1', { class: 'h3 mb-0' }, texto), h('div', { class: 'd-flex gap-2' }, acciones));
}

function selectorComedor(valorInicial, alCambiar) {
  const sel = h('select', { id: 'filtroComedor', class: 'form-select', 'aria-label': 'Filtrar por comedor' },
    h('option', { value: '' }, 'Todos los comedores'),
    estado.comedores.map(c => h('option', { value: c.id }, c.nombre)));
  sel.value = valorInicial || '';
  sel.addEventListener('change', () => alCambiar(sel.value));
  return sel;
}

// ---------------------------------------------------------------- formulario generico (modal)

function abrirFormulario({ titulo: texto, campos, valores = {}, guardar: textoGuardar = 'Guardar', alGuardar }) {
  document.getElementById('modalTitulo').textContent = texto;
  document.getElementById('formGuardar').textContent = textoGuardar;
  const error = document.getElementById('formError');
  error.classList.add('d-none');
  const zona = document.getElementById('formCampos');
  vaciar(zona);
  const entradas = {};
  let reglas = null;

  for (const c of campos) {
    const id = 'f_' + c.nombre;
    let entrada;
    if (c.tipo === 'select') {
      entrada = h('select', { id, class: 'form-select', required: c.requerido },
        c.vacio ? h('option', { value: '' }, c.vacio) : null,
        c.opciones.map(o => h('option', { value: o.valor }, o.texto)));
      entrada.value = valores[c.nombre] !== undefined && valores[c.nombre] !== null ? String(valores[c.nombre]) : (c.vacio ? '' : String(c.opciones[0].valor));
    } else if (c.tipo === 'checkbox') {
      entrada = h('input', { id, class: 'form-check-input', type: 'checkbox' });
      entrada.checked = !!valores[c.nombre];
      zona.append(h('div', { class: 'form-check mb-3' }, entrada, h('label', { class: 'form-check-label', for: id }, c.etiqueta)));
      entradas[c.nombre] = entrada;
      continue;
    } else {
      entrada = h('input', { id, class: 'form-control', type: c.tipo || 'text', required: c.requerido, maxlength: c.max, min: c.min, step: c.step,
        autocomplete: c.autocomplete || 'off', inputmode: c.inputmode });
      entrada.value = valores[c.nombre] !== undefined && valores[c.nombre] !== null ? valores[c.nombre] : '';
    }
    if (c.soloLectura) entrada.setAttribute('disabled', '');
    entradas[c.nombre] = entrada;
    zona.append(h('div', { class: 'mb-3' }, h('label', { class: 'form-label', for: id }, c.etiqueta), entrada,
      c.ayuda ? h('div', { class: 'form-text' }, c.ayuda) : null));
    if (c.mostrarReglas) {
      reglas = h('ul', { class: 'reglas mb-3', 'aria-live': 'polite' });
      zona.append(reglas);
      const refrescar = () => mostrarReglas(reglas, entrada.value, c.usuario || '');
      entrada.addEventListener('input', refrescar);
      refrescar();
    }
  }

  const formulario = document.getElementById('formGenerico');
  formulario.onsubmit = async (evento) => {
    evento.preventDefault();
    error.classList.add('d-none');
    const datos = {};
    for (const c of campos) {
      const e = entradas[c.nombre];
      if (c.tipo === 'checkbox') datos[c.nombre] = e.checked;
      else if (c.tipo === 'number') datos[c.nombre] = e.value === '' ? null : e.value;
      else datos[c.nombre] = c.tipo === 'select' && e.value === '' ? null : e.value;
      if (c.requerido && (datos[c.nombre] === null || datos[c.nombre] === '')) {
        error.textContent = 'Completa el campo: ' + c.etiqueta;
        error.classList.remove('d-none');
        e.focus();
        return;
      }
    }
    const btnGuardar = document.getElementById('formGuardar');
    btnGuardar.disabled = true;
    const mensaje = await alGuardar(datos);
    btnGuardar.disabled = false;
    if (mensaje) {
      error.textContent = mensaje;
      error.classList.remove('d-none');
    } else {
      estado.modal.hide();
    }
  };

  estado.modal.show();
}

// Convierte la respuesta de la API en "" (todo bien) o el mensaje de error para mostrar en el formulario
function resultado(resp, mensajeOk) {
  if (resp.ok) { aviso(mensajeOk); return ''; }
  return Api.mensajeError(resp);
}

async function cargarComedores() {
  const resp = await Api.get('/api/comedores');
  estado.comedores = resp.ok ? resp.datos : [];
}

// ---------------------------------------------------------------- vistas

const vistas = {};

vistas.resumen = {
  titulo: 'Inicio', roles: ['ADMIN', 'RESPONSABLE', 'CONSULTA'],
  async mostrar() {
    const resp = await Api.get('/api/reportes/resumen');
    if (!resp.ok) { poner(h('p', { class: 'text-danger' }, Api.mensajeError(resp))); return; }
    const r = resp.datos;
    const ind = (num, etiqueta) => h('div', { class: 'col-6 col-lg-4' }, h('div', { class: 'tarjeta indicador h-100' },
      h('div', { class: 'numero' }, num), h('div', { class: 'etiqueta' }, etiqueta)));
    const p = estado.perfil;
    poner(
      h('div', { class: 'bienvenida' }, h('h1', {}, 'Hola, ' + p.nombreCompleto.split(' ')[0]),
        h('p', {}, nombreDe(ROLES, p.rol), p.comedorNombre ? ' en ' + p.comedorNombre : '')),
      p.rol !== 'CONSULTA' ? h('div', { class: 'row g-3 mb-4' },
        h('div', { class: 'col-12 col-sm-6' }, h('a', { class: 'tarjeta accion', href: '#raciones' }, h('span', { class: 'ico' }, icono('raciones')), 'Registrar una racion')),
        h('div', { class: 'col-12 col-sm-6' }, h('a', { class: 'tarjeta accion', href: '#beneficiarios' }, h('span', { class: 'ico' }, icono('beneficiarios')), 'Registrar un beneficiario'))) : null,
      h('div', { class: 'row g-3 mb-4' },
        ind(r.comedoresActivos, 'Comedores activos'), ind(r.beneficiariosActivos, 'Beneficiarios activos'),
        ind(r.racionesHoy, 'Raciones entregadas hoy'), ind(r.racionesUltimos7Dias, 'Raciones en los ultimos 7 dias'),
        ind(r.personasAtendidas7Dias, 'Personas atendidas en 7 dias'), ind(r.insumosBajoStock, 'Insumos por acabarse')),
      r.insumosBajoStock > 0 ? h('div', { class: 'alert alert-warning' }, 'Hay insumos con stock bajo. Revisa la seccion Insumos.') : null);
  }
};

vistas.beneficiarios = {
  titulo: 'Beneficiarios', roles: ['ADMIN', 'RESPONSABLE', 'CONSULTA'],
  filtros: { texto: '', comedorId: '', pagina: 0 },
  async mostrar() {
    const f = this.filtros;
    const q = new URLSearchParams({ pagina: f.pagina, tamano: 10 });
    if (f.texto) q.set('texto', f.texto);
    if (f.comedorId && veTodosLosComedores()) q.set('comedorId', f.comedorId);
    const resp = await Api.get('/api/beneficiarios?' + q);
    if (!resp.ok) { poner(h('p', { class: 'text-danger' }, Api.mensajeError(resp))); return; }
    const pag = resp.datos;

    const buscador = h('input', { class: 'form-control', type: 'search', placeholder: 'Buscar por nombre', 'aria-label': 'Buscar por nombre', maxlength: 60 });
    buscador.value = f.texto;
    const alBuscar = () => { f.texto = buscador.value.trim(); f.pagina = 0; irA('beneficiarios'); };
    buscador.addEventListener('keydown', e => { if (e.key === 'Enter') alBuscar(); });

    poner(
      titulo('Beneficiarios', puedeEscribir() ? boton('Nuevo beneficiario', () => this.formularioNuevo(), 'btn-principal') : null),
      h('div', { class: 'row g-2 mb-3' },
        h('div', { class: 'col-12 col-md-5' }, buscador),
        veTodosLosComedores() ? h('div', { class: 'col-12 col-md-4' }, selectorComedor(f.comedorId, v => { f.comedorId = v; f.pagina = 0; irA('beneficiarios'); })) : null,
        h('div', { class: 'col-12 col-md-3' }, boton('Buscar', alBuscar, 'btn-suave w-100'))),
      h('div', { class: 'tarjeta p-3' },
        tabla([
          { titulo: 'Nombre', valor: b => b.nombreCompleto },
          { titulo: 'DNI', valor: b => b.dniEnmascarado },
          { titulo: 'Categoria', valor: b => nombreDe(CATEGORIAS, b.categoria) },
          { titulo: 'Comedor', valor: b => b.comedorNombre },
          { titulo: 'Estado', valor: b => b.activo ? insignia('Activo', 'insignia-activo') : insignia('Inactivo', 'insignia-inactivo') },
          { titulo: 'Acciones', valor: b => puedeEscribir() ? h('div', { class: 'd-flex gap-1' },
              boton('Editar', () => this.formularioEditar(b)), boton('Eliminar', () => this.eliminar(b))) : '' }
        ], pag.contenido, 'No hay beneficiarios para mostrar.'),
        paginacion(pag, n => { f.pagina = n; irA('beneficiarios'); })));
  },
  formularioNuevo() {
    const campos = [];
    if (esAdmin()) campos.push({ nombre: 'comedorId', etiqueta: 'Comedor', tipo: 'select', requerido: true, vacio: 'Elige un comedor',
      opciones: estado.comedores.filter(c => c.activo).map(c => ({ valor: c.id, texto: c.nombre })) });
    campos.push(
      { nombre: 'nombreCompleto', etiqueta: 'Nombre completo', requerido: true, max: 120 },
      { nombre: 'dni', etiqueta: 'DNI', requerido: true, max: 8, inputmode: 'numeric', ayuda: 'Exactamente 8 digitos. Se guarda cifrado y despues solo se muestra parcialmente.' },
      { nombre: 'categoria', etiqueta: 'Categoria', tipo: 'select', requerido: true, opciones: opciones(CATEGORIAS) },
      { nombre: 'consentimiento', etiqueta: 'La persona acepto, por escrito, que se registren sus datos personales (Ley n.º 29733)', tipo: 'checkbox' });
    abrirFormulario({ titulo: 'Nuevo beneficiario', campos,
      alGuardar: async d => {
        const resp = await Api.post('/api/beneficiarios', {
          comedorId: d.comedorId ? Number(d.comedorId) : null, nombreCompleto: d.nombreCompleto, dni: d.dni,
          categoria: d.categoria, consentimiento: d.consentimiento });
        const r = resultado(resp, 'Beneficiario registrado.');
        if (!r) irA('beneficiarios');
        return r;
      } });
  },
  formularioEditar(b) {
    abrirFormulario({ titulo: 'Editar beneficiario', valores: b, campos: [
      { nombre: 'nombreCompleto', etiqueta: 'Nombre completo', requerido: true, max: 120 },
      { nombre: 'categoria', etiqueta: 'Categoria', tipo: 'select', requerido: true, opciones: opciones(CATEGORIAS) },
      { nombre: 'activo', etiqueta: 'Beneficiario activo', tipo: 'checkbox' }],
      alGuardar: async d => { const r = resultado(await Api.put('/api/beneficiarios/' + b.id, d), 'Beneficiario actualizado.'); if (!r) irA('beneficiarios'); return r; } });
  },
  async eliminar(b) {
    if (!confirm('Eliminar a ' + b.nombreCompleto + '? Esta accion no se puede deshacer.')) return;
    const resp = await Api.del('/api/beneficiarios/' + b.id);
    if (resp.ok) { aviso('Beneficiario eliminado.'); irA('beneficiarios'); } else aviso(Api.mensajeError(resp), 'danger');
  }
};

function paginacion(pag, alCambiar) {
  const ultima = Math.max(0, Math.ceil(pag.total / pag.tamano) - 1);
  return h('div', { class: 'd-flex justify-content-between align-items-center mt-2' },
    h('span', { class: 'small text-muted' }, pag.total + ' registros, pagina ' + (pag.pagina + 1) + ' de ' + (ultima + 1)),
    h('div', { class: 'd-flex gap-2' },
      h('button', { type: 'button', class: 'btn btn-suave btn-sm', disabled: pag.pagina <= 0, onclick: () => alCambiar(pag.pagina - 1) }, 'Anterior'),
      h('button', { type: 'button', class: 'btn btn-suave btn-sm', disabled: pag.pagina >= ultima, onclick: () => alCambiar(pag.pagina + 1) }, 'Siguiente')));
}

vistas.raciones = {
  titulo: 'Raciones', roles: ['ADMIN', 'RESPONSABLE', 'CONSULTA'],
  filtros: { fecha: '', comedorId: '' },
  async mostrar() {
    const f = this.filtros;
    if (!f.fecha) f.fecha = hoyISO();
    const q = new URLSearchParams({ fecha: f.fecha });
    if (f.comedorId && veTodosLosComedores()) q.set('comedorId', f.comedorId);
    const resp = await Api.get('/api/raciones?' + q);
    if (!resp.ok) { poner(h('p', { class: 'text-danger' }, Api.mensajeError(resp))); return; }

    const fecha = h('input', { type: 'date', class: 'form-control', 'aria-label': 'Fecha', max: hoyISO() });
    fecha.value = f.fecha;
    fecha.addEventListener('change', () => { f.fecha = fecha.value || hoyISO(); irA('raciones'); });

    poner(titulo('Raciones entregadas'),
      puedeEscribir() ? this.formularioRegistro() : null,
      h('div', { class: 'row g-2 mb-3' },
        h('div', { class: 'col-12 col-md-4' }, fecha),
        veTodosLosComedores() ? h('div', { class: 'col-12 col-md-5' }, selectorComedor(f.comedorId, v => { f.comedorId = v; irA('raciones'); })) : null),
      h('div', { class: 'tarjeta p-3' }, tabla([
        { titulo: 'Beneficiario', valor: r => r.beneficiarioNombre },
        { titulo: 'Racion', valor: r => nombreDe(TIPOS_RACION, r.tipo) },
        { titulo: 'Comedor', valor: r => r.comedorNombre },
        { titulo: 'Registrada por', valor: r => r.registradoPor },
        { titulo: 'Acciones', valor: r => puedeEscribir() ? boton('Anular', () => this.anular(r)) : '' }
      ], resp.datos, 'No hay raciones registradas en esta fecha.')));
  },
  formularioRegistro() {
    const buscar = h('input', { class: 'form-control', type: 'search', placeholder: 'Escribe parte del nombre', 'aria-label': 'Buscar beneficiario', maxlength: 60 });
    const lista = h('select', { class: 'form-select', 'aria-label': 'Beneficiario encontrado' }, h('option', { value: '' }, 'Primero busca a la persona'));
    const tipo = h('select', { class: 'form-select', 'aria-label': 'Tipo de racion' }, opciones(TIPOS_RACION).map(o => h('option', { value: o.valor }, o.texto)));
    tipo.value = 'ALMUERZO';

    const buscarPersonas = async () => {
      const q = new URLSearchParams({ texto: buscar.value.trim(), tamano: 20 });
      if (!esAdmin() && estado.perfil.comedorId) q.set('comedorId', estado.perfil.comedorId);
      else if (this.filtros.comedorId) q.set('comedorId', this.filtros.comedorId);
      const resp = await Api.get('/api/beneficiarios?' + q);
      vaciar(lista);
      if (!resp.ok) { aviso(Api.mensajeError(resp), 'danger'); return; }
      const activos = resp.datos.contenido.filter(b => b.activo);
      lista.append(h('option', { value: '' }, activos.length ? 'Elige a la persona (' + activos.length + ')' : 'No se encontraron personas'));
      activos.forEach(b => lista.append(h('option', { value: b.id }, b.nombreCompleto + ' - ' + b.dniEnmascarado)));
    };
    buscar.addEventListener('keydown', e => { if (e.key === 'Enter') { e.preventDefault(); buscarPersonas(); } });

    const registrar = async () => {
      if (!lista.value) { aviso('Primero busca y elige a la persona.', 'warning'); return; }
      const resp = await Api.post('/api/raciones', { beneficiarioId: Number(lista.value), tipo: tipo.value, fecha: this.filtros.fecha || null });
      if (resp.ok) { aviso('Racion registrada.'); irA('raciones'); } else aviso(Api.mensajeError(resp), 'danger');
    };

    return h('div', { class: 'tarjeta p-3 mb-3' }, h('h2', { class: 'h5' }, 'Registrar una racion'),
      h('div', { class: 'row g-2' },
        h('div', { class: 'col-12 col-md-4' }, buscar),
        h('div', { class: 'col-12 col-md-2' }, boton('Buscar', buscarPersonas, 'btn-suave w-100')),
        h('div', { class: 'col-12 col-md-3' }, lista),
        h('div', { class: 'col-6 col-md-2' }, tipo),
        h('div', { class: 'col-6 col-md-1' }, boton('Dar', registrar, 'btn-principal w-100'))));
  },
  async anular(r) {
    if (!confirm('Anular la racion de ' + r.beneficiarioNombre + '?')) return;
    const resp = await Api.del('/api/raciones/' + r.id);
    if (resp.ok) { aviso('Racion anulada.'); irA('raciones'); } else aviso(Api.mensajeError(resp), 'danger');
  }
};

vistas.insumos = {
  titulo: 'Insumos', roles: ['ADMIN', 'RESPONSABLE', 'CONSULTA'],
  filtros: { comedorId: '' },
  async mostrar() {
    const f = this.filtros;
    const q = new URLSearchParams();
    if (f.comedorId && veTodosLosComedores()) q.set('comedorId', f.comedorId);
    const resp = await Api.get('/api/insumos?' + q);
    if (!resp.ok) { poner(h('p', { class: 'text-danger' }, Api.mensajeError(resp))); return; }
    poner(
      titulo('Insumos de cocina', puedeEscribir() ? boton('Nuevo insumo', () => this.formulario(null), 'btn-principal') : null),
      veTodosLosComedores() ? h('div', { class: 'row g-2 mb-3' }, h('div', { class: 'col-12 col-md-5' }, selectorComedor(f.comedorId, v => { f.comedorId = v; irA('insumos'); }))) : null,
      h('div', { class: 'tarjeta p-3' }, tabla([
        { titulo: 'Insumo', valor: i => i.nombre },
        { titulo: 'Stock', valor: i => i.stock + ' ' + i.unidad },
        { titulo: 'Minimo', valor: i => i.stockMinimo + ' ' + i.unidad },
        { titulo: 'Estado', valor: i => i.bajoStock ? insignia('Por acabarse', 'insignia-pendiente') : insignia('Suficiente', 'insignia-activo') },
        { titulo: 'Comedor', valor: i => i.comedorNombre },
        { titulo: 'Acciones', valor: i => puedeEscribir() ? h('div', { class: 'd-flex gap-1' }, boton('Editar', () => this.formulario(i)), boton('Eliminar', () => this.eliminar(i))) : '' }
      ], resp.datos, 'No hay insumos registrados.')));
  },
  formulario(i) {
    const campos = [];
    if (!i && esAdmin()) campos.push({ nombre: 'comedorId', etiqueta: 'Comedor', tipo: 'select', requerido: true, vacio: 'Elige un comedor',
      opciones: estado.comedores.map(c => ({ valor: c.id, texto: c.nombre })) });
    campos.push({ nombre: 'nombre', etiqueta: 'Insumo', requerido: true, max: 100 },
      { nombre: 'unidad', etiqueta: 'Unidad (kg, litros, unidades...)', requerido: true, max: 20 },
      { nombre: 'stock', etiqueta: 'Stock actual', tipo: 'number', requerido: true, min: 0, step: '0.01' },
      { nombre: 'stockMinimo', etiqueta: 'Stock minimo (avisa cuando se llegue a este valor)', tipo: 'number', requerido: true, min: 0, step: '0.01' });
    abrirFormulario({ titulo: i ? 'Editar insumo' : 'Nuevo insumo', campos, valores: i || {},
      alGuardar: async d => {
        const cuerpo = { comedorId: d.comedorId ? Number(d.comedorId) : null, nombre: d.nombre, unidad: d.unidad,
          stock: Number(d.stock), stockMinimo: Number(d.stockMinimo) };
        const resp = i ? await Api.put('/api/insumos/' + i.id, cuerpo) : await Api.post('/api/insumos', cuerpo);
        const r = resultado(resp, i ? 'Insumo actualizado.' : 'Insumo creado.');
        if (!r) irA('insumos');
        return r;
      } });
  },
  async eliminar(i) {
    if (!confirm('Eliminar el insumo ' + i.nombre + '?')) return;
    const resp = await Api.del('/api/insumos/' + i.id);
    if (resp.ok) { aviso('Insumo eliminado.'); irA('insumos'); } else aviso(Api.mensajeError(resp), 'danger');
  }
};

vistas.comedores = {
  titulo: 'Comedores', roles: ['ADMIN', 'RESPONSABLE', 'CONSULTA'],
  async mostrar() {
    await cargarComedores();
    poner(
      titulo('Comedores populares', esAdmin() ? boton('Nuevo comedor', () => this.formulario(null), 'btn-principal') : null),
      h('div', { class: 'tarjeta p-3' }, tabla([
        { titulo: 'Nombre', valor: c => c.nombre },
        { titulo: 'Direccion', valor: c => c.direccion },
        { titulo: 'Distrito', valor: c => c.distrito },
        { titulo: 'Capacidad', valor: c => c.capacidad },
        { titulo: 'Estado', valor: c => c.activo ? insignia('Activo', 'insignia-activo') : insignia('Inactivo', 'insignia-inactivo') },
        { titulo: 'Acciones', valor: c => esAdmin() ? h('div', { class: 'd-flex gap-1' }, boton('Editar', () => this.formulario(c)), boton('Eliminar', () => this.eliminar(c))) : '' }
      ], estado.comedores, 'No hay comedores registrados.')));
  },
  formulario(c) {
    abrirFormulario({ titulo: c ? 'Editar comedor' : 'Nuevo comedor', valores: c || { activo: true, capacidad: 50 }, campos: [
      { nombre: 'nombre', etiqueta: 'Nombre del comedor', requerido: true, max: 120 },
      { nombre: 'direccion', etiqueta: 'Direccion', requerido: true, max: 200 },
      { nombre: 'distrito', etiqueta: 'Distrito', requerido: true, max: 60 },
      { nombre: 'capacidad', etiqueta: 'Capacidad (personas)', tipo: 'number', requerido: true, min: 1, step: '1' },
      { nombre: 'activo', etiqueta: 'Comedor activo', tipo: 'checkbox' }],
      alGuardar: async d => {
        const cuerpo = { nombre: d.nombre, direccion: d.direccion, distrito: d.distrito, capacidad: Number(d.capacidad), activo: d.activo };
        const resp = c ? await Api.put('/api/comedores/' + c.id, cuerpo) : await Api.post('/api/comedores', cuerpo);
        const r = resultado(resp, c ? 'Comedor actualizado.' : 'Comedor creado.');
        if (!r) irA('comedores');
        return r;
      } });
  },
  async eliminar(c) {
    if (!confirm('Eliminar el comedor ' + c.nombre + '?')) return;
    const resp = await Api.del('/api/comedores/' + c.id);
    if (resp.ok) { aviso('Comedor eliminado.'); irA('comedores'); } else aviso(Api.mensajeError(resp), 'danger');
  }
};

vistas.usuarios = {
  titulo: 'Usuarios', roles: ['ADMIN'],
  async mostrar() {
    const resp = await Api.get('/api/admin/usuarios');
    if (!resp.ok) { poner(h('p', { class: 'text-danger' }, Api.mensajeError(resp))); return; }
    const pendientes = resp.datos.filter(u => u.estado === 'PENDIENTE').length;
    poner(titulo('Usuarios', boton('Nuevo usuario', () => this.formularioNuevo(), 'btn-principal')),
      pendientes ? h('div', { class: 'alert alert-warning' }, 'Hay ' + pendientes + ' cuenta(s) pendiente(s) de aprobacion.') : null,
      h('div', { class: 'tarjeta p-3' }, tabla([
        { titulo: 'Usuario', valor: u => h('div', {}, h('strong', {}, u.usuario), h('div', { class: 'small text-muted' }, u.nombreCompleto)) },
        { titulo: 'Rol', valor: u => nombreDe(ROLES, u.rol) },
        { titulo: 'Comedor', valor: u => u.comedorNombre || '-' },
        { titulo: 'Estado', valor: u => [insignia(nombreDe(ESTADOS, u.estado), 'insignia-' + u.estado.toLowerCase()), u.bloqueado ? [' ', insignia('Bloqueado', 'bg-danger')] : ''] },
        { titulo: 'Ultimo acceso', valor: u => fmtFecha(u.ultimoAcceso) || 'Nunca' },
        { titulo: 'Acciones', valor: u => h('div', { class: 'd-flex flex-wrap gap-1' },
            u.estado === 'PENDIENTE' ? boton('Aprobar', () => this.editar(u, true), 'btn-principal btn-sm') : null,
            boton('Editar', () => this.editar(u, false)),
            u.bloqueado ? boton('Desbloquear', () => this.desbloquear(u)) : null,
            boton('Nueva clave', () => this.resetClave(u))) }
      ], resp.datos)));
  },
  camposRolComedor() {
    return [
      { nombre: 'rol', etiqueta: 'Rol', tipo: 'select', requerido: true, opciones: opciones(ROLES) },
      { nombre: 'comedorId', etiqueta: 'Comedor (obligatorio para el responsable)', tipo: 'select', vacio: 'Sin comedor',
        opciones: estado.comedores.map(c => ({ valor: c.id, texto: c.nombre })) }];
  },
  formularioNuevo() {
    abrirFormulario({ titulo: 'Nuevo usuario', campos: [
      { nombre: 'nombreCompleto', etiqueta: 'Nombre completo', requerido: true, max: 120 },
      { nombre: 'correo', etiqueta: 'Correo electronico', tipo: 'email', requerido: true, max: 120 },
      { nombre: 'usuario', etiqueta: 'Usuario', requerido: true, max: 30, ayuda: '4 a 30 caracteres: letras, numeros, punto, guion.' },
      { nombre: 'password', etiqueta: 'Contrasena inicial', tipo: 'password', requerido: true, max: 72, autocomplete: 'new-password', mostrarReglas: true },
      ...this.camposRolComedor()],
      alGuardar: async d => {
        const r = resultado(await Api.post('/api/admin/usuarios', { ...d, comedorId: d.comedorId ? Number(d.comedorId) : null }), 'Usuario creado.');
        if (!r) irA('usuarios');
        return r;
      } });
  },
  editar(u, aprobar) {
    abrirFormulario({ titulo: aprobar ? 'Aprobar a ' + u.usuario : 'Editar a ' + u.usuario,
      valores: { rol: u.rol, comedorId: u.comedorId, estado: aprobar ? 'ACTIVO' : u.estado },
      campos: [...this.camposRolComedor(), { nombre: 'estado', etiqueta: 'Estado', tipo: 'select', requerido: true, opciones: opciones(ESTADOS) }],
      alGuardar: async d => {
        const r = resultado(await Api.put('/api/admin/usuarios/' + u.id, { rol: d.rol, estado: d.estado, comedorId: d.comedorId ? Number(d.comedorId) : null }), 'Usuario actualizado.');
        if (!r) irA('usuarios');
        return r;
      } });
  },
  async desbloquear(u) {
    const resp = await Api.post('/api/admin/usuarios/' + u.id + '/desbloquear');
    if (resp.ok) { aviso('Cuenta desbloqueada.'); irA('usuarios'); } else aviso(Api.mensajeError(resp), 'danger');
  },
  resetClave(u) {
    abrirFormulario({ titulo: 'Nueva clave para ' + u.usuario, guardar: 'Cambiar clave', campos: [
      { nombre: 'nueva', etiqueta: 'Contrasena nueva', tipo: 'password', requerido: true, max: 72, autocomplete: 'new-password', mostrarReglas: true, usuario: u.usuario }],
      alGuardar: async d => resultado(await Api.post('/api/admin/usuarios/' + u.id + '/reset-password', { nueva: d.nueva }), 'Clave restablecida. Entregasela por un medio seguro.') });
  }
};

vistas.auditoria = {
  titulo: 'Auditoria', roles: ['ADMIN'],
  filtros: { accion: '', pagina: 0 },
  async mostrar() {
    const f = this.filtros;
    const q = new URLSearchParams({ pagina: f.pagina, tamano: 15 });
    if (f.accion) q.set('accion', f.accion);
    const resp = await Api.get('/api/admin/auditoria?' + q);
    if (!resp.ok) { poner(h('p', { class: 'text-danger' }, Api.mensajeError(resp))); return; }

    const filtro = h('input', { class: 'form-control', type: 'search', placeholder: 'Filtrar por accion, ej. LOGIN_FALLIDO', 'aria-label': 'Filtrar por accion', maxlength: 40 });
    filtro.value = f.accion;
    filtro.addEventListener('keydown', e => { if (e.key === 'Enter') { f.accion = filtro.value.trim().toUpperCase(); f.pagina = 0; irA('auditoria'); } });
    const resultadoVerificacion = h('div', { class: 'mt-3', 'aria-live': 'polite' });

    poner(titulo('Bitacora de auditoria', boton('Verificar integridad', async () => {
        const v = await Api.get('/api/admin/auditoria/verificar');
        vaciar(resultadoVerificacion);
        if (!v.ok) { resultadoVerificacion.append(h('div', { class: 'alert alert-danger' }, Api.mensajeError(v))); return; }
        resultadoVerificacion.append(v.datos.valida
          ? h('div', { class: 'alert alert-success' }, 'Integridad correcta: se revisaron ' + v.datos.registrosRevisados + ' registros y la cadena de huellas esta completa.')
          : h('div', { class: 'alert alert-danger' }, 'ALERTA: se detecto una alteracion en el registro n.º ' + v.datos.primerRegistroAlterado + '.'));
      }, 'btn-principal')),
      resultadoVerificacion,
      h('div', { class: 'row g-2 mb-3' }, h('div', { class: 'col-12 col-md-6' }, filtro)),
      h('div', { class: 'tarjeta p-3' }, tabla([
        { titulo: 'N.º', valor: a => a.id },
        { titulo: 'Fecha', valor: a => fmtFecha(a.fecha) },
        { titulo: 'Usuario', valor: a => a.usuario },
        { titulo: 'Accion', valor: a => a.accion },
        { titulo: 'Objeto', valor: a => a.entidad ? a.entidad + (a.entidadId ? ' #' + a.entidadId : '') : '' },
        { titulo: 'Detalle', valor: a => a.detalle || '' },
        { titulo: 'IP', valor: a => a.ip || '' }
      ], resp.datos.contenido, 'No hay registros.'), paginacion(resp.datos, n => { f.pagina = n; irA('auditoria'); })));
  }
};

vistas.cuenta = {
  titulo: 'Mi cuenta', roles: ['ADMIN', 'RESPONSABLE', 'CONSULTA'],
  async mostrar() {
    const p = estado.perfil;
    poner(titulo('Mi cuenta'),
      h('div', { class: 'tarjeta p-3 mb-3' },
        h('p', { class: 'mb-1' }, h('strong', {}, 'Usuario: '), p.usuario),
        h('p', { class: 'mb-1' }, h('strong', {}, 'Nombre: '), p.nombreCompleto),
        h('p', { class: 'mb-1' }, h('strong', {}, 'Rol: '), nombreDe(ROLES, p.rol)),
        h('p', { class: 'mb-0' }, h('strong', {}, 'Comedor: '), p.comedorNombre || 'No aplica')),
      h('div', { class: 'tarjeta p-3' }, h('h2', { class: 'h5' }, 'Cambiar mi contrasena'),
        boton('Cambiar contrasena', () => abrirFormulario({ titulo: 'Cambiar contrasena', guardar: 'Cambiar', campos: [
          { nombre: 'actual', etiqueta: 'Contrasena actual', tipo: 'password', requerido: true, max: 72, autocomplete: 'current-password' },
          { nombre: 'nueva', etiqueta: 'Contrasena nueva', tipo: 'password', requerido: true, max: 72, autocomplete: 'new-password', mostrarReglas: true, usuario: p.usuario }],
          alGuardar: async d => resultado(await Api.post('/api/auth/cambiar-password', d), 'Contrasena cambiada.') }), 'btn-principal')));
  }
};

// ---------------------------------------------------------------- navegacion


function construirMenu() {
  const menu = document.getElementById('menu');
  vaciar(menu);
  for (const [clave, v] of Object.entries(vistas)) {
    if (!v.roles.includes(estado.perfil.rol)) continue;
    menu.append(h('a', { href: '#' + clave, 'data-vista': clave },
      h('span', { class: 'ico', 'aria-hidden': 'true' }, icono(clave)), h('span', {}, v.titulo)));
  }
}

async function irA(nombre) {
  if (!vistas[nombre] || !vistas[nombre].roles.includes(estado.perfil.rol)) nombre = 'resumen';
  document.querySelectorAll('#menu a').forEach(a => a.classList.toggle('activo', a.dataset.vista === nombre));
  if (window.location.hash !== '#' + nombre) history.replaceState(null, '', '#' + nombre);
  vaciar(contenedor);
  await vistas[nombre].mostrar();
}

async function iniciar() {
  estado.modal = new bootstrap.Modal(document.getElementById('modalForm'));

  // La primera llamada tambien deja lista la cookie del token CSRF
  const resp = await Api.get('/api/auth/yo');
  if (!resp.ok) { window.location.href = 'login.html'; return; }
  estado.perfil = resp.datos;

  document.getElementById('quienSoy').textContent = estado.perfil.usuario + ' (' + nombreDe(ROLES, estado.perfil.rol) + ')';
  document.getElementById('btnSalir').addEventListener('click', async () => {
    await Api.pedir('POST', '/api/auth/logout', undefined, { sinRedireccion: true });
    window.location.href = 'login.html?salio=1';
  });

  await cargarComedores();
  construirMenu();
  window.addEventListener('hashchange', () => irA(window.location.hash.slice(1)));
  irA(window.location.hash.slice(1) || 'resumen');
}

iniciar();
