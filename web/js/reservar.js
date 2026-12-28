/* Reservar en pocos toques (WEB-RF-40). Con el enlace del bot (?r=…) la cita entra directo a la agenda;
   sin él, se termina mandando un WhatsApp ya escrito, y el bot la anota igual. */
(function () {
  'use strict';
  var raiz = document.getElementById('reserva'), paso = document.getElementById('paso'), volver = document.getElementById('volver');
  var BOT = raiz.getAttribute('data-bot'), WA = raiz.getAttribute('data-wa'), CLAVE = 'sentirse_reserva';
  var traido = /[?&]r=([0-9]+-[0-9a-f]+)/.exec(location.search), codigo = traido ? traido[1] : '';
  try { if (codigo) sessionStorage.setItem(CLAVE, codigo); else codigo = sessionStorage.getItem(CLAVE) || ''; } catch (e) { /* sin memoria: vale el de la dirección */ }
  if (traido && history.replaceState) history.replaceState(null, '', location.pathname);  // el enlace propio no queda a la vista

  var MOTIVOS = ['Piso pélvico', 'Facial', 'Bajar de peso o corporal', 'Dolor o rehabilitación', 'Quiero que me orienten'];
  var datos = { nombre: '', telefono: '', cita: null, dias: [] }, elegido = {}, pila = [], enviando = false;

  function pedir(ruta, cuerpo) {
    var control = window.AbortController ? new AbortController() : null;
    var reloj = setTimeout(function () { if (control) control.abort(); }, cuerpo ? 45000 : 30000);
    var op = cuerpo ? { method: 'POST', headers: { 'Content-Type': 'text/plain' }, body: JSON.stringify(cuerpo) } : {};
    if (control) op.signal = control.signal;
    return fetch(BOT + ruta, op).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (d) { clearTimeout(reloj); return { estado: r.status, d: d }; });
    }, function (e) { clearTimeout(reloj); throw e; });
  }
  function el(tag, clase, texto) { var e = document.createElement(tag); if (clase) e.className = clase; if (texto) e.textContent = texto; return e; }
  function wa(texto) { return 'https://wa.me/' + WA + '?text=' + encodeURIComponent(texto); }
  function sedeLinda(s) {
    var x = s.toLowerCase();
    return x.indexOf('top') >= 0 ? 'Top Center' : x.indexOf('incor') >= 0 ? 'Clínica INCOR' : x.indexOf('cies') >= 0 ? 'CIES Regional' : s;
  }
  function mayus(t) { return t.charAt(0).toUpperCase() + t.slice(1); }

  // ---------- pantallas ----------
  function mostrar(pantalla, avance, sinHistoria) {
    if (!sinHistoria) pila.push([pantalla, avance]);
    paso.textContent = '';
    raiz.querySelector('.avance i').style.width = avance + '%';
    volver.hidden = pila.length < 2;
    pantalla();
    var h = paso.querySelector('h1');
    if (h) { h.tabIndex = -1; h.focus({ preventScroll: true }); }
    window.scrollTo(0, 0);
  }
  volver.addEventListener('click', function () { if (enviando) return; pila.pop(); var p = pila[pila.length - 1]; mostrar(p[0], p[1], true); });
  function titulo(t, sub) { paso.appendChild(el('h1', '', t)); if (sub) paso.appendChild(el('p', 'suave', sub)); }
  function opciones(clase, lista, alTocar) {
    var caja = el('div', 'opciones ' + clase);
    lista.forEach(function (o) {
      var b = el('button', 'opcion'); b.type = 'button';
      if (o.grande) { b.appendChild(document.createTextNode(o.texto)); b.appendChild(el('strong', '', o.grande)); b.appendChild(document.createTextNode(o.abajo)); b.setAttribute('aria-label', o.voz); }
      else { b.textContent = o.texto; if (o.chico) b.appendChild(el('small', '', o.chico)); }
      b.addEventListener('click', function () { alTocar(o.valor); });
      caja.appendChild(b);
    });
    paso.appendChild(caja);
  }
  function botonWa(texto, mensaje) {
    var a = el('a', 'principal', texto); a.href = wa(mensaje); a.rel = 'noopener'; paso.appendChild(a);
  }

  function yaTiene() {
    var c = datos.cita;
    titulo((datos.nombre ? 'Hola, ' + datos.nombre + '. Ya' : 'Ya') + ' tienes una cita');
    var r = el('div', 'resumen'); r.appendChild(el('strong', '', mayus(c.dia) + ', ' + c.hora)); r.appendChild(document.createTextNode(sedeLinda(c.sede))); paso.appendChild(r);
    opciones('', [{ texto: 'Cambiar el día o la hora', valor: 1 }], function () { elegido.cambiar = true; mostrar(sedes, 30); });
  }
  function motivos() {
    titulo((datos.nombre ? 'Hola, ' + datos.nombre + '. ' : '') + '¿Qué quieres atenderte?', 'Reservar toma menos de un minuto.');
    opciones('', MOTIVOS.map(function (m) { return { texto: m, valor: m }; }), function (m) { elegido.motivo = m; mostrar(sedes, 30); });
  }
  function sedes() {
    var vistas = [];
    datos.dias.forEach(function (d) { if (!vistas.some(function (v) { return v.sede === d.sede; })) vistas.push(d); });
    vistas.sort(function (a, b) { return (/top/i.test(b.sede) ? 1 : 0) - (/top/i.test(a.sede) ? 1 : 0); });
    titulo('¿En qué consultorio?');
    opciones('', vistas.map(function (d) { return { texto: sedeLinda(d.sede), chico: 'Próximo lugar: ' + d.dia + ', ' + d.horas[0], valor: d.sede }; }),
      function (s) { elegido.sede = s; mostrar(dias, 50); });
  }
  function dias() {
    titulo('¿Qué día?', sedeLinda(elegido.sede));
    opciones('dias', datos.dias.filter(function (d) { return d.sede === elegido.sede; }).map(function (d) {
      var p = d.dia.split(' ');  // «martes 29 de diciembre»
      return { texto: mayus(p[0]), grande: p[1], abajo: p[3] || '', voz: d.dia, valor: d };
    }), function (d) { elegido.dia = d; mostrar(horas, 70); });
  }
  function horas() {
    titulo('¿A qué hora?', mayus(elegido.dia.dia) + ', en ' + sedeLinda(elegido.sede));
    opciones('horas', elegido.dia.horas.map(function (h) { return { texto: h, valor: h }; }), function (h) { elegido.hora = h; mostrar(formulario, 90); });
  }
  function campo(form, texto, nombre, extra, ayuda) {
    var l = el('label', '', texto); if (ayuda) l.appendChild(el('span', '', ayuda));
    var i = el('input'); i.name = nombre; Object.keys(extra).forEach(function (k) { i.setAttribute(k, extra[k]); });
    if (elegido[nombre]) i.value = elegido[nombre];
    i.addEventListener('input', function () { elegido[nombre] = i.value; });
    l.appendChild(i); form.appendChild(l); return i;
  }
  function formulario() {
    titulo('Tus datos');
    var r = el('div', 'resumen'); r.appendChild(el('strong', '', mayus(elegido.dia.dia) + ', ' + elegido.hora)); r.appendChild(document.createTextNode(sedeLinda(elegido.sede))); paso.appendChild(r);
    var f = el('form'); f.noValidate = true;
    if (!elegido.nombre) elegido.nombre = datos.nombre;
    campo(f, 'Nombre', 'nombre', { autocomplete: 'given-name', maxlength: 40 });
    campo(f, 'Apellido', 'apellido', { autocomplete: 'family-name', maxlength: 40 });
    if (codigo) { var t = campo(f, 'WhatsApp', 'telefono', { readonly: '' }, 'Es el número desde el que nos escribiste.'); t.value = '••• •• ' + datos.telefono; }
    campo(f, 'Correo electrónico', 'correo', { type: 'email', autocomplete: 'email', maxlength: 120 }, 'Opcional');
    var a = el('label', 'acepta'), c = el('input'); c.type = 'checkbox'; c.checked = !!elegido.acepta;
    c.addEventListener('change', function () { elegido.acepta = c.checked; });
    var s = el('div', '', 'Acepto los '), b = el('button', 'enlace', 'términos y condiciones'); b.type = 'button';
    b.addEventListener('click', function (e) { e.preventDefault(); var d = document.getElementById('terminos'); if (d.showModal) d.showModal(); else d.setAttribute('open', ''); });
    s.appendChild(b); a.appendChild(c); a.appendChild(s); f.appendChild(a);
    var error = el('p', 'error'); error.setAttribute('role', 'alert'); f.appendChild(error);
    var enviar = el('button', 'principal', codigo ? 'Reservar mi cita' : 'Terminar en WhatsApp'); enviar.type = 'submit'; f.appendChild(enviar);
    f.addEventListener('submit', function (e) { e.preventDefault(); mandar(error, enviar); });
    paso.appendChild(f);
  }

  // ---------- mandar ----------
  var FALTA = {
    falta_nombre: 'Escribe tu nombre y tu apellido.', correo: 'Revisa el correo, o déjalo vacío.', falta_aceptar: 'Marca que aceptas los términos y condiciones.',
    muchos_intentos: 'Fueron muchos intentos seguidos. Escríbenos por WhatsApp y te ayudamos.', no_disponible: 'No pudimos reservar aquí. Escríbenos por WhatsApp.',
    menos_de_24_horas: 'Faltan menos de 24 horas para tu cita: para cambiarla, escríbenos por WhatsApp.'
  };
  function mandar(error, boton) {
    if (enviando) return;
    var n = (elegido.nombre || '').trim(), ap = (elegido.apellido || '').trim(), correo = (elegido.correo || '').trim();
    error.textContent = n.length < 2 || ap.length < 2 ? FALTA.falta_nombre : correo && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(correo) ? FALTA.correo : !elegido.acepta ? FALTA.falta_aceptar : '';
    if (error.textContent) return;
    if (!codigo) { location.href = wa(mensaje(n + ' ' + ap)); return; }
    enviando = true; boton.disabled = true; boton.textContent = 'Reservando…';
    pedir('/reserva/' + codigo, {
      turno: elegido.dia.fecha + 'T' + elegido.hora + '|' + elegido.sede, nombre: n, apellido: ap, correo: correo, motivo: elegido.motivo || '', acepta: true, cambiar: !!elegido.cambiar
    }).then(function (r) {
      enviando = false;
      if (r.d.ok) { pila = []; mostrar(function () { listo(r.d); }, 100); return; }
      boton.disabled = false; boton.textContent = 'Reservar mi cita';
      if (r.d.motivo === 'ya_tiene') { datos.cita = r.d.cita; pila = []; mostrar(yaTiene, 10); return; }
      if (['ocupado', 'muy_pronto', 'turno_invalido', 'dia_bloqueado'].indexOf(r.d.motivo) >= 0) { otraHora(); return; }
      error.textContent = FALTA[r.d.motivo] || 'No se pudo reservar. Prueba otra vez o escríbenos por WhatsApp.';
    }).catch(function () {  // no se sabe si llegó: al volver a cargar se ve la cita, si entró
      enviando = false; boton.disabled = false; boton.textContent = 'Reservar mi cita';
      error.textContent = 'No tuvimos respuesta. Revisa tu WhatsApp: si no te llegó la confirmación, prueba otra vez.';
    });
  }
  function otraHora() {
    pedir('/reserva/' + codigo).then(function (r) { if (r.estado === 200) datos.dias = r.d.dias; }).catch(function () {}).then(function () {
      pila = [[sedes, 30]];
      mostrar(function () { titulo('Esa hora se acaba de ocupar', 'Elige otra, tus datos siguen guardados.'); opciones('', [{ texto: 'Ver las horas libres', valor: 1 }], function () { pila = []; mostrar(sedes, 30); }); }, 30, true);
      volver.hidden = true;
    });
  }
  function mensaje(completo) {
    var d = elegido.dia;
    return ['Hola, soy ' + completo + '. Vi la página web y quiero reservar:', '• ' + (elegido.motivo || 'Una valoración con la doctora'), 'Sede: ' + elegido.sede + '.',
      'Día y hora: ' + d.dia + ' (' + d.fecha.split('-').reverse().join('/') + ') a las ' + elegido.hora + '.'].join('\n');
  }
  function listo(r) {
    titulo(r.confirmada ? '¡Tu cita quedó agendada!' : '¡Recibimos tu reserva!');
    var c = el('div', 'resumen'); c.appendChild(el('strong', '', mayus(r.cita.dia) + ', ' + r.cita.hora)); c.appendChild(document.createTextNode(sedeLinda(r.cita.sede))); paso.appendChild(c);
    paso.appendChild(el('p', '', (r.confirmada ? '' : 'Te la confirmamos por WhatsApp. ') + (r.whatsapp ? 'Te acabamos de escribir con los detalles y cómo llegar.' : 'Escríbenos para mandarte los detalles y cómo llegar.')));
    botonWa('Ir a WhatsApp', r.whatsapp ? '' : 'Hola, acabo de reservar en la página para el ' + r.cita.dia + ' a las ' + r.cita.hora + '.');
  }
  function sinHoras(titular) {
    titulo(titular, 'Escríbenos y te buscamos un lugar.'); botonWa('Escribir por WhatsApp', 'Hola, quiero agendar una cita con la doctora');
  }

  document.getElementById('cerrar-terminos').addEventListener('click', function () { var d = document.getElementById('terminos'); if (d.close) d.close(); else d.removeAttribute('open'); });

  function empezar(intento) {
    pedir(codigo ? '/reserva/' + codigo : '/horas').then(function (r) {
      if (codigo && r.estado === 404) { codigo = ''; try { sessionStorage.removeItem(CLAVE); } catch (e) { /* nada que borrar */ } return empezar(0); }
      if (r.estado !== 200) throw new Error('bot');
      datos = { nombre: r.d.nombre || '', telefono: r.d.telefono || '', cita: r.d.cita || null, dias: r.d.dias || [] };
      if (!datos.dias.length) mostrar(function () { sinHoras('Por ahora no hay horas libres'); }, 0);
      else if (datos.cita) mostrar(yaTiene, 10);
      else mostrar(motivos, 10);
    }).catch(function () {
      if (intento < 1) return setTimeout(function () { empezar(intento + 1); }, 1500);
      mostrar(function () { sinHoras('No pudimos cargar las horas'); }, 0);
    });
  }
  empezar(0);
})();
