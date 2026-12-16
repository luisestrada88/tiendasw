# SOFT W-LEARN: tienda de software en Jakarta Faces

Aplicación web de 2012 (JSF 2.1, Java 6, Tomcat 7) migrada en 2026 a **Jakarta EE 11** sobre **GlassFish 8.0.5**, compilada con `--release 17`. Se amplió con **filtro y paginación del catálogo**.

Funciones:

- Cualquier visitante consulta el catálogo y lo filtra por nombre, marca y tipo.
- El administrador inicia sesión y da de alta, modifica o da de baja lógica los artículos.
- El cliente inicia sesión y ve las opciones de compra (el carrito no está implementado desde 2012).

## Requisitos

| Componente | Versión |
|---|---|
| JDK | 21 o posterior para ejecutar GlassFish 8; el código se compila con `--release 17` |
| Maven | 3.9 o posterior |
| PostgreSQL | 14 o posterior |
| GlassFish | 8.0.5 (Jakarta EE 11, Jakarta Faces 4.1) |

GlassFish 8 exige JDK 21. Si el servidor de la empresa debe quedarse en Java 17, el mismo WAR se despliega en GlassFish 7.1, que usa Jakarta EE 10 y Faces 4.0. Esa combinación no se probó en este trabajo.

## 1. Base de datos

```bash
sudo -u postgres psql -c "CREATE DATABASE tiendasw ENCODING 'UTF8' TEMPLATE template0"
sudo -u postgres psql -d tiendasw -f script/creacion.sql
sudo -u postgres psql -d tiendasw -f script/llenado.sql
```

`creacion.sql` también crea el usuario `usrtiendasw` (contraseña `usrtiendasw`, solo para desarrollo).

## 2. Compilación

```bash
mvn clean package
```

Genera `target/proyectoUII.war` y ejecuta las 37 pruebas unitarias.

## 3. Configuración de GlassFish

Con GlassFish 8.0.5 descomprimido y el dominio iniciado (`asadmin start-domain`):

```bash
GLASSFISH_HOME=/ruta/a/glassfish8 ./scripts/configurar-glassfish.sh
```

El script instala el controlador de PostgreSQL 42.7.15 en el dominio, crea el pool `tiendaswPool` y el recurso `jdbc/tiendasw`, fija la zona horaria y reinicia el dominio. Si la base no está en `localhost`, define `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD` antes de ejecutarlo.

## 4. Despliegue

```bash
$GLASSFISH_HOME/bin/asadmin deploy --force=true target/proyectoUII.war
```

Abre <http://localhost:8080/proyectoUII>. Es la misma dirección que tenía en 2012.

## Credenciales de prueba

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `123456` | Administrador: alta, modificación y baja de artículos |
| `opp026` | `123456` | Cliente: ve las opciones de compra |

Son las del script original. Las contraseñas se guardan en texto plano, como en 2012 (ver «Pendientes»).

## Pruebas

```bash
mvn test                      # 37 pruebas unitarias, sin base ni servidor
mvn verify -Pintegracion      # además, 13 pruebas de integración
```

Las pruebas de integración necesitan la base cargada y, para `AplicacionWebIT`, la aplicación desplegada. Si falta alguna, se omiten. Para otra base o servidor:

```bash
mvn verify -Pintegracion -Ddb.url=jdbc:postgresql://host:5432/tiendasw -Dapp.url=http://host:8080/proyectoUII
```

`ArticuloIT` crea y borra artículos con clave `IT…`; no modifica los datos del script.

## Verificación contra la versión de 2012

`verificacion/flujos.py` (Python 3 y Playwright) recorre 15 pantallas: inicio, catálogo, login, modificación, alta, baja y cierre de sesión.

```bash
python3 verificacion/flujos.py http://localhost:8080/proyectoUII salida/
```

- `verificacion/linea-base-2012/`: la versión original compilada desde sus fuentes, en Tomcat 7 y JDK 8.
- `verificacion/migrada-2026/`: esta versión en GlassFish 8.
- `verificacion/comparacion/`: seis pantallas lado a lado.

## Estructura

```
src/main/java/modelo/          Modelo y acceso a datos (SQL con PreparedStatement)
src/main/java/modelo/jbs/      Beans CDI usados por las vistas
src/main/java/modelo/validadores/  Validadores de Faces
src/main/webapp/               Vistas XHTML, plantillas, estilos e imágenes
src/test/java/                 Pruebas unitarias (*Test) y de integración (*IT)
script/                        Creación y llenado de la base
scripts/                       Configuración de GlassFish
docs/diagnostico.md            Informe de diagnóstico y plan de migración
docs/2012/                     Enunciado y diagramas originales
verificacion/                  Recorrido automatizado y capturas
```

## Pendientes conocidos

- Las contraseñas de los usuarios se guardan en texto plano. Conviene cifrarlas con un hash (por ejemplo, PBKDF2) al migrar a Jakarta Security.
- El registro de clientes (`registrarCliente.xhtml`) y el carrito nunca se terminaron en 2012.
- `FiltroAcceso` sigue sin registrarse, como en 2012; las vistas son las que restringen la edición.
- `AutoCAD` tiene como fecha de salida el año 1012 en los datos originales.

Los cambios están detallados en [CHANGELOG.md](CHANGELOG.md).
