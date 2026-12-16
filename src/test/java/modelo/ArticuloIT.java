package modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;

/**
 * Integración del modelo con PostgreSQL. Usa la base de los scripts de script/
 * y solo crea o borra artículos con clave que empieza con "IT".
 * Se omite si la base no está disponible.
 */
class ArticuloIT {

    private static PGSimpleDataSource oDs;

    @BeforeAll
    static void conectar() {
        oDs = new PGSimpleDataSource();
        oDs.setUrl(System.getProperty("db.url", "jdbc:postgresql://localhost:5432/tiendasw"));
        oDs.setUser(System.getProperty("db.usuario", "usrtiendasw"));
        oDs.setPassword(System.getProperty("db.contrasena", "usrtiendasw"));
        try (Connection c = oDs.getConnection()) {
            Assumptions.assumeTrue(c.isValid(2), "PostgreSQL no responde");
        } catch (Exception e) {
            Assumptions.abort("PostgreSQL no disponible: " + e.getMessage());
        }
        AccesoDatos.setOrigenDatos(oDs);
    }

    @AfterEach
    void limpiar() throws Exception {
        try (Connection c = oDs.getConnection();
             PreparedStatement st = c.prepareStatement("delete from articulo where clave like 'IT%'")) {
            st.executeUpdate();
        }
    }

    private static Date fecha(int a, int m, int d) {
        return Date.from(LocalDate.of(a, m, d).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static Articulo nuevo(String sClave) {
        Articulo o = new Articulo();
        o.setClave(sClave);
        o.setNombre("Editor de O'Neil");
        o.setMarca("Marca \"Libre\"");
        o.setFechaSalida(fecha(2015, 4, 29));
        o.setTipo("Desarrollo");
        o.setPrecio(1999.5f);
        o.setExistencia(5);
        o.setRequisitosHW("RAM: 1 GB");
        o.setRequisitosSW("¿Windows? Sí");
        o.setDescripcion("Texto con ' apóstrofo, ; punto y coma y ? signo");
        o.setImagen(sClave);
        return o;
    }

    @Test
    void elCatalogoTraeLosArticulosDelScript() throws Exception {
        Articulo[] aLista = new Articulo().buscarTodos();
        assertTrue(Arrays.stream(aLista).anyMatch(a -> a.getClave().equals("SW00001")
                && a.getNombre().equals("Office 2010") && a.getTipo().equals("Ofimática")));
    }

    @Test
    void altaModificacionYBajaLogicaConservanLosDatos() throws Exception {
        assertEquals(1, nuevo("IT00001").insertar());

        Articulo oLeido = new Articulo();
        oLeido.setClave("IT00001");
        assertTrue(oLeido.buscar());
        assertEquals("Editor de O'Neil", oLeido.getNombre());
        assertEquals("Marca &quot;Libre&quot;", oLeido.getMarca(), "se conserva el escape de 2012");
        assertEquals("Texto con ' apóstrofo, ; punto y coma y ? signo", oLeido.getDescripcion());
        assertEquals(1999.5f, oLeido.getPrecio());
        // D2 y D3: la fecha se guarda tal como se escribió.
        assertEquals(fecha(2015, 4, 29), oLeido.getFechaSalida());

        oLeido.setMarca("Otra");
        oLeido.setExistencia(0);
        assertEquals(1, oLeido.modificar());
        Articulo oOtraVez = new Articulo();
        oOtraVez.setClave("IT00001");
        assertTrue(oOtraVez.buscar());
        assertEquals(0, oOtraVez.getExistencia());
        assertEquals(fecha(2015, 4, 29), oOtraVez.getFechaSalida(), "modificar ya no suma un día");

        assertEquals(1, oOtraVez.eliminar());
        Articulo oBorrado = new Articulo();
        oBorrado.setClave("IT00001");
        assertFalse(oBorrado.buscar(), "la baja lógica lo oculta");
        assertTrue(Arrays.stream(new Articulo().buscarTodos()).noneMatch(a -> a.getClave().equals("IT00001")));
    }

    @Test
    void filtraYPaginaElCatalogo() throws Exception {
        for (int i = 1; i <= 5; i++) {
            Articulo o = nuevo("IT0000" + i);
            o.setNombre("Prueba de paginación " + i);
            o.setMarca("MarcaIT");
            o.setTipo("PruebaIT");
            o.insertar();
        }
        nuevo("IT00009").insertar();   // otra marca y tipo, mismo nombre base
        Articulo oBaja = new Articulo();
        oBaja.setClave("IT00005");
        oBaja.eliminar();   // las bajas no aparecen

        FiltroArticulos oFiltro = new FiltroArticulos();
        oFiltro.setNombre("PAGINACIÓN");
        oFiltro.setMarca("MarcaIT");
        Articulo oArt = new Articulo();
        assertEquals(4, oArt.contarFiltrados(oFiltro));

        Articulo[] aPag1 = oArt.buscarPagina(oFiltro, 0, 3);
        Articulo[] aPag2 = oArt.buscarPagina(oFiltro, 3, 3);
        assertArrayEquals(new String[] {"IT00001", "IT00002", "IT00003"},
                Arrays.stream(aPag1).map(Articulo::getClave).toArray());
        assertArrayEquals(new String[] {"IT00004"}, Arrays.stream(aPag2).map(Articulo::getClave).toArray());

        oFiltro.limpiar();
        oFiltro.setTipo("PruebaIT");
        assertEquals(4, oArt.contarFiltrados(oFiltro));
        assertTrue(Arrays.asList(oArt.buscarTipos()).contains("PruebaIT"));
        assertTrue(Arrays.asList(oArt.buscarMarcas()).contains("MarcaIT"));

        oFiltro.limpiar();
        oFiltro.setNombre("100%");
        assertEquals(0, oArt.contarFiltrados(oFiltro), "el % escrito no es comodín");
    }

    @Test
    void loginDeAdministradorYDeCliente() throws Exception {
        Usuario oAdmin = new Usuario();
        oAdmin.setClave("admin");
        oAdmin.setPsswd("123456");
        assertTrue(oAdmin.buscarCvePwd());

        Cliente oCliente = new Cliente();
        oCliente.setClave("opp026");
        oCliente.setPsswd("123456");
        assertTrue(oCliente.buscarCvePwd(), "D6: el cliente de prueba ya existe");
        assertEquals("Oscar", oCliente.getNombreUsuario());
    }

    @Test
    void elLoginNoAdmiteInyeccionSql() throws Exception {
        Usuario o = new Usuario();
        o.setClave("admin");
        o.setPsswd("' or '1'='1");
        assertFalse(o.buscarCvePwd());
    }
}
