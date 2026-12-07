# Decisiones

- Proyecto: Sentirse Única · web, API y panel · Responsable: Hugo Zúñiga
- Fecha: 07/12/2026 · Versión: v1.1
- Relacionados: [README](../README.md) · [Arquitectura](arquitectura.md) · [Cambios](cambios.md)

**Marcas:**
- **[ACUERDO]:** lo decidió Hugo.
- **[PROPUESTA]:** lo propuso Claude al armar el proyecto; Hugo lo confirma o lo cambia al revisar (y lo registra en `cambios.md`).
- **[PROVISIONAL]:** se usa mientras no se resuelva algo abierto.

| ID | Decisión | Alternativas que se miraron | Por qué | Estado |
|---|---|---|---|---|
| D-W01 | Backend en Java 21 con Spring Boot 3.5 | Seguir con el generador en Python; Node | Hugo lo pidió «todo en Java»: tipado, Spring Security y JPA maduros, y lo que se ve en la carrera | [ACUERDO] (07/12/2026) |
| D-W02 | API + panel, con un solo catálogo para la web y el bot | Solo regenerar la web; panel sin API | Que un precio se cambie en un lugar y llegue a la web, a la API y al bot | [ACUERDO] (07/12/2026) |
| D-W03 | La web sigue estática (primero en Netlify, desde el 07/12/2026 en Cloudflare Pages, ver D-W15); la API va aparte en Render | Servir la web desde Spring en Render | La web no se duerme ni depende de la API | [ACUERDO] (07/12/2026) |
| D-W04 | Repositorio nuevo y público `sentirse-unica-web` | Carpeta dentro de Bot-WhatsApp | Proyectos separados, despliegues separados; no hay secretos en el código | [ACUERDO] (07/12/2026) |
| D-W05 | Hibernate `ddl-auto: update` en el esquema `web` | Flyway con migraciones | Cuatro tablas simples. Si el esquema crece, pasar a Flyway | [PROPUESTA] |
| D-W06 | ~~Publicar con Netlify Drop~~. Reemplazada por D-W15 | Netlify CLI con token en el CI | — | Reemplazada (07/12/2026) |
| D-W07 | Render gratis con Docker y `autoDeployTrigger: checksPass` | Render Starter (no se duerme); Railway; Fly.io | Igual que el bot: gratis y solo despliega con el CI en verde. La web no depende de que la API esté despierta | [PROPUESTA] |
| D-W08 | El catálogo es un `catalogo.json` versionado; la base se siembra de ahí y el panel lo exporta | Solo base de datos; solo archivo | El JSON en Git tiene historial y el CI genera la web sin base; la base permite editar desde el celular | [PROPUESTA] |
| D-W09 | Plantillas Thymeleaf compartidas por el generador y el panel | Seguir armando HTML con texto en código | Las páginas se leen como HTML y se prueban; el resultado se comparó con la v4 publicada y es idéntico | [PROPUESTA] |
| D-W10 | Las promociones de la portada son datos (`portada` en el JSON) y se muestran solo si el tratamiento sigue en promoción | Tarjetas fijas en el HTML | Si la doctora apaga una promo en el panel, desaparece sola de la portada | [PROPUESTA] |
| D-W11 | La copia de la reserva se manda con `sendBeacon` como `text/plain` | `fetch` con JSON | No dispara la consulta previa de CORS y sobrevive a la apertura de WhatsApp | [PROPUESTA] |
| D-W12 | Usuario del panel en memoria, desde `ADMIN_USER` y `ADMIN_PASSWORD` | Tabla de usuarios; accesos del panel del bot | Hay un solo administrador; nada sensible queda en la base ni en Git | [PROVISIONAL] |
| D-W13 | Límite de 6 reservas por minuto por IP, en memoria | Bucket4j o Redis; captcha | Una sola instancia; frena a los bots de formularios sin molestar a las pacientes | [PROPUESTA] |
| D-W14 | Esquema propio `web` en Neon | Base separada | Se puede usar la misma base del bot sin choques de nombres (el bot ya tiene reservas propias) | [PROPUESTA] |
| D-W15 | La web pasa a Cloudflare Pages conectada a GitHub (rama `main`, salida `web/`); Netlify queda sin el dominio | Conectar Netlify a GitHub; seguir con Netlify Drop | El dominio y la web en una sola cuenta, publicación sola en cada push, sin límite de tráfico en el plan gratis | [ACUERDO] (07/12/2026) |
| D-W16 | Bloquear el inicio de sesión del panel 15 minutos tras 5 fallos, por IP y por usuario | Captcha; contraseña larga obligatoria | Hugo prefirió dejar su contraseña; el bloqueo hace inviable probar contraseñas a ciegas | [PROPUESTA] |
