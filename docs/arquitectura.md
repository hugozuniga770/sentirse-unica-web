# Arquitectura

- Proyecto: Sentirse Única · web, API y panel · Responsable: Hugo Zúñiga
- Fecha: 07/12/2026 · Versión: v1.1
- Relacionados: [README](../README.md) · [Despliegue](despliegue.md) · [Decisiones](decisiones.md)

## 1. Un catálogo, cuatro salidas

```mermaid
flowchart TB
    J[catalogo.json<br/>en el repositorio] -->|LectorCatalogo| A[CatalogoArchivo<br/>record con la forma del JSON]
    DB[(Base: grupo,<br/>tratamiento, reserva)] -->|CatalogoServicio.archivo| A
    J -->|primera vez: siembra| DB
    A -->|ArmadorCatalogo.armar<br/>orden, cintas, WhatsApp| V[CatalogoVista]
    V -->|RenderizadorSitio + Thymeleaf| W[web/*.html]
    V -->|CatalogoApi| R[/api/tratamientos<br/>/api/catalogo/]
    V -->|TextoBot| T[catalogo-bot.txt]
    DB -->|PanelControlador| PN[Panel]
    PN -->|exportar| J
```

- `catalogo/` es **Java puro**: no depende de Spring. El generador corre con `mvn exec:java` sin levantar el servidor ni la base, y el servidor usa exactamente el mismo código. Por eso la web, la API y el bot nunca muestran precios distintos para el mismo catálogo.
- `CatalogoArchivo` tiene la forma exacta del JSON (records de Jackson). `CatalogoVista` es lo que se muestra: ya ordenado, con cinta, monto, nota corta y enlace de WhatsApp calculados.
- La base guarda solo lo que se edita (grupos y tratamientos). Los textos de las páginas de pilar y las tarjetas de la portada siguen en el JSON del jar, y el panel los vuelve a juntar al exportar.

## 2. Capas del servidor

| Capa | Clases | Qué hace |
|---|---|---|
| API REST | `CatalogoApi`, `ReservaApi`, `SaludApi`, `ManejadorErrores`, `LimiteDePeticiones` | JSON público, caché HTTP de 5 min, errores cortos en español, límite por IP |
| Panel | `PanelControlador` + `templates/panel/*.html` | Catálogo, edición con validación, reservas, exportar |
| Servicios | `CatalogoServicio`, `ReservaServicio`, `EdicionTratamiento`, `SolicitudReserva` | Reglas, transacciones, caché de la vista (se invalida al editar) |
| Dominio | `Grupo`, `Tratamiento`, `Reserva`, `Repositorios` | Entidades JPA y repositorios Spring Data |
| Configuración | `SeguridadConfig`, `BaseDeDatosDesdeUrl` | Spring Security, CORS, cabeceras, `DATABASE_URL` de Neon → JDBC |
| Generador | `GeneradorSitio`, `RenderizadorSitio` | Thymeleaf sin servidor → `web/` |

## 3. Seguridad

- `/api/**` es público y sin CSRF (lo llama otro dominio). El POST de reservas valida con Bean Validation, limita el tamaño (8 KB) y la cantidad de envíos por IP, e ignora los ids que no existen.
- `/panel/**` pide sesión con rol ADMIN. El usuario está en memoria y la contraseña se guarda con BCrypt al arrancar, a partir de `ADMIN_PASSWORD`. Formularios con CSRF; cabeceras CSP, `frame-ancestors 'none'` y `Referrer-Policy`.
- CORS solo para los dominios de la web (`sentirse.cors`).
- El JSON incrustado en las páginas escapa `</` para que ningún texto del catálogo pueda cerrar el `<script>`.
- Las reservas guardan solo nombre, sede, día, lo que eligió y su mensaje. No se piden datos de salud ni el teléfono: el contacto sigue por WhatsApp.

## 4. Cómo la web usa la API sin depender de ella

`web/js/sitio.js` lee `<meta name="sentirse-api">`:

- **Vacía** (hoy): no llama a nada. La web funciona igual que antes.
- **Con dirección**:
  - Al cargar, pide `/api/tratamientos` con un tope de 4 s y, si un precio cambió, lo corrige en la tarjeta (`data-precio-de`), en el detalle, en «Mi reserva» y en el enlace de WhatsApp.
  - Al enviar «Mi reserva» o el formulario, manda la copia con `navigator.sendBeacon` como `text/plain`. Así el navegador no hace la consulta previa de CORS y el envío no se corta aunque se abra WhatsApp en otra pestaña.

## 5. Base de datos

- Esquema `web` (configurable con `DB_SCHEMA`), creado por Hibernate. Puede vivir en la misma base de Neon que el bot sin chocar con sus tablas.
- Tablas: `grupo`, `tratamiento`, `tratamiento_punto` (puntos clave en orden), `reserva`.
- `ddl-auto: update`: suma columnas nuevas sin borrar datos. Con este tamaño no hace falta Flyway todavía (D-W05).
- Sin `DATABASE_URL` se usa H2 en memoria: ideal para probar, y se borra al apagar.
