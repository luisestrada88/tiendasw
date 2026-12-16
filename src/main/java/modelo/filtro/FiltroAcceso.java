package modelo.filtro;

import java.io.IOException;
import jakarta.inject.Inject;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import modelo.jbs.Identificado;

/**
 * Filtro de acceso. Igual que en 2012, no está registrado en web.xml (defecto D8):
 * se conserva sin activar para no cambiar el comportamiento. Ahora consulta el
 * bean de sesión de CDI en lugar del atributo "oIdentificado" de la sesión.
 */
public class FiltroAcceso implements Filter {

	@Inject
	private Identificado oIdentificado;

	public void init(FilterConfig filterConfig) throws ServletException{
	}

	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
	throws IOException, ServletException{
		HttpServletResponse httpResponse = (HttpServletResponse)response;

		if (oIdentificado == null || !oIdentificado.isIdentificado()){
			httpResponse.sendRedirect("../index.xhtml");
		}else{
			chain.doFilter(request, response);
		}
	}

	public void destroy() {
	}
}
