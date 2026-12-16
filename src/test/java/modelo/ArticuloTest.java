package modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import org.junit.jupiter.api.Test;

class ArticuloTest {

    private static Date fecha(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static Articulo articuloCompleto() {
        Articulo o = new Articulo();
        o.setClave("SW00050");
        o.setNombre("Producto");
        o.setMarca("Marca");
        o.setFechaSalida(fecha(LocalDate.now().minusYears(1)));
        o.setTipo("Desarrollo");
        o.setPrecio(10f);
        o.setExistencia(3);
        o.setRequisitosHW("HW");
        o.setRequisitosSW("SW");
        o.setDescripcion("Descripción");
        o.setImagen("SW00050");
        return o;
    }

    @Test
    void estaDisponibleSiYaSalioYHayExistencia() {
        Articulo o = articuloCompleto();
        assertTrue(o.isPublicado());
        assertTrue(o.isDisponible());
        assertEquals("Agregar al carrito", o.getMsg());
        assertEquals("cbCantidad", o.getChk());
    }

    @Test
    void sinExistenciaSoloSePuedeApartar() {
        Articulo o = articuloCompleto();
        o.setExistencia(0);
        assertFalse(o.isDisponible());
        assertEquals("Apartar", o.getMsg());
        assertEquals("cbApartado", o.getChk());
    }

    @Test
    void conFechaFuturaNoEstaPublicado() {
        Articulo o = articuloCompleto();
        o.setFechaSalida(fecha(LocalDate.now().plusDays(30)));
        assertFalse(o.isPublicado());
        assertFalse(o.isDisponible());
    }

    @Test
    void insertarExigeNombre() {
        // D10: en 2012 se comprobaba la clave dos veces y un nombre vacío pasaba.
        Articulo o = articuloCompleto();
        o.setNombre("");
        Exception e = assertThrows(Exception.class, o::insertar);
        assertTrue(e.getMessage().contains("faltan datos"));
    }

    /** Sin servidor, un artículo válido llega hasta la base y falla allí, no en la validación. */
    private static void pasaLaValidacion(org.junit.jupiter.api.function.Executable op) {
        Exception e = assertThrows(Exception.class, op);
        assertFalse(String.valueOf(e.getMessage()).contains("faltan datos"), e.getMessage());
    }

    private static void fallaLaValidacion(org.junit.jupiter.api.function.Executable op) {
        Exception e = assertThrows(Exception.class, op);
        assertTrue(e.getMessage().contains("faltan datos"), e.getMessage());
    }

    @Test
    void modificarPermiteExistenciaCero() {
        // D10: en 2012 un artículo agotado (AutoCAD) no se podía modificar.
        Articulo o = articuloCompleto();
        o.setExistencia(0);
        pasaLaValidacion(o::modificar);
    }

    @Test
    void modificarRechazaExistenciaNegativaYBajaLogicaFueraDeRango() {
        Articulo o = articuloCompleto();
        o.setExistencia(-1);
        fallaLaValidacion(o::modificar);
        o.setExistencia(1);
        o.setBajaLogica(2);
        fallaLaValidacion(o::modificar);
    }

    @Test
    void buscarYEliminarExigenClave() {
        Articulo o = new Articulo();
        assertThrows(Exception.class, o::buscar);
        assertThrows(Exception.class, o::eliminar);
    }

    @Test
    void escapaComillasDoblesComoEn2012() {
        assertEquals("Disco &quot;SSD&quot;", AccesoDatos.doubleQuote("Disco \"SSD\""));
        assertEquals("", AccesoDatos.doubleQuote(null));
    }
}
