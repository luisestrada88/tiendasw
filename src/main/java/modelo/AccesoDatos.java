package modelo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Vector;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * Clase que realiza el acceso a la base de datos.
 * Autor original: Beatriz A. Olivares Zepahua (enero de 2004).
 *
 * Desde la migración a Jakarta EE las conexiones salen del pool del servidor
 * (recurso JDBC jdbc/tiendasw) en lugar de DriverManager con credenciales
 * escritas en el código. Se conserva la interfaz pública de 2012: conectar,
 * ejecutarConsulta, ejecutarComando y desconectar.
 */
public final class AccesoDatos {

    /** Nombre JNDI del recurso JDBC que se crea en GlassFish. */
    public static final String RECURSO_JNDI = "jdbc/tiendasw";

    private static DataSource oOrigenDatos;  // Fijado por las pruebas; si es nulo se busca en JNDI
    private Connection oConexion;            // La conexión

    public AccesoDatos() {
    }

    /** Permite a las pruebas usar una base sin servidor de aplicaciones. */
    static synchronized void setOrigenDatos(DataSource poOrigen) {
        oOrigenDatos = poOrigen;
    }

    private static synchronized DataSource origenDatos() throws NamingException {
        if (oOrigenDatos == null) {
            oOrigenDatos = (DataSource) new InitialContext().lookup(RECURSO_JNDI);
        }
        return oOrigenDatos;
    }

    /**
     * Obtiene una conexión del pool.
     */
    public void conectar() throws Exception {
        oConexion = origenDatos().getConnection();
    }

    /**
     * Devuelve la conexión al pool.
     */
    public void desconectar() throws Exception {
        if (oConexion != null) {
            oConexion.close();
            oConexion = null;
        }
    }

    /**
     * Realiza una consulta a la base de datos y retorna un vector de resultados.
     * Los valores se pasan como parámetros (?) y nunca se concatenan al SQL.
     */
    public synchronized Vector ejecutarConsulta(String psQuery, Object... paParametros) throws Exception {
        try (PreparedStatement stmt = preparar(psQuery, paParametros);
             ResultSet rset = stmt.executeQuery()) {
            ResultSetMetaData rsmd = rset.getMetaData();
            return convierteAVector(rset, rsmd, rsmd.getColumnCount());
        }
    }

    /**
     * Realiza una petición de modificación de datos, retornando
     * un int con el número de registros afectados.
     */
    public synchronized int ejecutarComando(String psStatement, Object... paParametros)
            throws Exception {
        int ret = 0;
        boolean bAutoCommit = oConexion.getAutoCommit();
        try (PreparedStatement stmt = preparar(psStatement, paParametros)) {
            oConexion.setAutoCommit(false);
            ret = stmt.executeUpdate();
            oConexion.commit();
        } catch (SQLException e) {
            oConexion.rollback();
            throw e;
        } finally {
            oConexion.setAutoCommit(bAutoCommit);
        }
        return ret;
    }

    /**
     * Ejecuta varias modificaciones en una sola transacción, como hacía la
     * versión de 2012 que recibía un Vector de sentencias.
     * paParametros[i] son los parámetros de pasSentencias[i].
     */
    public synchronized int ejecutarComandos(String[] pasSentencias, Object[][] paParametros)
            throws Exception {
        int ret = 0;
        boolean bAutoCommit = oConexion.getAutoCommit();
        try {
            oConexion.setAutoCommit(false);
            for (int i = 0; i < pasSentencias.length; i++) {
                try (PreparedStatement stmt = preparar(pasSentencias[i], paParametros[i])) {
                    ret += stmt.executeUpdate();
                }
            }
            oConexion.commit();
        } catch (SQLException e) {
            oConexion.rollback();
            throw e;
        } finally {
            oConexion.setAutoCommit(bAutoCommit);
        }
        return ret;
    }

    private PreparedStatement preparar(String psSql, Object... paParametros) throws SQLException {
        PreparedStatement stmt = oConexion.prepareStatement(psSql);
        for (int i = 0; i < paParametros.length; i++) {
            stmt.setObject(i + 1, paParametros[i]);
        }
        return stmt;
    }

    /**
     * Recorre un result set y entrega el vector resultante.
     */
    private Vector convierteAVector(ResultSet rset, ResultSetMetaData rsmd, int nNumCols)
            throws Exception {
        Vector vrset = new Vector();
        Vector vrsettmp = null;

        while (rset.next()) {
            vrsettmp = new Vector();
            for (int i = 1; i <= nNumCols; i++) {
                switch (rsmd.getColumnType(i)) {
                case Types.REAL:
                    vrsettmp.addElement(Float.valueOf(rset.getFloat(i)));
                    break;
                case Types.CHAR:
                case Types.VARCHAR:
                    vrsettmp.addElement(doubleQuote(rset.getString(i)));
                    break;
                case Types.INTEGER:
                    vrsettmp.addElement(Long.valueOf(rset.getLong(i)));
                    break;
                case Types.SMALLINT:
                    vrsettmp.addElement(Integer.valueOf(rset.getInt(i)));
                    break;
                case Types.BIGINT:
                case Types.NUMERIC:
                case Types.DECIMAL:
                case Types.DOUBLE:
                    vrsettmp.addElement(Double.valueOf(rset.getDouble(i)));
                    break;
                case Types.DATE:
                case Types.TIME:
                case Types.TIMESTAMP:
                    vrsettmp.addElement(rset.getTimestamp(i) == null ? null : new Date(rset.getTimestamp(i).getTime()));
                    break;
                default:
                    vrsettmp.addElement("" + rset.getString(i));
                }
            }
            vrset.addElement(vrsettmp);
        }
        return vrset;
    }

    /**
     * Imprime en forma adecuada este objeto, sin credenciales.
     */
    @Override
    public String toString() {
        return "AccesoDatos[recurso=" + RECURSO_JNDI + ", conectado=" + (oConexion != null) + "]";
    }

    /**
     * Si la cadena contiene comillas en la base de datos, convierte a código.
     * @return String cadena sin las comillas internas.
     */
    static String doubleQuote(String psCadena) {
        if (psCadena == null) {
            return "";
        }
        return psCadena.replace("\"", "&quot;");
    }
}
