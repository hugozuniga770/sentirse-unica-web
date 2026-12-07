# Despliegue

- Proyecto: Sentirse Única · web, API y panel · Responsable: Hugo Zúñiga
- Fecha: 07/12/2026 · Versión: v1.1
- Relacionados: [README](../README.md) · [Arquitectura](arquitectura.md) · [Decisiones](decisiones.md) · [Cambios](cambios.md)

> Regla de siempre: **ninguna clave va al repositorio, al chat ni a una captura**. Las contraseñas y la `DATABASE_URL` las escribe Hugo directamente en Render.

## 1. Cómo está conectado hoy (y por qué)

Desde el 07/12/2026 (10:04) todo el dominio vive en **Cloudflare**: el DNS y la web (Cloudflare Pages). Netlify ya no se usa.

| Pieza | Valor | Para qué sirve |
|---|---|---|
| Nameservers del dominio | `frida.ns.cloudflare.com` y `marty.ns.cloudflare.com` | El DNS de `sentirse-unica.com` lo maneja Cloudflare. Los registros se cambian ahí |
| Cloudflare Pages | Proyecto `sentirse-unica-web`, conectado a este repositorio (rama `main`, carpeta de salida `web`, sin comando de compilación) | Cada push a `main` publica la web sola. También responde en `sentirse-unica-web.pages.dev` |
| `sentirse-unica.com` (raíz) | **CNAME → sentirse-unica-web.pages.dev**, con proxy (nube naranja) | Lo creó Pages al activar el dominio. Cloudflare aplana el CNAME en la raíz y emite el certificado HTTPS |
| `www.sentirse-unica.com` | **CNAME → sentirse-unica-web.pages.dev**, con proxy | Igual que la raíz |
| `api.sentirse-unica.com` | **CNAME → sentirse-unica-api.onrender.com**, **solo DNS (nube gris)** | La API en Render. Va sin proxy para que Render emita su propio certificado |

**Antes (hasta el 07/12/2026):** la raíz era un registro **A → 75.2.60.5** (el balanceador de Netlify) y `www` un CNAME a `sentirse-unica.netlify.app`, los dos sin proxy. La web se subía a mano con **Netlify Drop** (un zip por versión). Al pasar a Pages, Cloudflare reemplazó esos dos registros y en Netlify se quitó el dominio. El sitio viejo sigue en `sentirse-unica.netlify.app`, pero el dominio ya no lleva ahí.

**¿Por qué Pages?** El dominio y la web quedan en una sola cuenta, la web se publica sola desde GitHub y el plan gratis no limita el tráfico.

**Lo que aplica Pages** (archivos en `web/`, los genera `GeneradorSitio`):
- `_redirects`: `/menu` y `/menu.html` → `/`; `/blog` y `/blog.html` → `/clinica.html#preguntas`.
- `_headers`: `nosniff`, `Referrer-Policy`, `X-Frame-Options`, `Permissions-Policy` y caché de imágenes, CSS y JS.
- Pages sirve `/clinica` y redirige `/clinica.html` → `/clinica` (308). Los enlaces viejos con `.html` siguen andando, y la URL canónica de cada página va sin `.html`.

## 2. Publicar la web

1. Cambia el catálogo (`backend/src/main/resources/catalogo.json`) o una plantilla (`backend/src/main/resources/templates/sitio/`).
2. Push a `main`. El CI corre las pruebas, regenera `web/` y, si cambió, lo sube solo.
3. Cloudflare Pages ve el commit y publica en un minuto, más o menos. El avance se ve en Cloudflare → Workers & Pages → `sentirse-unica-web` → Deployments.

Para probar antes de subir: `cd backend` y `mvn -q compile exec:java` regeneran `web/` en tu PC.

## 3. La API y el panel en Render

En línea desde el 07/12/2026: servicio Docker gratis `sentirse-unica-api`, creado con el Blueprint `render.yaml`. Se despliega solo cuando el CI pasa.

| Variable | Qué tiene | Quién la pone |
|---|---|---|
| `DATABASE_URL` | La cadena `postgresql://…` de Neon. La API usa su propio esquema `web` | Hugo, en Render |
| `ADMIN_PASSWORD` | La contraseña del panel. Tras 5 intentos fallidos, el panel espera 15 minutos | Hugo, en Render |
| `ADMIN_USER` | `doctora` | `render.yaml` |
| `DB_SCHEMA`, `COOKIE_SEGURA` | `web`, `true` | `render.yaml` |

- Salud: <https://api.sentirse-unica.com/api/salud>.
- Panel: <https://api.sentirse-unica.com/panel>.
- Render gratis se duerme tras 15 minutos sin uso y el arranque en frío tarda unos 2 minutos. La web no espera más de 4 s: mientras tanto muestra los precios impresos.

## 4. La web y la API

`web/*.html` lleva `<meta name="sentirse-api" content="https://api.sentirse-unica.com">`. El generador conserva ese valor en cada corrida. Para cambiarlo: `SENTIRSE_API=https://… mvn -q compile exec:java`.

CORS permite `sentirse-unica.com`, `www`, `sentirse-unica-web.pages.dev` (y sus vistas previas) y localhost.

## 5. Conectar el bot

- **Hoy:** el texto del catálogo está pegado en «instrucciones extra» de la empresa en el panel del bot. Cuando cambie el catálogo, copia `web/catalogo-bot.txt` (o descárgalo de `/panel/exportar/catalogo-bot.txt`) y reemplaza el bloque «Catálogo de la página web sentirse-unica.com…».
- **Más adelante:** que el bot lea `GET https://api.sentirse-unica.com/api/catalogo-bot.txt` (caché de 5 minutos). Es un cambio en Bot-WhatsApp.

## 6. Si algo falla

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| La web no se actualizó después de un push | El CI falló, o Pages no terminó | Revisa GitHub → Actions y Cloudflare → `sentirse-unica-web` → Deployments |
| La web no actualiza precios | La API está dormida (tarda más de 4 s) | Normal en el plan gratis: en la siguiente visita ya responde |
| `403` desde la web a la API | El origen no está en `sentirse.cors` | Agrégalo en `application.yml` (o con la variable `SENTIRSE_CORS` en Render) |
| «Demasiados intentos fallidos» en el panel | 5 contraseñas mal seguidas | Espera 15 minutos |
| El certificado de `api.` falla | El registro `api` se pasó a la nube naranja | Déjalo en «DNS only» |
