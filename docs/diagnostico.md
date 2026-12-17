# Informe de diagnóstico y plan de migración

**Proyecto:** SOFT W-LEARN, tienda de software en JavaServer Faces (2012)
**Autor:** José Luis Estrada Torres
**Fecha:** 15 de diciembre de 2026

## 1. Resumen

La aplicación es una tienda de software hecha en 2012 con JSF 2.1, Java 6, Tomcat 7 y PostgreSQL. Permite consultar el catálogo sin iniciar sesión, iniciar sesión y, como administrador, dar de alta, modificar y dar de baja lógica artículos.

No puede ejecutarse en Java 17 ni en un servidor Jakarta EE actual sin cambios: usa el espacio de nombres `javax.*`, managed beans de JSF (eliminados en Faces 4.0), espacios de nombres XHTML de `java.sun.com` (también eliminados) y un controlador JDBC que no admite la autenticación actual de PostgreSQL.

El destino es **GlassFish 8.0.5** (Jakarta EE 11, Jakarta Faces 4.1) compilando con `--release 17`. GlassFish 8 exige JDK 21 para ejecutarse; el código compilado con release 17 sigue siendo válido para un servidor con Java 17, por ejemplo GlassFish 7.1.

También se encontraron **12 defectos heredados**, dos de ellos de seguridad (inyección SQL y credenciales en el código). La migración corrige los que impiden funcionar en la nueva plataforma, los de seguridad y los que guardan datos incorrectos; los demás quedan documentados sin cambiar el comportamiento.

## 2. Método

1. Revisión de las fuentes, de la configuración de NetBeans (`nbproject/project.properties`) y del WAR distribuido (`dist/proyectoUII.war`).
2. Compilación de las fuentes originales con JDK 8 (`-source 1.6 -target 1.6`) y despliegue en Tomcat 7.0.109 con PostgreSQL 16 y los scripts originales.
3. Registro de una **línea base** de 15 pantallas con un recorrido automatizado (`verificacion/flujos.py`): inicio, catálogo anónimo, validación de login, login incorrecto, login de administrador, modificación, alta, baja lógica y cierre de sesión. Las mismas pantallas se usan para verificar la versión migrada.

## 3. Inventario

| Elemento | Cantidad | Detalle |
|---|---|---|
| Clases Java | 14 (1,075 líneas) | 6 de modelo, 4 beans, 3 validadores, 1 filtro |
| Vistas XHTML | 5 en uso + 2 copias | `index`, `login`, `consultarCatalogo`, `articuloEdicion`, `registrarCliente` |
| Plantillas Facelets | 9 | `plantilla`, `plantillaIndex` y 7 fragmentos |
| Descriptores | 2 | `web.xml` (Servlet 3.0) y `META-INF/context.xml` (Tomcat) |
| Scripts SQL | 2 | `creacion.sql` y `llenado.sql` (codificación Latin-1) |
| Pruebas | 0 | No hay pruebas automatizadas |
| Ausentes | — | `faces-config.xml`, `beans.xml` |

## 4. Dependencias incompatibles o descontinuadas

| Componente | Versión en 2012 | Problema | Sustituto |
|---|---|---|---|
| JDK | 1.6 (`javac.source/target=1.6`) | Sin soporte desde 2013; Java 17 no compila con `-source 6` | `--release 17` |
| Plataforma | Java EE 6 Web (`javaee-endorsed-api-6.0`) | Descontinuada; espacio `javax.*` | Jakarta EE 11 Web Profile (`provided`) |
| Servidor | Tomcat 7 | Sin soporte desde 2021; no incluye CDI ni Faces | GlassFish 8.0.5 |
| JSF | Mojarra 2.1.1 (`jsf-api.jar`, `jsf-impl.jar` dentro del WAR) | Usa `javax.faces`; chocaría con la implementación del servidor | Jakarta Faces 4.1.17 que trae GlassFish |
| JSTL | 1.1.2 (`jstl.jar`, `standard.jar`) | Espacio `javax.servlet.jsp.jstl` | Jakarta Tags 3.0 del servidor |
| Controlador JDBC | PostgreSQL 9.1-901 | No admite SCRAM-SHA-256, la autenticación por defecto desde PostgreSQL 14 | `org.postgresql:postgresql` 42.7.x |
| Construcción | Ant de NetBeans (`build-impl.xml`) | Depende de bibliotecas del IDE; no es reproducible | Maven |
| Configuración de Tomcat | `META-INF/context.xml` | GlassFish la ignora | Se elimina |

