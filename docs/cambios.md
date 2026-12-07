# Registro de cambios

Aquí se registra todo cambio a algo ya escrito o acordado: la web, el catálogo, una decisión o una regla. Cada cambio tiene motivo, fuente y fecha, para que nada cambie en silencio.

- Decisiones: [decisiones.md](decisiones.md)

| ID | Fecha | Qué cambia | Antes | Después | Motivo | Fuente | Estado | Afecta |
|---|---|---|---|---|---|---|---|---|
| C-W01 | Antes del 07/12/2026 | Horarios de la web | Horarios viejos en la web original | Top Center, INCOR y CIES con sus horarios reales | La web mostraba horarios que ya no valían | Pedido de Hugo | Aplicado (web v2) | Pie y sedes |
| C-W02 | Antes del 07/12/2026 | Diseño de la web (v3) | Una sola página fría, con fotos de baja calidad | Paleta cálida, dos pilares (Fisioterapia y Estética), páginas separadas, fotos nuevas de la doctora, logo real | «Muy fría, muy vacía», fotos malas | Pedido de Hugo con sus 3 fotos | Aplicado (web v3) | Todo el sitio |
| C-W03 | Antes del 07/12/2026 | Tratamientos y carrito | La v3 solo mostraba promociones | Vuelven los 37 tratamientos y «Mi reserva» | «Me borraste cada tratamiento… había un carrito» | Pedido de Hugo | Aplicado (web v3) | Páginas de pilar |
| C-W04 | Antes del 07/12/2026 | Orden y botones (v4) | La portada tenía todo, de arriba abajo | Portada solo con promociones; «Todos los tratamientos» de las promos al más caro; «Lo quiero» a WhatsApp en cada tarjeta | Que el bot conteste y se promocionen los más caros | Pedido de Hugo | Aplicado (web v4, publicada en Netlify) | Todo el sitio, bot |
| C-W05 | Antes del 07/12/2026 | Datos de los casos | Montero aparecía como caso de piso pélvico; el texto de Rodcaz era impreciso | Montero: fractura de radio. Rodcaz: periostitis y rodilla | Corregido con las transcripciones de los videos | Transcripciones | Aplicado (web v4) | `clinica.html` |
| C-W06 | 07/12/2026 | Generador del sitio (D-W01, D-W09) | `construir.py` en Python, fuera de Git | `GeneradorSitio` en Java con plantillas Thymeleaf, en este repositorio. Las 6 páginas salen idénticas a la v4 | «Déjalo todo en Java» | Pedido de Hugo | Aplicado (v1.0) | `backend/`, `web/` |
| C-W07 | 07/12/2026 | API, panel y reservas (D-W02) | No había backend | API REST, panel con inicio de sesión, copia de reservas, exportación del catálogo y texto del bot | Un solo catálogo para la web y el bot | Pedido de Hugo | Aplicado (v1.0) | Todo |
| C-W08 | 07/12/2026 | Portada (D-W10) | Las dos tarjetas de promo estaban fijas en el HTML | Salen de `portada` en el JSON y solo si el tratamiento sigue en promoción | Que el panel controle la portada | Consecuencia de C-W07 | Aplicado (v1.0) | `catalogo.json`, `inicio.html` |
| C-W09 | 07/12/2026 | `sitio.js` | Sin conexión a ningún servidor | Sincroniza precios y manda la copia de la reserva si hay `<meta name="sentirse-api">`; sin ella, todo igual | Consecuencia de C-W07 | Consecuencia de C-W07 | Aplicado (v1.0) | `web/js/sitio.js`, precios con `data-precio-de` |
| C-W10 | 07/12/2026 | Puesta en línea de la API | Sin servicio en Render; `<meta name="sentirse-api">` vacía | Servicio `sentirse-unica-api` en Render (Blueprint), base Neon con esquema `web`, `api.sentirse-unica.com` (CNAME en Cloudflare, solo DNS, certificado de Render) y la web generada con esa dirección | Que la web tome los precios del panel y guarde las reservas | Pedido de Hugo | Aplicado | Render, Cloudflare, `web/*.html` |
