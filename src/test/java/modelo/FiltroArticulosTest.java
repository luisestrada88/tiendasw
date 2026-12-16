package modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FiltroArticulosTest {

    @Test
    void sinCriteriosSoloExcluyeLasBajas() {
        List<Object> l = new ArrayList<>();
        FiltroArticulos o = new FiltroArticulos();
        assertTrue(o.isVacio());
        assertEquals(" where bajalogica = 0", o.condicion(l));
        assertTrue(l.isEmpty());
    }

    @Test
    void combinaNombreMarcaYTipoConParametros() {
        FiltroArticulos o = new FiltroArticulos();
        o.setNombre("  office ");
        o.setMarca("Microsoft");
        o.setTipo("Ofimática");
        List<Object> l = new ArrayList<>();
        String s = o.condicion(l);
        assertEquals(" where bajalogica = 0 and nombre ilike ? escape '\\' and marca = ? and tipo = ?", s);
        assertEquals(List.of("%office%", "Microsoft", "Ofimática"), l);
    }

    @Test
    void elTextoDelUsuarioNoEntraAlSql() {
        FiltroArticulos o = new FiltroArticulos();
        o.setNombre("x' or '1'='1");
        List<Object> l = new ArrayList<>();
        assertFalse(o.condicion(l).contains("'1'"));
        assertEquals("%x' or '1'='1%", l.get(0));
    }

    @Test
    void losComodinesEscritosSeBuscanComoTexto() {
        assertEquals("100\\%", FiltroArticulos.escaparComodines("100%"));
        assertEquals("a\\_b", FiltroArticulos.escaparComodines("a_b"));
        assertEquals("c:\\\\", FiltroArticulos.escaparComodines("c:\\"));
    }

    @Test
    void comparaLaMarcaSinElEscapeDeComillas() {
        FiltroArticulos o = new FiltroArticulos();
        o.setMarca("Marca &quot;Libre&quot;");
        List<Object> l = new ArrayList<>();
        o.condicion(l);
        assertEquals("Marca \"Libre\"", l.get(0));
    }

    @Test
    void limpiarQuitaTodosLosCriterios() {
        FiltroArticulos o = new FiltroArticulos();
        o.setNombre("a");
        o.setTipo("b");
        o.setMarca(null);
        o.limpiar();
        assertTrue(o.isVacio());
    }
}