## 5. Paquetes `javax.*` que deben migrarse

| Paquete | Archivos | Sustituto |
|---|---|---|
| `javax.faces.bean` (`ManagedBean`, `RequestScoped`, `SessionScoped`) | 4 beans | **Eliminado** en Faces 4.0: CDI (`jakarta.inject.Named`, `jakarta.enterprise.context.*`) |
| `javax.faces.application`, `component`, `context`, `validator` | 3 validadores y `LoginJB` | `jakarta.faces.*` |
| `javax.servlet`, `javax.servlet.http` | `FiltroAcceso`, `LoginJB` | `jakarta.servlet.*` |
| `javax.faces.webapp.FacesServlet` | `web.xml` | `jakarta.faces.webapp.FacesServlet` |
| Parámetro `javax.faces.PROJECT_STAGE` | `web.xml` | `jakarta.faces.PROJECT_STAGE` |

Son 30 líneas de importación (12 distintas) en 8 clases. Por el tamaño, se migran a mano y se comprueba con una búsqueda que no quede ninguna referencia; no hace falta Eclipse Transformer.

## 6. Managed beans

| Clase | Nombre en EL | Ámbito actual | Cambio |
|---|---|---|---|
| `ConsultaArticulos` | `oConsArticulos` | `@RequestScoped` (JSF) | `@Named` + `@RequestScoped` de CDI |
| `EdicionArticulo` | `oEdicion` | `@SessionScoped` (JSF) | `@Named` + `@SessionScoped` de CDI |
| `LoginJB` | `oLogin` | `@RequestScoped` (JSF) | `@Named` + `@RequestScoped` de CDI; inyecta `Identificado` |
| `Identificado` | `oIdentificado` | `@SessionScoped` (JSF) | `@Named` + `@SessionScoped` de CDI |

**Cambio de diseño obligado:** `LoginJB` crea un `Identificado` con `new` y lo guarda a mano en la sesión con `session.setAttribute("oIdentificado", …)`. Con JSF eso funcionaba porque el managed bean vivía en ese mismo atributo. Con CDI la expresión `#{oIdentificado}` resuelve el bean gestionado por el contenedor, no el atributo, así que el login parecería no tener efecto. Se inyecta `Identificado` en `LoginJB` y se le asigna el usuario.

Además hace falta `WEB-INF/beans.xml` y `faces-config.xml` versión 4.1 para activar CDI y Faces.

## 7. Descriptores y plantillas

**`web.xml`:** esquema 3.0 de `java.sun.com` → esquema 6.0 de `jakarta.ee`; clase del `FacesServlet`; nombre del parámetro `PROJECT_STAGE`. Se conserva el mapeo `/faces/*` para no cambiar las URL.

**Plantillas XHTML (16 archivos):**

- Los espacios `http://java.sun.com/jsf/html`, `/core` y `/facelets` y `http://java.sun.com/jsp/jstl/core` dejaron de reconocerse en Faces 4.0. Se sustituyen por `jakarta.faces.html`, `jakarta.faces.core`, `jakarta.faces.facelets` y `jakarta.tags.core`.
- Las imágenes usan rutas relativas (`images/…`, `imagenes/…`). Con el mapeo `/faces/*` se resuelven como `/faces/images/…`; Mojarra 2.1 las servía, pero no está garantizado en Faces 4. Se cambian a rutas absolutas del contexto (`/images/…`).
- `f:validateLength rendered="…"` usa un atributo que el validador no tiene; ya generaba errores `SEVERE` en 2012 y se quita.
- Patrones de fecha `yyy-MM-dd` y `YYYY-MM-dd` (ver defecto D2).

## 8. APIs obsoletas en Java 17

| Ubicación | API | Situación en Java 17 |
|---|---|---|
| `AccesoDatos.finalize()` | `Object.finalize` | Obsoleta, marcada para eliminación |
| `AccesoDatos.conectar()` | `Class.forName(…).newInstance()` | Obsoleta; innecesaria desde JDBC 4 |
| `AccesoDatos.convierteAVector` | `new Float/Long/Integer/Double(…)` | Constructores marcados para eliminación |
| Modelo | `Vector` y tipos crudos | Funciona; genera avisos de tipos sin comprobar |
| `AccesoDatos.toString()` | — | Imprime usuario y contraseña de la base |

## 9. Defectos heredados encontrados

D1, D2, D3, D5, D6 y D9 se comprobaron al ejecutar la línea base; los demás salen de revisar el código y los archivos del proyecto.

