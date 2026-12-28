# Sentirse Única · web, API y panel

- Responsable: Hugo Zúñiga
- Repositorio: [hugozuniga770/sentirse-unica-web](https://github.com/hugozuniga770/sentirse-unica-web) · Versión: v1.0
- Web: [sentirse-unica.com](https://sentirse-unica.com) (Cloudflare Pages + DNS en Cloudflare) · API y panel: [api.sentirse-unica.com](https://api.sentirse-unica.com/api/salud) (Render)
- Tecnología: Java 21, Spring Boot 3.5 (Web, Data JPA, Security, Validation), Thymeleaf, PostgreSQL (Neon) o H2, Maven, JUnit 5 y MockMvc, Docker, Render, Cloudflare Pages y DNS, GitHub Actions
- Relacionado: [hugozuniga770/Bot-WhatsApp](https://github.com/hugozuniga770/Bot-WhatsApp), el bot que contesta el WhatsApp del negocio
- Estado al 07/12/2026 (10:05): **la web pasó de Netlify a Cloudflare Pages**, conectada a este repositorio: cada push a `main` la publica sola. Netlify quedó sin el dominio. El panel bloquea los intentos de entrada por 15 minutos tras 5 fallidos (WEB-RF-25). 24 pruebas.
- Estado al 07/12/2026 (09:30): **la API y el panel están en línea** en [api.sentirse-unica.com](https://api.sentirse-unica.com/api/salud) (Render, Docker gratis, base en Neon, esquema `web`; registro CNAME `api` en Cloudflare, solo DNS). La web incluye la dirección de la API: sincroniza precios y guarda la copia de cada reserva.
- Estado al 07/12/2026: la web v4 está en línea en sentirse-unica.com. Este repositorio la regenera en Java (las 6 páginas salen idénticas a las publicadas, comparadas elemento por elemento) y suma la API y el panel. 22 pruebas en verde y una prueba de punta a punta en navegador. **Pendiente:** crear el servicio en Render con las variables (Hugo), conectar Netlify a este repositorio (opcional) y el subdominio `api.` en Cloudflare (opcional).

## 1. Qué hace

La web de la Dra. Giovanna Daza vende con dos pilares, **Fisioterapia** y **Estética**, y cada tratamiento muestra su precio y un botón **«Lo quiero»** que abre WhatsApp con el pedido ya escrito. Ahí contesta el bot. Todo sale de **un solo catálogo** (`catalogo.json`), que usan por igual:

- **El sitio estático**: lo genera `GeneradorSitio` con plantillas Thymeleaf y lo publica Cloudflare Pages.
- **La API**: la web la consulta para tener los precios al día, y guarda una copia de cada reserva.
- **El bot de WhatsApp**: `/api/catalogo-bot.txt` le da el mismo resumen que la gente ve en la web.
- **El panel**: la doctora edita precios y promociones, ve las reservas que llegan desde la web y exporta el catálogo.

| ID | Qué hace |
|---|---|
| WEB-RF-01 | Un solo catálogo: 37 tratamientos en 5 grupos (piso pélvico, rehabilitación, facial, peso, corporal) y 3 páginas de pilar |
| WEB-RF-02 | Orden de la doctora: las promociones primero y después del más caro al más barato, para promocionar más los de mayor valor |
| WEB-RF-03 | Cintas automáticas: «Promo» en las promociones y «Destacado» desde Bs 2.000 (o marcado a mano) |
| WEB-RF-04 | «Lo quiero» abre WhatsApp con «Hola, vi en la página web y quiero: …» más el tratamiento y su precio (o la pregunta por el precio si es según valoración) |
| WEB-RF-05 | La portada muestra solo las promociones vigentes: si una promo se apaga, sale de la portada y pierde la cinta |
| WEB-RF-06 | Genera el texto del catálogo para el bot, con [PROMOCIÓN] y [DESTACADO], precio, nota, descripción, puntos clave y sede |
| WEB-RF-10 | `GET /api/tratamientos` (y `/api/tratamientos/{id}`): catálogo público en el orden de la web, con caché de 5 minutos |
| WEB-RF-11 | `GET /api/catalogo`: grupos, promociones de la portada y vitrina de promos y destacados |
| WEB-RF-12 | `GET /api/catalogo-bot.txt`: el resumen para el bot, generado del catálogo vivo |
| WEB-RF-13 | `POST /api/reservas`: guarda la copia de «Mi reserva» y del formulario de cita. Acepta JSON y `text/plain` (lo que manda `sendBeacon`), ignora tratamientos inventados y valida tamaños |
| WEB-RF-14 | Máximo 6 envíos por minuto por IP en el formulario público |
| WEB-RF-15 | CORS solo para sentirse-unica.com, www, el dominio de Cloudflare Pages y localhost; `/api/salud` para Render |
| WEB-RF-20 | El panel pide usuario y contraseña, que salen de `ADMIN_USER` y `ADMIN_PASSWORD` (nunca del repositorio). Sin `ADMIN_PASSWORD`, el panel queda cerrado |
| WEB-RF-21 | El inicio del panel muestra cifras, últimas reservas y el catálogo por grupo, con botones Promo, Destacar y Visible |
| WEB-RF-22 | Editar un tratamiento (nombre, precio, nota, textos, puntos, sedes) se ve al instante en la API y en el texto del bot, con vista previa de la tarjeta y del mensaje de WhatsApp |
| WEB-RF-23 | Valida el precio («Bs 350», «Bs 2.100» o vacío = según valoración) y explica el formato si está mal |
| WEB-RF-24 | Exporta `catalogo.json` y `catalogo-bot.txt`. Todos los formularios del panel llevan CSRF |
| WEB-RF-25 | Tras 5 intentos fallidos de entrar (por IP o por usuario), el panel no acepta otro intento por 15 minutos; un ingreso correcto limpia el contador |
| WEB-RF-30 | `GeneradorSitio` escribe las 7 páginas, `_redirects`, `_headers` y `catalogo-bot.txt` en `web/` |
| WEB-RF-31 | «Todos los tratamientos» muestra la vitrina (promos y destacados) y los 37 con filtros por pilar |
| WEB-RF-32 | Si existe la API, su dirección va en `<meta name="sentirse-api">` y la web actualiza precios y guarda reservas; si no responde en 4 s, la web sigue igual con lo impreso |
| WEB-RF-33 | Traduce la `DATABASE_URL` de Neon (`postgresql://…`) a JDBC con SSL, y usa su propio esquema `web` para no chocar con las tablas del bot |
| WEB-RF-34 | «Consultorios»: Top Center, Clínica INCOR y CIES Regional, en ese orden, cada uno con dirección, horario, consulta, promociones y tratamientos. Lo que se hace en cada uno sale del campo `sedes` del catálogo; los datos de cada lugar, de `Consultorio.java`. Enlaces cortos para las redes: `/topcenter`, `/incor` y `/cies` |
| WEB-RF-35 | «Consultorios» empieza con «¿Qué te gustaría tratar?»: la persona elige el motivo y ve solo los consultorios donde se atiende, con horario, precio y WhatsApp ya escrito. En el celular hay una barra fija para agendar |
| WEB-RF-36 | «¿Dónde está la doctora?», en la portada y en «Consultorios»: según la hora de Bolivia y el horario de cada consultorio, dice dónde atiende ahora o el siguiente turno, con «Reservar ahí» y «Estoy cerca» (WhatsApp con el pedido escrito) y «Llamar». No cuenta el 01/01, el 25/06 ni el 25/12. Los turnos salen de `Consultorio.java` |
| WEB-RF-37 | «Mi reserva» con calendario: al abrirla se ven los días y las horas con lugar de cada consultorio, que salen de la agenda del bot, y se manda por WhatsApp con el día y la hora elegidos. Con «Otro día», o si el bot no contesta en 8 segundos, se escribe a mano |
| WEB-RF-38 | Quien entra con su enlace personal (`?yo=…`, se lo manda el bot al confirmar) ve su nombre y su próxima cita, y puede pedir cambiarla. Sin usuario ni contraseña. El código se guarda en su navegador y se borra con «No soy…» |
| WEB-RF-39 | Videos de TikTok de la doctora escondidos en su tratamiento: un botón los despliega en la tarjeta, en el detalle y en las promociones. El reproductor de TikTok se carga recién al tocarlo y se quita al cerrar; se abre uno a la vez |

## 2. Cómo funciona

```mermaid
flowchart LR
    P[Paciente] -->|sentirse-unica.com · www| N[Cloudflare Pages<br/>web/ estática]
    P -->|«Lo quiero» / Mi reserva| WA[WhatsApp del negocio<br/>+591 750 131 50]
    WA --> BOT[Bot-WhatsApp<br/>Render + Claude]
    N -.->|precios al día<br/>copia de la reserva| API[API y panel Java<br/>Render]
    API <-->|esquema web| DB[(PostgreSQL<br/>Neon)]
    BOT -.->|/api/catalogo-bot.txt| API
    D[Doctora / Hugo] -->|/panel| API
    G[GitHub] -->|push a main<br/>CI regenera web/| N
    G -->|CI en verde| API
```

- **El catálogo** vive en `backend/src/main/resources/catalogo.json`. La API lo siembra en la base la primera vez; el panel lo edita y lo exporta en el mismo formato.
- **La web es estática**: carga rápido, no se cae aunque la API duerma (Render gratis se duerme a los 15 min) y Cloudflare Pages la sirve con HTTPS.
- **La API es un plus**: si está configurada, la web corrige precios en vivo y cada reserva queda copiada en el panel. Si no lo está, todo sigue llegando por WhatsApp como hoy.
- **El dominio**: Cloudflare maneja el DNS y sirve la web con Pages; `api.` apunta a Render. Cómo estaba antes con Netlify y por qué se cambió: [docs/despliegue.md](docs/despliegue.md#1-cómo-está-conectado-hoy-y-por-qué).

Detalle en [docs/arquitectura.md](docs/arquitectura.md).

## 3. Cómo se usa

**Cambiar un precio o una promoción**
1. Entra a `/panel` de la API con el usuario y la contraseña de Render.
2. Toca **Editar** en el tratamiento, o los botones **Promo**, **Destacar** y **Visible**. La API y el texto del bot cambian al instante, y la web también si tiene la API conectada.
3. Para dejarlo fijo en el sitio estático: descarga `catalogo.json` desde el panel y reemplaza el de `backend/src/main/resources/` en GitHub. El CI regenera `web/` y Cloudflare Pages lo publica.

**Cambiar textos de las páginas** (preguntas, casos): están en `backend/src/main/resources/templates/sitio/*.html`. Después corre el generador (sección 5).

**Agregar o cambiar el video de un tratamiento**: en `videos` de `catalogo.json`, con el id del tratamiento y el número que va después de `/video/` en el enlace de TikTok. Después corre el generador.

**Cambiar una dirección, un horario o el precio de la consulta**: en `backend/src/main/java/com/sentirseunica/web/catalogo/Consultorio.java`. Después corre el generador.

**Para el bot:** copia `web/catalogo-bot.txt` (o descárgalo del panel) en «instrucciones extra» de la empresa en el panel del bot.

## 4. Requisitos

- Java 21 (Temurin) y Maven 3.9.
- Para producción: una cuenta de Render y una base en Neon (puede ser la misma del bot: la API usa el esquema `web`).
- Python solo si quieres correr la comparación con la web anterior (`herramientas/`).

## 5. Cómo ponerlo a andar en tu PC (Windows, PowerShell)

```powershell
cd $env:USERPROFILE\Documents\GitHub\sentirse-unica-web\backend
$env:ADMIN_PASSWORD = "una-clave-de-prueba-larga"   # solo en tu PC; nunca la subas
mvn spring-boot:run                                   # API en http://localhost:8080, base H2 en memoria
```

- Panel: <http://localhost:8080/panel> (usuario `doctora`).
- API: <http://localhost:8080/api/tratamientos>.

**Regenerar la web** después de cambiar el catálogo o las plantillas:

```powershell
cd backend
mvn -q compile exec:java          # escribe ..\web
```

Para probar la web con la API local: `$env:SENTIRSE_API = "http://localhost:8080"; mvn -q compile exec:java "-Dexec.args=..\web-local"`, y abre `web-local` con cualquier servidor estático.

## 6. Cómo correr las pruebas

```powershell
cd backend
mvn verify
```

- **26 pruebas** en 5 clases:
  - `CatalogoTest`: reglas del catálogo, sin Spring.
  - `ApiTest`: endpoints, CORS, límite por IP y reservas.
  - `PanelTest`: inicio de sesión, edición, validación, CSRF y exportación.
  - `IntentosTest`: bloqueo tras 5 intentos fallidos.
  - `SitioTest`: generador y `DATABASE_URL`.
- El CI corre lo mismo en cada push. En un pull request falla si `web/` no coincide con `catalogo.json`.
- **Prueba de punta a punta** (07/12/2026, Chrome headless): se cambió el precio de Hilos tensores en el panel, de Bs 1.200 a Bs 1.500. La web lo mostró en la tarjeta, en el detalle y en el enlace de WhatsApp. Una reserva del carrito quedó en el panel con «Tirse (tirzepatida) · Bs 350».
- **Igual a la web publicada:** las 6 páginas que genera Java se compararon elemento por elemento con las de la v4 publicada (Python) y son idénticas. Lo único nuevo es `data-precio-de` en los precios, que la web usa para sincronizar.

## 7. Cómo se despliega

| Parte | Dónde | Cómo |
|---|---|---|
| Web | Cloudflare Pages (proyecto `sentirse-unica-web`) | Sola con cada push a `main`: carpeta `web/`, sin compilar |
| API y panel | Render, servicio Docker gratis | Blueprint `render.yaml`; despliega solo si el CI pasa |
| Base | Neon (PostgreSQL) | Variable `DATABASE_URL`; esquema `web` |
| Dominio | Cloudflare DNS | `@` y `www` → CNAME a `sentirse-unica-web.pages.dev` (con proxy); `api` → CNAME a Render (sin proxy) |

Paso a paso, variables y cómo conectar el subdominio `api.`: [docs/despliegue.md](docs/despliegue.md).

## 8. Estructura del proyecto

```
backend/
  pom.xml                      Spring Boot 3.5, Java 21
  Dockerfile                   imagen para Render (sin root)
  src/main/java/com/sentirseunica/web/
    catalogo/                  Java puro: lectura del JSON, orden, cintas, WhatsApp, texto del bot
    generador/                 GeneradorSitio (main) y RenderizadorSitio (Thymeleaf sin servidor)
    dominio/                   entidades JPA: Grupo, Tratamiento, Reserva
    servicio/                  CatalogoServicio (siembra, edita, exporta), ReservaServicio
    api/                       REST: catálogo, reservas, salud, límite por IP, errores
    panel/                     controlador del panel
    config/                    seguridad y CORS, DATABASE_URL de Neon
  src/main/resources/
    catalogo.json              LA fuente del catálogo
    templates/sitio/           plantillas de las 7 páginas de la web
    templates/panel/           plantillas del panel
    static/panel/panel.css
  src/test/java/…              24 pruebas
web/                           sitio generado (lo publica Cloudflare Pages): HTML, css, js, img, _redirects, _headers
docs/                          arquitectura, despliegue, decisiones, cambios
herramientas/                  comparación con la web anterior y prueba de punta a punta
render.yaml · .github/workflows/ci.yml
```

## 9. Lo que no se hizo o queda provisional

- **Render gratis tarda en despertar**: el arranque en frío tomó unos 2 minutos el 07/12/2026. La web no espera más de 4 s y, mientras tanto, muestra los precios impresos.
- **El bot no lee la API todavía**: el catálogo está pegado en sus «instrucciones extra». Que lo lea de `/api/catalogo-bot.txt` es un cambio en Bot-WhatsApp, para más adelante.
- **Render gratis se duerme**: la primera consulta tarda hasta un minuto. La web no espera más de 4 s y sigue con los precios impresos.
- **Las reservas de la web son una copia**: la conversación y la confirmación siguen en WhatsApp. El panel no manda mensajes.
- **Límite por IP en memoria**: alcanza para una sola instancia en Render.
- **Un solo usuario de panel** (el de las variables de entorno).
- **Decisiones y cambios:** [docs/decisiones.md](docs/decisiones.md) y [docs/cambios.md](docs/cambios.md).

## 10. Declaración de uso de IA

Punto de partida verificable: el código, las pruebas, las plantillas, el diseño y esta documentación los propuso Claude (Anthropic) el 07/12/2026, a pedido de Hugo. Lo que tú revises, cambies, pruebes y subas lo cuentas en tu párrafo, solo con lo que es cierto. Guía de qué contar:

- **Qué herramienta** usaste (nombre y, si lo sabes, el modelo).
- **Para qué parte**: código, tests, documentación, despliegue o revisión.
- **Qué hizo la IA y qué hiciste tú**: si la IA explicó, propuso o revisó, y si tú lo escribiste, lo adaptaste, lo probaste o lo subiste.
- **Que revisaste y puedes explicar** lo que lleva tu nombre.

**Hugo Zúñiga:** *(pendiente: lo escribes tú)*
