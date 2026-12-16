package modelo.jbs;
import modelo.Articulo;
import java.io.Serializable;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;

@Named("oEdicion")
@SessionScoped
public class EdicionArticulo implements Serializable {
    private String sOpe = "";
    private String claveArticulo = "";
    //private String sDescOpe = "";
    private Articulo oArticulo = new Articulo();
    
    public String almacena() {
        String sRet = "consultarCatalogo";
        int nAfec = 0;
        
        try {
            if (this.sOpe.equals("insertar"))
                nAfec = this.oArticulo.insertar();
            else if (this.sOpe.equals("eliminar"))
                nAfec = this.oArticulo.eliminar();
            else
                nAfec = this.oArticulo.modificar();
            if (nAfec <1) {
                /* D5: "failure" no tenía página; se queda en la misma con un aviso. */
                sRet = null;
                avisar("No se encontró el artículo; no se guardó ningún cambio.");
            }
            sOpe = "";
            claveArticulo = "";
            oArticulo = new Articulo();
        } catch(Exception e) {
            sRet = null;
            avisar("No se pudo guardar el artículo. Revisa que todos los datos estén completos.");
            e.printStackTrace();
        }
        return sRet;
    }

    private void avisar(String sTexto) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, sTexto, sTexto));
    }
    
    public void setArticulo(Articulo oArticulo) {
        this.oArticulo = oArticulo;
    }
    public Articulo getArticulo() {
        /* Solo se busca cuando hay una clave; en un alta no la hay y antes
           se registraba una excepción en cada página. */
        if((oArticulo.getClave() == null || oArticulo.getClave().equals(""))
                && claveArticulo != null && !claveArticulo.equals("")) {
            try {
                oArticulo.setClave(claveArticulo);
                oArticulo.buscar();
            } catch(Exception e){
                e.printStackTrace();
            }
        }
        return oArticulo;
    }
    
    public String getDescOpe() {
    String sRet="Agregar";
        if (this.sOpe.equals("eliminar"))
            sRet = "Eliminar";
        else if (this.sOpe.equals("modificar"))
            sRet = "Modificar";
        return sRet;
    }
    public String getOpe() { return sOpe; }
    public void setOpe(String sOpe) { this.sOpe = sOpe; }
    public String getClaveArticulo(){ return claveArticulo; }
    public void setClaveArticulo(String pclave) { this.claveArticulo=pclave; }
}