| # | Defecto | Efecto observado | Decisión |
|---|---|---|---|
| D1 | SQL armado concatenando texto en `Articulo`, `Usuario` y `Cliente` | Un nombre con apóstrofo («O'Neil») produce `syntax error at or near "Neil"`; es inyección SQL | **Corregir** con `PreparedStatement` |
| D2 | El alta usa el patrón `YYYY-MM-dd` (año de la semana) | La fecha 2015-04-29 se guardó como 2014-12-27 | **Corregir** a `yyyy-MM-dd` |
| D3 | `modificar()` suma un día a la fecha para compensar que el convertidor usa UTC | Solo es correcto si el servidor está en una zona al oeste de UTC | **Corregir** con la zona del sistema en el convertidor |
| D4 | Credenciales de la base escritas en `AccesoDatos` y contraseñas de usuarios en texto plano | Riesgo de seguridad | Credenciales: **mover** a un recurso JDBC de GlassFish. Contraseñas: documentar |
| D5 | El login incorrecto devuelve `failure`, que no tiene página, y `login.xhtml` no muestra mensajes | El usuario no ve ningún aviso; solo aparece un error de desarrollo | **Corregir** con un mensaje en la misma página |
| D6 | `llenado.sql` inserta el cliente `opp`, que no existe en `usuario` | Falla la llave foránea; no hay clientes y `opp026` no puede entrar | **Corregir** el script (`opp026`) |
| D7 | `Cliente.insertar()` arma un SQL inválido y `registrarCliente.xhtml` no está enlazado ni tiene destino | El registro de clientes nunca funcionó | Documentar; fuera del alcance |
| D8 | `FiltroAcceso` no está registrado en `web.xml` | No protege nada; la protección real está en las vistas | Migrar sin registrar, para no cambiar el comportamiento |
| D9 | `dist/proyectoUII.war` es anterior a las fuentes | El WAR distribuido falla al modificar artículos | Se usa el código fuente como referencia |
| D10 | Validaciones con errores en `insertar()` y `modificar()` (comprueba `clave` dos veces; `bajaLogica < 0 && > 1` nunca es verdadero) | Reglas de datos incompletas | **Corregir** la condición |
| D11 | Copias sin uso: `consultarCatalogo_1/_2.xhtml`, `js/*_1.js`, `images2/`, `resources/css/` | Unos 2 MB duplicados | **Eliminar** las vistas duplicadas; documentar el resto |
| D12 | Una conexión nueva por operación con `DriverManager` | Lento bajo carga | **Usar** el pool del servidor |

## 10. Plan de migración por prioridad

| Paso | Tarea | Esfuerzo |
|---|---|---|
| 1 | Línea base: ejecutar la versión 2012 y registrar sus pantallas | 2 h |
| 2 | Construcción con Maven y `--release 17` | 2 h |
| 3 | Migrar `javax.*` a `jakarta.*` | 1 h |
| 4 | Sustituir managed beans por CDI y corregir el login con `Identificado` | 2 h |
| 5 | Actualizar `web.xml`, añadir `faces-config.xml` y `beans.xml` | 1 h |
| 6 | Actualizar espacios de nombres y rutas de las plantillas | 2 h |
| 7 | Acceso a datos: recurso JDBC, `PreparedStatement` y APIs obsoletas (D1, D4, D12) | 3 h |
| 8 | Corregir fechas, login y validaciones (D2, D3, D5, D10) | 1.5 h |
| 9 | Scripts SQL en UTF-8 para PostgreSQL 16 (D6) | 1 h |
| 10 | Desplegar en GlassFish 8 y comparar con la línea base | 2 h |
| 11 | Pruebas unitarias y de integración | 4 h |
| 12 | Extensión: filtro y paginación del catálogo | 4 h |
| 13 | README, registro de cambios y presentación | 3 h |
| | **Total** | **28.5 h** |

## 11. Riesgos

| Riesgo | Mitigación |
|---|---|
| GlassFish 8 requiere JDK 21 y la empresa usará Java 17 | Compilar con `--release 17`; el WAR también funciona en GlassFish 7.1 con Java 17 |
| Fechas desplazadas por zonas horarias | Convertidor con la zona del sistema y pruebas de alta y modificación |
| Codificación Latin-1 de los scripts | Convertir a UTF-8 y crear la base en UTF-8 |
| Cambios de comportamiento no deseados | Recorrer las mismas 15 pantallas antes y después |
