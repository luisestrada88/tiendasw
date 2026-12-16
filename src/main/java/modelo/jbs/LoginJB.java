package modelo.jbs;

import modelo.Usuario;
import java.io.Serializable;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import modelo.Cliente;

@Named("oLogin")
@RequestScoped
public class LoginJB implements Serializable {
    private static final long serialVersionUID = 1L;
    private String cve;
    private String pwd;

    /* Con CDI, #{oIdentificado} es el bean de sesión que administra el contenedor.
       Antes se creaba con new y se guardaba a mano en la sesión; ahora se inyecta
       y se le asigna el usuario. */
    @Inject
    private Identificado oIdentificado;

    public String getCve(){return cve;}
    public void setCve(String value){cve = value;}
    public String getPwd(){return pwd;}
    public void setPwd(String value){pwd = value;}

    public String login() {
        Usuario oUsu = new Cliente();
        String sRet = "index";

        oUsu.setClave(cve);
        oUsu.setPsswd(pwd);
        try {
            if(oUsu.buscarCvePwd()) {
                oIdentificado.setUsuario(oUsu);
            } else {
                oUsu = new Usuario();
                oUsu.setClave(cve);
                oUsu.setPsswd(pwd);
                if (oUsu.buscarCvePwd()){
                    oIdentificado.setUsuario(oUsu);
                } else {
                    /* D5: "failure" no tenía página y el usuario no veía ningún aviso. */
                    sRet = null;
                    avisar("Usuario o contraseña incorrectos.");
                }
            }
        } catch(Exception e) {
            sRet = null;
            avisar("No se pudo verificar el usuario. Intenta de nuevo más tarde.");
            e.printStackTrace();
        }
        return sRet;
    }

    private void avisar(String sTexto) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, sTexto, sTexto));
    }
    public String logout(){
        FacesContext facesContext = FacesContext.getCurrentInstance();
        HttpSession session =
        (HttpSession)facesContext.getExternalContext().
        getSession(false);
        if (session != null){
            session.invalidate();
        }
        return "index";
    }
}
