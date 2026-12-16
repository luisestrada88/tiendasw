package modelo.validadores;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.faces.validator.ValidatorException;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Los validadores propios no usan FacesContext, así que se prueban sin servidor. */
class ValidadoresTest {

    private final ValidarUsuarioNombre oNombre = new ValidarUsuarioNombre();
    private final ValidarUsuarioPsswd oPsswd = new ValidarUsuarioPsswd();
    private final ValidarFechaSalida oFecha = new ValidarFechaSalida();

    @ParameterizedTest
    @ValueSource(strings = {"admin", "opp026", "abc", "a1b2c3d4e5f6g7h8i9j0"})
    void aceptaNombresDeUsuarioAlfanumericosDe3a20(String sNombre) {
        assertDoesNotThrow(() -> oNombre.validate(null, null, sNombre));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "admin'--", "con espacio", "ñandú", "a1b2c3d4e5f6g7h8i9j0k"})
    void rechazaNombresConOtrosCaracteresOLongitud(String sNombre) {
        ValidatorException e = assertThrows(ValidatorException.class, () -> oNombre.validate(null, null, sNombre));
        assertEquals("nombre incorrecto", e.getFacesMessage().getSummary());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456", "abcDEF123456"})
    void aceptaContrasenasDe6a12(String sClave) {
        assertDoesNotThrow(() -> oPsswd.validate(null, null, sClave));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "abcDEF1234567", "' or '1'='1"})
    void rechazaContrasenasFueraDeFormato(String sClave) {
        assertThrows(ValidatorException.class, () -> oPsswd.validate(null, null, sClave));
    }

    @Test
    void aceptaCualquierFechaYaConvertida() {
        assertDoesNotThrow(() -> oFecha.validate(null, null, new Date()));
    }
}
