package modelo;

import java.util.Vector;

public class Cliente extends Usuario {
    private String nombreUsuario;
    private String apellidoP;
    private String apellidoM;
    private String telefonoF;
    private String telefonoC;
    private String correoE;
    
    transient AccesoDatos oAD = null;
    
    public String getNombreUsuario() { return this.nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
    public String getApellidoP() { return this.apellidoP; }
    public void setApellidoP(String apellidoP) { this.apellidoP = apellidoP; }
    public String getApellidoM() { return this.apellidoM; }
    public void setApellidoM(String apellidoM) { this.apellidoM = apellidoM; }
    public String getTelefonoF() { return this.telefonoF; }
    public void setTelefonoF(String telefonoF) { this.telefonoF = telefonoF; }
    public String getTelefonoC() { return this.telefonoC; }
    public void setTelefonoC(String telefonoC) { this.telefonoC = telefonoC; }
    public String getCorreoE() { return this.correoE; }
    public void setCorreoE(String correoE) { this.correoE = correoE; }
    
    public boolean buscarCvePwd()throws Exception {
        boolean bRet = false;
        Vector<Object> rst = null;
        String sQuery = "";
        
        if (this.clave == null || this.clave.equals("") ||
            this.psswd == null || this.psswd.equals("")) {
            throw new Exception("Cliente.buscar: error de programación, falta indicar clave o contraseña");
	}
	else {
            sQuery = "select clave, psswd, nombreUsuario, apellidoP, apellidoM, telefonoF, telefonoC, correoE" +
                    " from cliente natural join usuario" +
                    " where clave = ? and psswd = ? and tipo=1";

            /*Si oAD es nulo, tiene que crearlo y conectarlo, de otro modo
              supone que ya viene conectado*/
            if (oAD == null){
                oAD = new AccesoDatos();
		oAD.conectar();
		rst = oAD.ejecutarConsulta(sQuery, this.clave, this.psswd);
		oAD.desconectar();
                oAD = null;
            }
            else{
		rst = oAD.ejecutarConsulta(sQuery, this.clave, this.psswd);
            }
            if (rst != null && rst.size() == 1) {
                Vector<Object> vRowTemp = (Vector)rst.elementAt(0);
		this.clave = (String) vRowTemp.elementAt(0);
                this.psswd = (String) vRowTemp.elementAt(1);
                this.nombreUsuario = (String) vRowTemp.elementAt(2);
                this.apellidoP = (String) vRowTemp.elementAt(3);
                this.apellidoM = (String) vRowTemp.elementAt(4);
                this.telefonoF = (String) vRowTemp.elementAt(5);
                this.telefonoC = (String) vRowTemp.elementAt(6);
                this.correoE = (String) vRowTemp.elementAt(7);
                bRet = true;
            }
	}
        return bRet;
    }
    
    public int insertar() throws Exception {
        int nRet = 0;
        
        if (this.clave == null || this.clave.equals("") ||
            this.psswd == null || this.psswd.equals("")) {
            throw new Exception("Cliente.insertar: error de programación, faltan datos");
	} else {
            /* En 2012 este SQL era inválido (D7): "tipo=1" como valor y ocho valores
               para siete columnas. Ahora son dos inserciones en una transacción. */
            String[] aSql = {
                "insert into usuario (clave, psswd, tipo) values (?, ?, 1)",
                "insert into cliente(clave, nombreUsuario, apellidoP, apellidoM, telefonoF, telefonoC, correoE)"
                    + " values (?, ?, ?, ?, ?, ?, ?)"};
            Object[][] aParam = {
                {this.clave, this.psswd},
                {this.clave, this.nombreUsuario, this.apellidoP, this.apellidoM,
                 this.telefonoF, this.telefonoC, this.correoE}};

            if (oAD == null){
                oAD = new AccesoDatos();
                oAD.conectar();
                nRet = oAD.ejecutarComandos(aSql, aParam);
                oAD.desconectar();
                oAD = null;
            }
            else{
                nRet = oAD.ejecutarComandos(aSql, aParam);
            }
	}
        return nRet;
    }
}