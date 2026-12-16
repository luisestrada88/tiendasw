#!/usr/bin/env bash
# Prepara un dominio de GlassFish 8 para la aplicación:
#   1. instala el controlador JDBC de PostgreSQL en el dominio,
#   2. crea el pool de conexiones y el recurso jdbc/tiendasw,
#   3. hace que el servidor use la zona horaria de la tienda.
# Uso: GLASSFISH_HOME=/ruta/glassfish8 ./scripts/configurar-glassfish.sh
# Variables opcionales: DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD, ZONA_HORARIA.
set -euo pipefail

: "${GLASSFISH_HOME:?Indica la carpeta de GlassFish en GLASSFISH_HOME}"
ASADMIN="$GLASSFISH_HOME/bin/asadmin"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-tiendasw}"
DB_USER="${DB_USER:-usrtiendasw}"
DB_PASSWORD="${DB_PASSWORD:-usrtiendasw}"
ZONA_HORARIA="${ZONA_HORARIA:-America/Mexico_City}"
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"

# El controlador se descarga con Maven a ~/.m2 la primera vez.
mvn -q -f "$RAIZ/pom.xml" dependency:copy -Dartifact=org.postgresql:postgresql:42.7.15 -DoutputDirectory="$RAIZ/target/driver"
"$ASADMIN" add-library "$RAIZ"/target/driver/postgresql-*.jar || true

"$ASADMIN" create-jdbc-connection-pool \
  --datasourceclassname org.postgresql.ds.PGSimpleDataSource \
  --restype javax.sql.DataSource \
  --isconnectvalidatereq=true --validationmethod=custom-validation \
  --validationclassname=org.glassfish.api.jdbc.validation.PostgresConnectionValidation \
  --failconnection=true \
  --property "serverName=$DB_HOST:portNumber=$DB_PORT:databaseName=$DB_NAME:user=$DB_USER:password=$DB_PASSWORD" \
  tiendaswPool || true
"$ASADMIN" create-jdbc-resource --connectionpoolid tiendaswPool jdbc/tiendasw || true
"$ASADMIN" ping-connection-pool tiendaswPool

"$ASADMIN" create-jvm-options "-Duser.timezone=$ZONA_HORARIA" || true
"$ASADMIN" restart-domain
echo "GlassFish listo. Despliega con: $ASADMIN deploy --force=true target/proyectoUII.war"
