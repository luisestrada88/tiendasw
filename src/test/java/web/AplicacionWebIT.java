package web;

import static org.junit.jupiter.api.Assertions.*;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Recorre la aplicación desplegada como lo haría un navegador: pide páginas,
 * llena los formularios de Faces (incluido el ViewState) y revisa el HTML.
 * Se omite si la aplicación no responde en app.url.
 */
class AplicacionWebIT {

    private static final String BASE = System.getProperty("app.url", "http://localhost:8080/proyectoUII");
    private static final Pattern INPUT = Pattern.compile("<input([^>]*)>");
    private HttpClient oCliente;

    @BeforeEach
    void iniciar() {
        oCliente = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        try {
            get("/faces/index.xhtml");
        } catch (Exception e) {
            Assumptions.abort("La aplicación no responde en " + BASE);
        }
    }

    private HttpResponse<String> get(String sRuta) throws Exception {
        return oCliente.send(HttpRequest.newBuilder(URI.create(BASE + sRuta)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String atributo(String sAtributos, String sNombre) {
        Matcher m = Pattern.compile("\\b" + sNombre + "=\"([^\"]*)\"").matcher(sAtributos);
        return m.find() ? m.group(1).replace("&amp;", "&") : null;
    }

    /** Envía el formulario que contiene sCampo, con los valores dados y el botón indicado. */
    private HttpResponse<String> enviar(String sHtml, String sCampo, Map<String, String> mValores, String sBoton)
            throws Exception {
        int nCampo = sHtml.indexOf(sCampo);
        assertTrue(nCampo > 0, "no se encontró el campo " + sCampo);
        int nInicio = sHtml.lastIndexOf("<form", nCampo);
        int nFin = sHtml.indexOf("</form>", nCampo);
        String sForm = sHtml.substring(nInicio, nFin);
        String sAccion = atributo(sForm.substring(0, sForm.indexOf('>')), "action");

        Map<String, String> mDatos = new LinkedHashMap<>();
        Matcher m = INPUT.matcher(sForm);
        while (m.find()) {
            String sAttr = m.group(1);
            String sNombre = atributo(sAttr, "name");
            String sTipo = atributo(sAttr, "type");
            if (sNombre == null) continue;
            if ("submit".equals(sTipo)) {
                if (sBoton.equals(atributo(sAttr, "value"))) mDatos.put(sNombre, sBoton);
                continue;
            }
            String sValor = atributo(sAttr, "value");
            for (Map.Entry<String, String> e : mValores.entrySet()) {
                if (sNombre.endsWith(":" + e.getKey())) sValor = e.getValue();
            }
            mDatos.put(sNombre, sValor == null ? "" : sValor);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : mDatos.entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)).append('=')
              .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        String sUrl = URI.create(BASE + "/").resolve(sAccion).toString();
        return oCliente.send(HttpRequest.newBuilder(URI.create(sUrl))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(sb.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> login(String sUsuario, String sClave) throws Exception {
        String sHtml = get("/faces/login.xhtml").body();
        return enviar(sHtml, "txtCve", Map.of("txtCve", sUsuario, "txtPwd", sClave), "Login");
    }

    @Test
    void elCatalogoPublicoMuestraArticulosSinBotonesDeEdicion() throws Exception {
        HttpResponse<String> r = get("/faces/consultarCatalogo.xhtml");
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("Office 2010"));
        assertTrue(r.body().contains("Ofimática"), "UTF-8 de extremo a extremo");
        assertFalse(r.body().contains("value=\"Modificar\""));
    }

    @Test
    void lasImagenesDelCatalogoSeSirven() throws Exception {
        String sHtml = get("/faces/consultarCatalogo.xhtml").body();
        Matcher m = Pattern.compile("src=\"(/proyectoUII/imagenes/SW00001\\.jpg)[^\"]*\"").matcher(sHtml);
        assertTrue(m.find(), "la ruta de la imagen es absoluta");
        HttpResponse<String> r = oCliente.send(HttpRequest.newBuilder(URI.create(BASE.replace("/proyectoUII", "") + m.group(1))).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.ISO_8859_1));
        assertEquals(200, r.statusCode());
    }

    @Test
    void laEdicionSinSesionEstaRestringida() throws Exception {
        assertTrue(get("/faces/articuloEdicion.xhtml").body().contains("Secci&oacute;n restringida")
                || get("/faces/articuloEdicion.xhtml").body().contains("Sección restringida"));
    }

    @Test
    void elLoginIncorrectoMuestraUnAviso() throws Exception {
        String sHtml = login("admin", "999999").body();
        assertTrue(sHtml.contains("Usuario o contraseña incorrectos."), "D5");
        assertFalse(sHtml.contains("Bienvenido admin"));
    }

    @Test
    void elAdministradorVeLasAccionesDeEdicion() throws Exception {
        assertTrue(login("admin", "123456").body().contains("Bienvenido admin"));
        String sHtml = get("/faces/consultarCatalogo.xhtml").body();
        assertTrue(sHtml.contains("value=\"Modificar\""));
        assertTrue(sHtml.contains("value=\"Agregar\""));
    }

    @Test
    void elClienteVeLaCompraPeroNoLaEdicion() throws Exception {
        assertTrue(login("opp026", "123456").body().contains("Bienvenido opp026"));
        String sHtml = get("/faces/consultarCatalogo.xhtml").body();
        assertTrue(sHtml.contains("Agregar al carrito"));
        assertFalse(sHtml.contains("value=\"Modificar\""));
    }
}
