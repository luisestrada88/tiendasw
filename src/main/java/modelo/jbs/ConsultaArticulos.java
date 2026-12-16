package modelo.jbs;

import modelo.Articulo;
import modelo.FiltroArticulos;
import modelo.Paginacion;
import java.io.Serializable;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

/**
 * Catálogo de artículos. Desde 2026 conserva el filtro y la página mientras
 * el usuario permanece en la vista, por eso pasó de @RequestScoped a @ViewScoped.
 */
@Named("oConsArticulos")
@ViewScoped
public class ConsultaArticulos implements Serializable {
    private static final long serialVersionUID = 1L;

    private Articulo[] arrArticulo = null;
    private final FiltroArticulos oFiltro = new FiltroArticulos();
    private final Paginacion oPaginacion = new Paginacion();
    private String[] arrMarcas = null;
    private String[] arrTipos = null;

    /** Artículos de la página actual; se consultan una vez por cambio de filtro o página. */
    public Articulo[] getLista() {
        if (arrArticulo == null) {
            Articulo oArticulo = new Articulo();
            try {
                oPaginacion.setTotal(oArticulo.contarFiltrados(oFiltro));
                arrArticulo = oArticulo.buscarPagina(oFiltro, oPaginacion.getInicio(), oPaginacion.getTamano());
            } catch (Exception e) {
                arrArticulo = new Articulo[0];
                e.printStackTrace();
            }
        }
        return arrArticulo;
    }

    public FiltroArticulos getFiltro() { return oFiltro; }
    /** El resumen y la paginación se muestran antes que la tabla: se carga primero la lista. */
    public Paginacion getPaginacion() {
        getLista();
        return oPaginacion;
    }
    public int[] getTamanos() { return Paginacion.TAMANOS; }

    public String[] getMarcas() {
        if (arrMarcas == null) {
            try {
                arrMarcas = new Articulo().buscarMarcas();
            } catch (Exception e) {
                arrMarcas = new String[0];
                e.printStackTrace();
            }
        }
        return arrMarcas;
    }

    public String[] getTipos() {
        if (arrTipos == null) {
            try {
                arrTipos = new Articulo().buscarTipos();
            } catch (Exception e) {
                arrTipos = new String[0];
                e.printStackTrace();
            }
        }
        return arrTipos;
    }

    /** Aplica el filtro y el tamaño de página, y vuelve a la primera página. */
    public String buscar() {
        oPaginacion.irA(1);
        return recargar();
    }

    public String limpiar() {
        oFiltro.limpiar();
        return buscar();
    }

    public String primera() { oPaginacion.irA(1); return recargar(); }
    public String anterior() { oPaginacion.irA(oPaginacion.getPagina() - 1); return recargar(); }
    public String siguiente() { oPaginacion.irA(oPaginacion.getPagina() + 1); return recargar(); }
    public String ultima() { oPaginacion.irA(oPaginacion.getTotalPaginas()); return recargar(); }

    private String recargar() {
        arrArticulo = null;
        return null;   // permanece en la misma vista
    }
}
