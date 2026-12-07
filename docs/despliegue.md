# Despliegue

- Proyecto: Sentirse Única · web, API y panel · Responsable: Hugo Zúñiga
- Fecha: 07/12/2026 · Versión: v1.0
- Relacionados: [README](../README.md) · [Arquitectura](arquitectura.md) · [Decisiones](decisiones.md) · [Cambios](cambios.md)

> Regla de siempre: **ninguna clave va al repositorio, al chat ni a una captura**. Las contraseñas y la `DATABASE_URL` las escribe Hugo directamente en Render.

## 1. Cómo está conectado hoy (y por qué)

Comprobado el 07/12/2026 con una consulta pública de DNS y las cabeceras de la respuesta:

| Pieza | Valor | Para qué sirve |
|---|---|---|
| Nameservers del dominio | `frida.ns.cloudflare.com` y `marty.ns.cloudflare.com` | Donde se compró `sentirse-unica.com` se indicó que el DNS lo maneja **Cloudflare**. Por eso los registros se cambian en Cloudflare y no en Netlify |
| `sentirse-unica.com` (raíz) | Registro **A → 75.2.60.5** | Es el balanceador de **Netlify** para dominios propios. La raíz no puede ser CNAME, por eso es una IP |
| `www.sentirse-unica.com` | **CNAME → sentirse-unica.netlify.app** | Manda `www` al mismo sitio de Netlify |
| Proxy de Cloudflare | **Apagado** (nube gris, «solo DNS») | La respuesta trae `server: Netlify` y no trae `cf-ray`: el tráfico va directo a Netlify, que emite y renueva el certificado HTTPS (Let's Encrypt). Con la nube naranja, Netlify no puede validar el dominio y el certificado falla |
| Sitio en Netlify | «sentirse-unica», publicado con **Netlify Drop** (subiendo un zip) | Así se subieron la v3 y la v4. Netlify no está conectado a ningún repositorio todavía |

**¿Era necesaria esa conexión?** Sí. Cloudflare solo responde «¿dónde está sentirse-unica.com?», y Netlify es quien guarda y sirve la página. Sin el registro A y el CNAME, el dominio no llevaría a la web. No hace falta nada más en Cloudflare para la web: ni Workers, ni Pages, ni el proxy.

**Redirecciones** (`web/_redirects`, las aplica Netlify): `/menu` y `/menu.html` → `/`; `/blog` y `/blog.html` → `/clinica.html#preguntas`. Mantienen vivos los enlaces de la web anterior que la gente pudo haber guardado.

## 2. Publicar la web

**Opción A, la de hoy (Netlify Drop):**
1. Genera la web: `cd backend` y `mvn -q compile exec:java`.
2. Comprime el **contenido** de `web/` (no la carpeta), por ejemplo con `Compress-Archive -Path web\* -DestinationPath sitio.zip`.
3. Netlify → sitio «sentirse-unica» → **Deploys** → arrastra el zip.

**Opción B, automática (recomendada, la hace Hugo una vez):**
1. Netlify → sitio «sentirse-unica» → **Site configuration → Build & deploy → Link repository** → GitHub → `hugozuniga770/sentirse-unica-web`.
2. Netlify lee `netlify.toml`: publica `web/` sin compilar nada.
3. Desde ahí, cada push a `main` publica solo. Si cambia `catalogo.json`, el CI regenera `web/`, lo sube, y Netlify publica.

El dominio no cambia en ninguna de las dos: sigue apuntando al mismo sitio de Netlify.

## 3. Publicar la API y el panel en Render

1. Render → **New → Blueprint** → elige `hugozuniga770/sentirse-unica-web`. Render lee `render.yaml` y crea el servicio Docker gratis `sentirse-unica-api`.
2. Te pide las variables con `sync: false`. **Escríbelas tú:**

| Variable | Qué poner | Nota |
|---|---|---|
| `DATABASE_URL` | La cadena `postgresql://…` de Neon (Dashboard → Connect) | Puede ser la misma base del bot: la API crea y usa el esquema `web`, sin tocar las tablas del bot. Si prefieres separarlas, crea otra base en el mismo proyecto de Neon |
| `ADMIN_PASSWORD` | Una contraseña nueva, de 10 caracteres o más | No reutilices ninguna otra. Sin esta variable, el panel queda cerrado |
| `ADMIN_USER` | `doctora` (ya viene) | Cámbialo si quieres |

3. Cuando el despliegue termine, abre `https://sentirse-unica-api.onrender.com/api/salud`. Tiene que responder `{"estado":"ok","tratamientos":37,…}`. Si Render le puso otro nombre al servicio, usa ese.
4. Entra a `/panel` con tu usuario y tu contraseña.

## 4. Conectar la web con la API

1. Genera la web con la dirección de la API:
   ```powershell
   cd backend
   $env:SENTIRSE_API = "https://sentirse-unica-api.onrender.com"   # o https://api.sentirse-unica.com (paso 5)
   mvn -q compile exec:java
   ```
2. Sube `web/` (commit, o Netlify Drop). La dirección queda en `<meta name="sentirse-api">`, y el generador la conserva en las siguientes corridas aunque no vuelvas a pasar la variable.
3. Prueba: cambia un precio en el panel, abre la web en una ventana privada y espera unos segundos.

## 5. Opcional: `api.sentirse-unica.com` en Cloudflare

1. Render → servicio → **Settings → Custom Domains → Add** `api.sentirse-unica.com`. Render muestra el destino, del tipo `sentirse-unica-api.onrender.com`.
2. Cloudflare → `sentirse-unica.com` → **DNS → Add record**: tipo **CNAME**, nombre `api`, destino el que mostró Render, **Proxy: DNS only (nube gris)**. Con la nube gris, Render emite el certificado.
3. Espera a que Render marque el dominio como verificado y repite el paso 4 con `https://api.sentirse-unica.com`.

CORS ya permite `sentirse-unica.com` y `www`. No hay que tocar nada más.

## 6. Conectar el bot

- **Hoy:** el texto del catálogo está pegado en «instrucciones extra» de la empresa en el panel del bot. Cuando cambie el catálogo, copia `web/catalogo-bot.txt` (o descárgalo de `/panel/exportar/catalogo-bot.txt`) y reemplaza el bloque «Catálogo de la página web sentirse-unica.com…».
- **Más adelante:** que el bot lea `GET /api/catalogo-bot.txt` (caché de 5 minutos) y no haga falta copiarlo a mano. Es un cambio en Bot-WhatsApp.

## 7. Si algo falla

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| La web no actualiza precios | La `<meta name="sentirse-api">` está vacía, o la API está dormida (tarda más de 4 s) | Revisa el paso 4. La web sigue funcionando con los precios impresos |
| `403` desde la web a la API | El origen no está en `sentirse.cors` | Agrégalo en `application.yml` (o con la variable `SENTIRSE_CORS`) |
| El panel dice «Usuario o contraseña incorrectos» | `ADMIN_PASSWORD` no está o es otra | Render → Environment. El registro de Render avisa si falta |
| Render no arranca con la base | La `DATABASE_URL` está mal copiada | Tiene que empezar con `postgresql://`. La API la traduce sola a JDBC con SSL |
| El certificado de `api.` no sale | El registro está con la nube naranja | Pásalo a «DNS only» |
