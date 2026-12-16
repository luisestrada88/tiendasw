package modelo;

import java.io.Serializable;

/**
 * Estado de la paginación de una lista (extensión de 2026).
 * Las páginas se numeran desde 1 y la página actual siempre es válida.
 */
public class Paginacion implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Tamaños que puede elegir el usuario; el primero es el predeterminado. */
    public static final int[] TAMANOS = {3, 6, 12};

    private int nPagina = 1;
    private int nTamano = TAMANOS[0];
    private int nTotal = 0;

    public int getPagina() { return nPagina; }
    public int getTamano() { return nTamano; }
    public int getTotal() { return nTotal; }

    /** Cambia el tamaño de página; un valor no permitido se ignora. Vuelve a la primera. */
    public void setTamano(int pnTamano) {
        for (int n : TAMANOS) {
            if (n == pnTamano) {
                nTamano = pnTamano;
                nPagina = 1;
            }
        }
    }

    /** Registra cuántos elementos hay y ajusta la página si quedó fuera de rango. */
    public void setTotal(int pnTotal) {
        nTotal = Math.max(0, pnTotal);
        nPagina = Math.min(nPagina, getTotalPaginas());
    }

    public void irA(int pnPagina) {
        nPagina = Math.max(1, Math.min(pnPagina, getTotalPaginas()));
    }

    public int getTotalPaginas() {
        return Math.max(1, (nTotal + nTamano - 1) / nTamano);
    }

    /** Desplazamiento del primer elemento de la página (para OFFSET). */
    public int getInicio() { return (nPagina - 1) * nTamano; }

    /** Posición, contando desde 1, del primer y del último elemento mostrados. */
    public int getDesde() { return nTotal == 0 ? 0 : getInicio() + 1; }
    public int getHasta() { return Math.min(getInicio() + nTamano, nTotal); }

    public boolean isHayAnterior() { return nPagina > 1; }
    public boolean isHaySiguiente() { return nPagina < getTotalPaginas(); }
}
