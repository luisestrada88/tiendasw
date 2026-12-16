package modelo;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PaginacionTest {

    @Test
    void sinElementosHayUnaPaginaVacia() {
        Paginacion o = new Paginacion();
        o.setTotal(0);
        assertEquals(1, o.getTotalPaginas());
        assertEquals(0, o.getDesde());
        assertEquals(0, o.getHasta());
        assertFalse(o.isHayAnterior());
        assertFalse(o.isHaySiguiente());
    }

    @Test
    void calculaPaginasYRangos() {
        Paginacion o = new Paginacion();   // 3 por página
        o.setTotal(7);
        assertEquals(3, o.getTotalPaginas());
        o.irA(3);
        assertEquals(6, o.getInicio());
        assertEquals(7, o.getDesde());
        assertEquals(7, o.getHasta());
        assertTrue(o.isHayAnterior());
        assertFalse(o.isHaySiguiente());
    }

    @Test
    void nuncaSaleDelRango() {
        Paginacion o = new Paginacion();
        o.setTotal(4);
        o.irA(99);
        assertEquals(2, o.getPagina());
        o.irA(-5);
        assertEquals(1, o.getPagina());
    }

    @Test
    void siElTotalBajaLaPaginaSeAjusta() {
        Paginacion o = new Paginacion();
        o.setTotal(10);
        o.irA(4);
        o.setTotal(4);
        assertEquals(2, o.getPagina());
    }

    @Test
    void soloAceptaLosTamanosPermitidosYVuelveALaPrimera() {
        Paginacion o = new Paginacion();
        o.setTotal(20);
        o.irA(3);
        o.setTamano(6);
        assertEquals(6, o.getTamano());
        assertEquals(1, o.getPagina());
        o.setTamano(1000);
        assertEquals(6, o.getTamano());
    }
}
