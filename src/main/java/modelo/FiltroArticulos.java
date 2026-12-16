package modelo;

import java.io.Serializable;
import java.util.List;

/**
 * Criterios de búsqueda del catálogo (extensión de 2026).
 * Arma la condición SQL con parámetros; los valores nunca se concatenan.
 */
public class FiltroArticulos implements Serializable {
    private static final long serialVersionUID = 1L;

    private String nombre = "";
    private String marca = "";
    private String tipo = "";

    public String getNombre() { return this.nombre; }
    public void setNombre(String nombre) { this.nombre = limpiar(nombre); }
    public String getMarca() { return this.marca; }
    public void setMarca(String marca) { this.marca = limpiar(marca); }
    public String getTipo() { return this.tipo; }
    public void setTipo(String tipo) { this.tipo = limpiar(tipo); }

    public boolean isVacio() {
        return nombre.isEmpty() && marca.isEmpty() && tipo.isEmpty();
    }

    public void limpiar() {
        nombre = "";
        marca = "";
        tipo = "";
    }

    /**
     * Devuelve la cláusula where para articulo y agrega sus valores a plParametros.
     * El nombre se busca como texto contenido, sin distinguir mayúsculas.
     */
    public String condicion(List<Object> plParametros) {
        StringBuilder sb = new StringBuilder(" where bajalogica = 0");
        if (!nombre.isEmpty()) {
            sb.append(" and nombre ilike ? escape '\\'");
            plParametros.add("%" + escaparComodines(nombre) + "%");
        }
        if (!marca.isEmpty()) {
            sb.append(" and marca = ?");
            plParametros.add(sinEscape(marca));
        }
        if (!tipo.isEmpty()) {
            sb.append(" and tipo = ?");
            plParametros.add(sinEscape(tipo));
        }
        return sb.toString();
    }

    /** % y _ escritos por el usuario se buscan como texto, no como comodines. */
    static String escaparComodines(String psTexto) {
        return psTexto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** AccesoDatos convierte " en &quot; al leer; para comparar se usa el valor guardado. */
    private static String sinEscape(String psTexto) {
        return psTexto.replace("&quot;", "\"");
    }

    private static String limpiar(String psTexto) {
        return psTexto == null ? "" : psTexto.trim();
    }
}
