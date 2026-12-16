package modelo.jbs;

import static org.junit.jupiter.api.Assertions.*;

import modelo.Cliente;
import modelo.Usuario;
import org.junit.jupiter.api.Test;

class IdentificadoTest {

    @Test
    void sinUsuarioNoEstaIdentificado() {
        Identificado o = new Identificado();
        assertFalse(o.isIdentificado());
        assertFalse(o.isAdministrador());
        assertFalse(o.isCliente());
    }

    @Test
    void unUsuarioQueNoEsClienteEsAdministrador() {
        Identificado o = new Identificado();
        o.setUsuario(new Usuario());
        assertTrue(o.isIdentificado());
        assertTrue(o.isAdministrador());
        assertFalse(o.isCliente());
    }

    @Test
    void unClienteNoEsAdministrador() {
        Identificado o = new Identificado();
        o.setUsuario(new Cliente());
        assertTrue(o.isCliente());
        assertFalse(o.isAdministrador());
    }
}
