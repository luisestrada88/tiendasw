# Registro de cambios

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Los identificadores D1–D12 son los defectos de `docs/diagnostico.md`.

## [2.0.0] - 2026-12-15

Migración de JSF 2.1 / Java 6 / Tomcat 7 a Jakarta EE 11 / `--release 17` / GlassFish 8.0.5, y extensión con filtro y paginación del catálogo.

### Agregado

- **Filtro del catálogo** por nombre (texto contenido, sin distinguir mayúsculas), marca y tipo, con botón para limpiarlo.
- **Paginación del catálogo** de 3, 6 o 12 artículos, con primera, anterior, siguiente y última página, y el resumen «Mostrando 1–3 de 4 artículos».
- Clases `FiltroArticulos` y `Paginacion`, y los métodos `contarFiltrados`, `buscarPagina`, `buscarMarcas` y `buscarTipos` en `Articulo`.
- `faces-config.xml` 4.1, `beans.xml` 4.1 y `glassfish-web.xml`.
- `scripts/configurar-glassfish.sh`: controlador JDBC, pool con validación de conexiones, recurso `jdbc/tiendasw` y zona horaria.
- 37 pruebas unitarias (JUnit 5) y 13 de integración (Failsafe, perfil `integracion`) contra PostgreSQL y contra la aplicación desplegada.
- `verificacion/flujos.py`, que recorre 15 pantallas, con las capturas de 2012, las de 2026 y una comparación lado a lado.
- Informe de diagnóstico, README y este registro.

### Cambiado

- **Construcción:** Maven en lugar de Ant de NetBeans, con la estructura estándar y `maven.compiler.release=17`.
- **Paquetes:** `javax.faces`, `javax.servlet` y los de inyección pasan a `jakarta.*` (30 líneas de importación, 12 distintas, en 8 clases).
- **Managed beans → CDI:** `oConsArticulos`, `oEdicion`, `oLogin` y `oIdentificado` usan `@Named` con los ámbitos de CDI; conservan sus nombres de EL.
- **Login:** `LoginJB` inyecta `Identificado` en lugar de crearlo con `new` y guardarlo en la sesión, porque con CDI ese atributo ya no es el que leen las vistas.
- **Catálogo:** `ConsultaArticulos` pasa de `@RequestScoped` a `@ViewScoped` para conservar el filtro y la página.
- **Descriptores:** `web.xml` usa el esquema 6.0 de Jakarta, la clase `jakarta.faces.webapp.FacesServlet` y `jakarta.faces.PROJECT_STAGE`. Se conserva el mapeo `/faces/*` y la ruta `/proyectoUII`.
- **Vistas:** los espacios `http://java.sun.com/jsf/*` y `/jsp/jstl/core` pasan a `jakarta.faces.*` y `jakarta.tags.core` en 14 archivos.
- **Imágenes:** usan rutas absolutas (`/images/…`, `/imagenes/…`) para no depender del mapeo `/faces/*`.
- **Acceso a datos:** `AccesoDatos` toma conexiones del pool `jdbc/tiendasw` en lugar de `DriverManager` (D12) y usa `PreparedStatement` con try-with-resources. `ejecutarComandos` agrupa varias sentencias en una transacción.
- **Controlador JDBC:** PostgreSQL 42.7.15 instalado en GlassFish, en lugar del 9.1-901 dentro del WAR, que no admite SCRAM-SHA-256.
- **Scripts SQL:** UTF-8 con LF en lugar de Latin-1 con CRLF. La base se crea en UTF-8 y la creación del usuario no falla si ya existe.
- Fuentes Java con finales de línea LF.

### Corregido

- **D1, inyección SQL:** las consultas de `Articulo`, `Usuario` y `Cliente` concatenaban los datos. Un nombre como «O'Neil» producía un error de sintaxis; ahora se guarda bien.
- **D2:** el alta usaba el patrón `YYYY` (año de la semana); 2015-04-29 se guardaba como 2014-12-27.
- **D3:** se quitó el día que `modificar()` sumaba para compensar la zona horaria. Los convertidores usan la zona del servidor; probado con GlassFish en UTC.
- **D4:** las credenciales de la base ya no están en el código y `toString()` ya no imprime la contraseña.
- **D5:** el login incorrecto y los errores al guardar muestran un mensaje en la misma página. Antes devolvían un resultado sin página y el usuario no veía nada.
- **D6:** `llenado.sql` insertaba el cliente `opp`, inexistente, y fallaba la llave foránea; ahora es `opp026`.
- **D7:** `Cliente.insertar()` arma un SQL válido en una transacción. La pantalla de registro sigue fuera del alcance.
- **D10:** `insertar()` exige el nombre; `modificar()` permite existencia 0 (antes no se podía editar AutoCAD) y valida `bajaLogica`.
- `getArticulo()` ya no registra una excepción en cada alta.
- `f:validateLength` ya no usa el atributo `rendered`, que no existe y producía errores `SEVERE`.
- Regresión detectada durante la migración: con el idioma `es` en `faces-config.xml`, un precio de 1999.5 se guardaba como 19995. Se quitó ese idioma.

### Eliminado

- `nbproject/`, `build.xml` y `src/conf/MANIFEST.MF` de NetBeans.
- `META-INF/context.xml` de Tomcat, que GlassFish ignora.
- JSF, JSTL y el controlador JDBC dentro del WAR; ahora los aporta el servidor.
- `consultarCatalogo_1.xhtml` y `consultarCatalogo_2.xhtml`, copias sin uso (D11).
- `AccesoDatos.finalize()` y la versión de `ejecutarComando` que recibía un `Vector`, que no se usaba.

## [1.0.0] - 2012-10-15

Versión original entregada como Proyecto 2 de Lenguajes Web (Instituto Tecnológico de Orizaba): login, alta, baja lógica y modificación de artículos para el administrador, y catálogo público.
