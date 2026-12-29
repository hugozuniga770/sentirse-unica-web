/* Sentirse Única: menú, animaciones, detalle de tratamientos y «Mi reserva» (se envía por WhatsApp).
   Si la página trae <meta name="sentirse-api" content="https://…">, además:
   · actualiza precios con /api/tratamientos (si la API tarda más de 4 s, se queda con lo impreso);
   · guarda una copia de cada reserva en /api/reservas (sendBeacon, no frena la apertura de WhatsApp). */
(function () {
  var WA = '59175013150';
  var CLAVE = 'sentirse_reserva_v2';
  var datos = {};
  var nodo = document.getElementById('datos-tratamientos');
  if (nodo) { try { datos = JSON.parse(nodo.textContent); } catch (e) { datos = {}; } }
  var metaApi = document.querySelector('meta[name="sentirse-api"]');
  var API = ((metaApi && metaApi.getAttribute('content')) || '').replace(/\/+$/, '');

  // ---------- API (opcional) ----------
  function copiaReserva(cuerpo) {
    if (!API) return;
    var json = JSON.stringify(cuerpo);
    try {
      if (navigator.sendBeacon && navigator.sendBeacon(API + '/api/reservas', new Blob([json], { type: 'text/plain;charset=UTF-8' }))) return;
      fetch(API + '/api/reservas', { method: 'POST', body: json, headers: { 'Content-Type': 'text/plain;charset=UTF-8' }, keepalive: true, mode: 'cors' }).catch(function () {});
    } catch (e) {}
  }
  function sincronizarPrecios() {
    if (!API || !window.fetch) return;
    var control = window.AbortController ? new AbortController() : null;
    var reloj = setTimeout(function () { if (control) control.abort(); }, 4000);
    fetch(API + '/api/tratamientos', control ? { signal: control.signal } : {})
      .then(function (r) { return r.ok ? r.json() : []; })
      .then(function (lista) {
        lista.forEach(function (t) {
          var d = datos[t.id]; if (!d) return;
          var precio = t.precio || null;
          if (d.precio === precio) return;
          d.precio = precio; d.wa = t.whatsapp || d.wa;
          d.nota = t.nota || (precio ? '' : 'Se cotiza en tu valoración.');
          document.querySelectorAll('[data-precio-de="' + t.id + '"]').forEach(function (el) {
            el.classList.toggle('cotizar', !precio);
            el.textContent = precio || 'Según valoración';
            var small = document.createElement('small');
            small.textContent = precio ? t.notaCorta : 'la doctora te da el precio';
            el.appendChild(small);
          });
        });
        pintar();
      })
      .catch(function () {})
      .then(function () { clearTimeout(reloj); });
  }

  // ---------- reserva guardada en este navegador ----------
  var memoria = [];
  function leer() { try { return JSON.parse(localStorage.getItem(CLAVE)) || memoria; } catch (e) { return memoria; } }
  function guardar(lista) { memoria = lista; try { localStorage.setItem(CLAVE, JSON.stringify(lista)); } catch (e) {} pintar(); }
  function tiene(id) { return leer().some(function (x) { return x.id === id; }); }
  function agregar(id) {
    var t = datos[id]; if (!t || tiene(id)) { abrirPanel(); return; }
    var lista = leer(); lista.push({ id: id, nombre: t.nombre, precio: t.precio || '' }); guardar(lista);
    avisar('«' + t.nombre + '» se agregó a tu reserva');
  }
  function quitar(id) { guardar(leer().filter(function (x) { return x.id !== id; })); }

  // ---------- pintar contador, lista y botones ----------
  function pintar() {
    var lista = leer();
    document.querySelectorAll('[data-contador]').forEach(function (el) { el.textContent = lista.length; });
    document.querySelectorAll('[data-agregar]').forEach(function (b) {
      var si = tiene(b.getAttribute('data-agregar'));
      b.classList.toggle('agregado', si);
      if (b.classList.contains('boton-agregar')) { b.textContent = si ? '✓' : '+'; b.setAttribute('aria-label', si ? 'Ya está en tu reserva' : 'Agregar a mi reserva'); }
      else { b.textContent = si ? '✓ En tu reserva' : 'Agregar a mi reserva'; }
    });
    var ul = document.getElementById('lista-reserva'); if (!ul) return;
    ul.innerHTML = '';
    if (!lista.length) { ul.innerHTML = '<li class="vacio" style="background:none;border:0;display:block">Todavía no agregaste tratamientos. Toca <strong>+</strong> en el que te interese.</li>'; }
    var total = 0, cotizar = 0;
    lista.forEach(function (x) {
      var li = document.createElement('li');
      var n = parseFloat(String(x.precio).replace(/[^0-9]/g, ''));
      if (x.precio && !isNaN(n)) total += n; else cotizar++;
      li.innerHTML = '<div><span class="nombre"></span><span class="monto"></span></div><button type="button" aria-label="Quitar">✕</button>';
      li.querySelector('.nombre').textContent = x.nombre;
      li.querySelector('.monto').textContent = x.precio ? x.precio : 'Precio según valoración';
      li.querySelector('button').addEventListener('click', function () { quitar(x.id); });
      ul.appendChild(li);
    });
    var t = document.getElementById('total-reserva');
    if (t) t.innerHTML = lista.length ? '<span>Total de referencia</span><span>' + (total ? 'Bs ' + total.toLocaleString('es-BO') : '—') + (cotizar ? ' + ' + cotizar + ' a cotizar' : '') + '</span>' : '';
  }

  // ---------- panel ----------
  var panel = document.getElementById('panel-reserva'), velo = document.getElementById('velo');
  function abrirPanel() { if (!panel) return; pedirHoras(); reconocer(); panel.classList.add('abierto'); velo.classList.add('visible'); panel.setAttribute('aria-hidden', 'false'); }
  function cerrarPanel() { if (!panel) return; panel.classList.remove('abierto'); velo.classList.remove('visible'); panel.setAttribute('aria-hidden', 'true'); }
  document.querySelectorAll('[data-abrir-reserva]').forEach(function (b) { b.addEventListener('click', abrirPanel); });
  document.querySelectorAll('[data-cerrar-reserva]').forEach(function (b) { b.addEventListener('click', cerrarPanel); });
  if (velo) velo.addEventListener('click', cerrarPanel);
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') cerrarPanel(); });

  var form = document.getElementById('form-reserva');

  // ---------- calendario: las horas libres de la agenda. Si el bot no contesta, queda el campo para escribir el día ----------
  var BOT = (panel && panel.getAttribute('data-bot')) || '';
  var calendario = document.getElementById('calendario'), diaEscrito = document.getElementById('dia-escrito');
  var libres = [], pedidas = 0, fechaVista = '', elegida = null;
  function preguntar(ruta) {
    var control = window.AbortController ? new AbortController() : null;
    var reloj = setTimeout(function () { if (control) control.abort(); }, 8000);
    return fetch(BOT + ruta, control ? { signal: control.signal } : {}).then(function (r) {
      if (!r.ok) { var e = new Error('bot'); e.codigo = r.status; throw e; }
      return r.json();
    }).then(function (d) { clearTimeout(reloj); return d; }, function (e) { clearTimeout(reloj); throw e; });  // el límite cuenta hasta terminar de leer
  }
  function pedirHoras() {
    if (!BOT || !calendario || !window.fetch || Date.now() - pedidas < 300000) return;
    pedidas = Date.now();
    preguntar('/horas').then(function (d) { libres = d.dias || []; pintarCalendario(); })
      .catch(function () { pedidas = 0; libres = []; if (form) pintarCalendario(); });  // sin horas al día, se escribe a mano
  }
  function deLaSede() {
    var clave = { 'Top Center': 'top', 'Clínica INCOR': 'incor', 'CIES Regional': 'cies' }[form.elements.sede.value] || '';
    return libres.filter(function (d) { return d.sede.toLowerCase().indexOf(clave) >= 0; });
  }
  function boton(texto, activo, alTocar, clase) {
    var b = document.createElement('button');
    b.type = 'button'; b.className = clase; b.setAttribute('aria-pressed', activo);
    b.appendChild(document.createTextNode(texto)); b.addEventListener('click', alTocar);
    return b;
  }
  function pintarCalendario() {
    var hay = deLaSede(), dias = calendario.querySelector('[data-cal=dias]'), horas = calendario.querySelector('[data-cal=horas]');
    var fechas = hay.map(function (d) { return d.fecha; }).filter(function (f, i, a) { return a.indexOf(f) === i; });
    if (elegida && !hay.some(function (d) { return d.fecha === elegida.fecha && d.sede === elegida.sede && d.horas.indexOf(elegida.hora) >= 0; })) elegida = null;
    if (fechaVista !== 'otro' && fechas.indexOf(fechaVista) < 0) fechaVista = fechas[0] || '';
    calendario.hidden = !fechas.length;
    diaEscrito.hidden = !!fechas.length && fechaVista !== 'otro';
    var corrido = dias.scrollLeft;
    dias.innerHTML = ''; horas.innerHTML = '';
    fechas.forEach(function (f) {
      var de = hay.filter(function (d) { return d.fecha === f; })[0].dia.split(' ');  // «martes 29 de diciembre»
      var b = boton(de[0].slice(0, 3), f === fechaVista, function () { fechaVista = f; elegida = null; pintarCalendario(); }, 'cal-dia');
      var n = document.createElement('strong'); n.textContent = de[1]; b.appendChild(n);
      b.appendChild(document.createTextNode((de[3] || '').slice(0, 3)));
      b.setAttribute('aria-label', de.join(' '));
      dias.appendChild(b);
    });
    if (fechas.length) dias.appendChild(boton('Otro día', fechaVista === 'otro', function () { fechaVista = 'otro'; elegida = null; pintarCalendario(); form.elements.dia.focus(); }, 'cal-dia cal-otro'));
    dias.scrollLeft = corrido;
    hay.filter(function (d) { return d.fecha === fechaVista; }).forEach(function (d) {
      var p = document.createElement('p'); p.className = 'cal-sede'; p.textContent = d.dia.charAt(0).toUpperCase() + d.dia.slice(1) + ', en ' + d.sede;
      var g = document.createElement('div'); g.className = 'cal-horas';
      d.horas.forEach(function (h) {
        var esta = !!elegida && elegida.sede === d.sede && elegida.hora === h;
        g.appendChild(boton(h, esta, function () { elegida = { fecha: d.fecha, dia: d.dia, sede: d.sede, hora: h }; pintarCalendario(); }, 'cal-hora'));
      });
      horas.appendChild(p); horas.appendChild(g);
    });
  }
  if (form && calendario) form.elements.sede.addEventListener('change', function () { fechaVista = ''; elegida = null; if (libres.length) pintarCalendario(); });

  // ---------- quien entra con su enlace personal (?yo=…, lo manda el bot): su nombre y su próxima cita, sin contraseña ----------
  var YO = 'sentirse_yo', saludo = document.getElementById('saludo'), persona = null;
  function miCodigo(nuevo) {
    try {
      if (nuevo === '') localStorage.removeItem(YO); else if (nuevo) localStorage.setItem(YO, nuevo);
      return localStorage.getItem(YO) || '';
    } catch (e) { return nuevo || ''; }
  }
  var parteSaludo = function (n) { return saludo.querySelector('[data-saludo=' + n + ']'); };
  function reconocer(codigo) {
    codigo = codigo || miCodigo();
    if (!BOT || !saludo || !window.fetch || !codigo || persona) return;
    persona = {};
    preguntar('/paciente/' + encodeURIComponent(codigo)).then(function (d) {
      persona = d;
      parteSaludo('nombre').textContent = d.nombre ? '¡Hola, ' + d.nombre + '!' : '¡Hola!';
      parteSaludo('cita').textContent = d.cita ? 'Tu próxima cita es el ' + d.cita.dia + ' a las ' + d.cita.hora + (d.cita.sede ? ' en ' + d.cita.sede : '') + '.' : 'Elige cuándo quieres venir.';
      parteSaludo('cambiar').hidden = !d.cita;
      parteSaludo('olvidar').textContent = d.nombre ? 'No soy ' + d.nombre : 'No soy yo';
      saludo.hidden = false;
      if (d.nombre && !form.elements.nombre.value) form.elements.nombre.value = d.nombre;
    }).catch(function (e) { persona = null; if (e.codigo === 404) miCodigo(''); });
  }
  if (saludo) {
    parteSaludo('olvidar').addEventListener('click', function () {
      miCodigo(''); if (persona && form.elements.nombre.value === persona.nombre) form.elements.nombre.value = '';
      persona = null; form.elements.cambiar.checked = false; saludo.hidden = true;
    });
    var traido = /[?&]yo=([0-9]+-[0-9a-f]+)/.exec(location.search);
    if (traido) {
      miCodigo(traido[1]);
      if (history.replaceState) history.replaceState(null, '', location.pathname + location.hash);  // el enlace no queda a la vista ni se comparte por error
      reconocer(traido[1]); abrirPanel();
    }
  }

  if (form) form.addEventListener('submit', function (e) {
    e.preventDefault();
    if (calendario && !calendario.hidden && !elegida && !(fechaVista === 'otro' && form.elements.dia.value.trim())) { avisar('Elige una hora, o toca «Otro día» y escríbelo'); return; }
    var lista = leer(), d = new FormData(form);
    var lineas = ['Hola, soy ' + (d.get('nombre') || '').trim() + '. Vi la página web y quiero reservar:'];
    if (lista.length) lista.forEach(function (x) { lineas.push('• ' + x.nombre + (x.precio ? ' (' + x.precio + ')' : '')); });
    else lineas.push('• Una valoración con la doctora');
    var sede = elegida ? elegida.sede : d.get('sede'), dia = (d.get('dia') || '').trim();
    lineas.push('Sede: ' + sede + '.');
    if (elegida) {
      dia = elegida.dia + ' (' + elegida.fecha.split('-').reverse().join('/') + ') a las ' + elegida.hora;
      lineas.push('Día y hora: ' + dia + '.');
    } else if (dia) lineas.push('Día que prefiero: ' + dia + '.');
    if (d.get('cambiar') && persona && persona.cita) lineas.push('Es para cambiar mi cita del ' + persona.cita.dia + ' a las ' + persona.cita.hora + '.');
    copiaReserva({ nombre: (d.get('nombre') || '').trim(), sede: sede, dia: dia, tratamientos: lista.map(function (x) { return x.id; }), origen: 'carrito' });
    window.open('https://wa.me/' + WA + '?text=' + encodeURIComponent(lineas.join('\n')), '_blank', 'noopener');
  });

  // ---------- botones agregar y detalle ----------
  document.addEventListener('click', function (e) {
    var a = e.target.closest('[data-agregar]'); if (a) { e.preventDefault(); agregar(a.getAttribute('data-agregar')); return; }
    var v = e.target.closest('[data-ver]'); if (v) { e.preventDefault(); verDetalle(v.getAttribute('data-ver')); }
  });
  var dlg = document.getElementById('detalle');
  function verDetalle(id) {
    var t = datos[id]; if (!t || !dlg) return;
    dlg.querySelector('[data-d=grupo]').textContent = t.grupo;
    dlg.querySelector('[data-d=nombre]').textContent = t.nombre;
    dlg.querySelector('[data-d=texto]').textContent = t.texto;
    var ul = dlg.querySelector('[data-d=puntos]'); ul.innerHTML = '';
    (t.puntos || []).forEach(function (p) { var li = document.createElement('li'); li.textContent = p; ul.appendChild(li); });
    dlg.querySelector('[data-d=precio]').textContent = t.precio || 'Según valoración';
    dlg.querySelector('[data-d=nota]').textContent = t.nota || '';
    dlg.querySelector('[data-d=sedes]').textContent = t.sedes ? 'Dónde: ' + t.sedes : '';
    var caja = dlg.querySelector('[data-d=videos]'); caja.innerHTML = '';
    (t.videos || []).forEach(function (v) {  // [número de TikTok, texto del botón, duración]
      var d = document.getElementById('plantilla-video').content.firstElementChild.cloneNode(true);
      d.setAttribute('data-tiktok', v[0]);
      d.querySelector('[data-v=boton]').textContent = v[1];
      d.querySelector('[data-v=duracion]').textContent = v[2];
      d.querySelector('[data-v=enlace]').href = 'https://www.tiktok.com/@sentirseunica/video/' + v[0];
      caja.appendChild(d);
    });
    dlg.querySelector('[data-d=agregar]').setAttribute('data-agregar', id);
    dlg.querySelector('[data-d=wa]').href = t.wa || ('https://wa.me/' + WA);
    pintar();
    if (dlg.showModal) dlg.showModal(); else dlg.setAttribute('open', '');
  }
  if (dlg) {
    dlg.addEventListener('close', function () { dlg.querySelector('[data-d=videos]').innerHTML = ''; });
    dlg.querySelector('.cerrar').addEventListener('click', function () { dlg.close(); });
    dlg.addEventListener('click', function (e) { if (e.target === dlg) dlg.close(); });
  }

  // ---------- videos de TikTok: el reproductor se carga al desplegar y se quita al cerrar, para que no siga sonando ----------
  document.addEventListener('toggle', function (e) {
    var d = e.target; if (!d.matches || !d.matches('details.video')) return;
    var marco = d.querySelector('.video-marco');
    marco.innerHTML = '';
    if (!d.open) return;
    document.querySelectorAll('details.video[open]').forEach(function (x) { if (x !== d) x.open = false; });  // uno a la vez
    var f = document.createElement('iframe');
    f.src = 'https://www.tiktok.com/player/v1/' + d.getAttribute('data-tiktok') + '?autoplay=1&rel=0&description=0&music_info=0';
    f.title = 'Video de la Dra. Giovanna Daza'; f.allow = 'autoplay; fullscreen; encrypted-media'; f.allowFullscreen = true;
    marco.appendChild(f);
  }, true);  // «toggle» no sube por el documento: se escucha en la captura

  // ---------- filtros (página de todos los tratamientos) ----------
  document.querySelectorAll('[data-filtro]').forEach(function (b) {
    b.addEventListener('click', function () {
      var f = b.getAttribute('data-filtro');
      document.querySelectorAll('[data-filtro]').forEach(function (x) { x.classList.toggle('activo', x === b); });
      document.querySelectorAll('[data-pilar]').forEach(function (g) { g.style.display = (f === 'todos' || g.getAttribute('data-pilar') === f) ? '' : 'none'; });
    });
  });

  // ---------- «¿Qué te gustaría tratar?» y barra del celular (página de consultorios) ----------
  document.querySelectorAll('[data-motivo]').forEach(function (b) {
    b.addEventListener('click', function () {
      var i = b.getAttribute('data-motivo');
      document.querySelectorAll('[data-motivo]').forEach(function (x) { x.setAttribute('aria-pressed', x === b); });
      document.querySelectorAll('[data-opciones]').forEach(function (o) { o.hidden = o.getAttribute('data-opciones') !== i; });
      var donde = document.getElementById('elige-donde');
      if (donde && donde.getBoundingClientRect().top > window.innerHeight * 0.6) donde.scrollIntoView({ block: 'start' });
    });
  });
  var barra = document.getElementById('barra-agendar');
  if (barra && 'IntersectionObserver' in window) {
    var textoBarra = barra.querySelector('span'), enVista = [];
    var vigia = new IntersectionObserver(function (en) {
      en.forEach(function (x) { enVista = enVista.filter(function (s) { return s !== x.target; }); if (x.isIntersecting) enVista.push(x.target); });
      var s = enVista[enVista.length - 1];
      textoBarra.textContent = s ? 'Agendar en ' + s.getAttribute('data-barra') : 'Agendar por WhatsApp';
      barra.href = s ? s.getAttribute('data-barra-wa') : '#agenda';
      if (s) { barra.target = '_blank'; barra.rel = 'noopener'; } else barra.removeAttribute('target');
    }, { rootMargin: '-45% 0px -45% 0px' });
    document.querySelectorAll('[data-barra]').forEach(function (s) { vigia.observe(s); });
    var buscador = document.getElementById('agenda');
    if (buscador) new IntersectionObserver(function (en) { barra.classList.toggle('oculta', en[0].isIntersecting); }).observe(buscador);
  }

  // ---------- «¿Dónde está la doctora?»: el consultorio de ahora o el siguiente, con la hora de Bolivia (UTC-4) ----------
  var ahora = document.getElementById('ahora');
  if (ahora) {
    var DIAS = ['domingo', 'lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado'];
    var cerrados = (ahora.getAttribute('data-cerrados') || '').split(',');
    var turnos = [];
    ahora.querySelectorAll('[data-turnos]').forEach(function (el) {
      var p = el.getAttribute('data-turnos').split(' '), h = p[1].split('-');
      p[0].split(',').forEach(function (d) { turnos.push({ dia: +d, desde: h[0], hasta: h[1], lugar: el.getAttribute('data-lugar') }); });
    });
    var porHora = turnos.slice().sort(function (a, b) { return a.desde < b.desde ? -1 : 1; });  // hoy, el que sigue; otro día, primero el consultorio principal y al lado los demás
    var parte = function (n) { return ahora.querySelector('[data-ahora="' + n + '"]'); };
    var ubicar = function () {
      var bolivia = new Date(Date.now() - 4 * 3600000), hora = bolivia.toISOString().slice(11, 16), t = null, en = 0;
      for (; en < 8 && !t; en++) {
        var fecha = new Date(bolivia.getTime() + en * 86400000);
        if (cerrados.indexOf(fecha.toISOString().slice(5, 10)) >= 0) continue;
        t = (en ? turnos : porHora).filter(function (x) { return x.dia === fecha.getUTCDay() && (en > 0 || x.hasta > hora); })[0];
        if (t) break;
      }
      ahora.hidden = !t;
      if (!t) return;
      var ya = en === 0 && t.desde <= hora;
      var dia = en === 0 ? 'hoy' : en === 1 ? 'mañana' : 'el ' + DIAS[t.dia];
      ahora.classList.toggle('abierta', ya);
      parte('lugar').textContent = ya ? 'La doctora está ahora en ' + t.lugar
        : dia.charAt(0).toUpperCase() + dia.slice(1) + ' la doctora estará en ' + t.lugar;
      var otros = en === 0 ? [] : porHora.filter(function (x) { return x.dia === t.dia && x !== t; })
        .map(function (x) { return x.lugar + ' de ' + x.desde + ' a ' + x.hasta; });
      parte('cuando').textContent = ya ? 'Hasta las ' + t.hasta
        : 'De ' + t.desde + ' a ' + t.hasta + (otros.length ? '. También en ' + otros.join(' y en ') : '');
      var wa = function (texto) { return 'https://wa.me/' + WA + '?text=' + encodeURIComponent(texto); };
      parte('reservar').href = wa('Hola, vi en la página web y quiero una cita en ' + t.lugar + ' ' + dia + ', entre las ' + t.desde + ' y las ' + t.hasta + '. ¿Qué hora me dan?');
      parte('cerca').hidden = en > 0;
      parte('cerca').href = wa('Hola, vi en la página web que la doctora ' + (ya ? 'está' : 'estará hoy') + ' en ' + t.lugar + '. Estoy cerca y quiero pasar ' + (ya ? 'ahora' : 'hoy') + '. ¿Me puede atender?');
    };
    ubicar();
    setInterval(ubicar, 60000);
  }

  // ---------- formulario de contacto ----------
  var fc = document.getElementById('formulario-cita');
  if (fc) fc.addEventListener('submit', function (e) {
    e.preventDefault(); var d = new FormData(fc);
    var partes = ['Hola, soy ' + d.get('nombre').trim() + '.', 'Me interesa: ' + d.get('tratamiento') + '.', 'Sede: ' + d.get('sede') + '.'];
    if ((d.get('dia') || '').trim()) partes.push('Prefiero: ' + d.get('dia').trim() + '.');
    if ((d.get('mensaje') || '').trim()) partes.push(d.get('mensaje').trim());
    copiaReserva({ nombre: d.get('nombre').trim(), sede: d.get('sede'), dia: (d.get('dia') || '').trim(), interes: d.get('tratamiento'), mensaje: (d.get('mensaje') || '').trim(), origen: 'formulario' });
    window.open('https://wa.me/' + WA + '?text=' + encodeURIComponent(partes.join(' ')), '_blank', 'noopener');
  });

  // ---------- menú del celular ----------
  var bm = document.querySelector('.abrir-menu'), nav = document.querySelector('.menu nav');
  if (bm && nav) bm.addEventListener('click', function () { var ab = nav.classList.toggle('abierto'); bm.setAttribute('aria-expanded', ab); });

  // ---------- aviso corto ----------
  var aviso = document.getElementById('aviso-flotante'), tAviso;
  function avisar(txt) { if (!aviso) return; aviso.textContent = txt; aviso.classList.add('visible'); clearTimeout(tAviso); tAviso = setTimeout(function () { aviso.classList.remove('visible'); }, 2600); }

  // ---------- aparecer al bajar ----------
  if ('IntersectionObserver' in window) {
    var obs = new IntersectionObserver(function (en) { en.forEach(function (x) { if (x.isIntersecting) { x.target.classList.add('visible'); obs.unobserve(x.target); } }); }, { threshold: 0.1 });
    document.querySelectorAll('.aparece').forEach(function (el) { obs.observe(el); });
  } else { document.querySelectorAll('.aparece').forEach(function (el) { el.classList.add('visible'); }); }

  pintar();
  sincronizarPrecios();
})();
