package es.gossan.proc.parlem;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;
import okhttp3.*;
import okhttp3.Request.Builder;
import okhttp3.logging.HttpLoggingInterceptor;
import okhttp3.logging.HttpLoggingInterceptor.Level;
import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;
import org.json.simple.JSONObject;

import javax.net.ssl.*;
import java.io.IOException;
import java.security.cert.CertificateException;
import java.sql.Connection;
import java.sql.*;
import java.util.TreeSet;
import java.util.Vector;
import java.util.concurrent.TimeUnit;

public class AltaActivasSoloInformar {

    /*
     * This is very bad practice and should NOT be used in production.
     */

    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pstmtSubscription = connOra.prepareStatement(
                    "select * from DWH_SUBSCRIPTION where to_date(init_date,'DD/MM/YYYY HH24:MI:SS')>to_date('20210801','YYYYMMDD') and status_id != 6 and "
                            + " id_product not in ('501','502','504','505','506','508','510','513','525','526','530','531','573','574','575','5004','5025','5040')");
            PreparedStatement pstmtcustomer = connOra.prepareStatement("select * from DWH_CUSTOMER where id_customer=?");
            PreparedStatement pstmtAccount = connOra.prepareStatement("select * from DWH_ACCOUNT where id_account =? and id_billing_type=1");

            PreparedStatement pstmtClientes = connOra.prepareStatement(
                    "select * from CC_ABONADOS a where TXT_TERMiNaL=? and fec_instalacion is not null and fec_hasta is null and cod_sec in (select max(cod_sec) from cc_abonados b where b.cod_abonado=a.cod_abonado)");
            PreparedStatement psmtClis = connOra.prepareStatement(
                    "select * from CC_CLIENTES a where TXT_INDFISCAL=? and cod_sec in (select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");

            PreparedStatement psmtCliEmp = connOra.prepareStatement(
                    "select * from CC_CLIENTES a where TXT_INDFISCAL=? and cod_cliente>=20000 and cod_cliente<30000 and cod_sec in (select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");

            PreparedStatement pstmtDir = connOra.prepareStatement(
                    "select * from cc_direccion_cliente a, cc_direccion b where cod_cliente=? and a.cod_direccion=b.cod_direccion and cod_tipo_direccion=4");


            TreeSet<String> oC = new TreeSet<String>();
            DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

            // OkHttpClient client = new OkHttpClient.Builder().build();

            Vector<String> oV = new Vector<String>();

            ResultSet rs = pstmtSubscription.executeQuery();
            while (rs.next()) {
                pstmtClientes.setString(1, rs.getString("MSISDN"));

                ResultSet rsC = pstmtClientes.executeQuery();
                // System.out.println(rs.getString("MSISDN") + ";" + rs.getString("PRODUCT_NAME") + ";");
                if (!rsC.next()) {
                    String sNIFCIF = null;
                    // System.out.println("Dentro");
                    pstmtAccount.setString(1, rs.getString("ID_ACCOUNT"));
                    ResultSet rsAc = pstmtAccount.executeQuery();
                    if (rsAc.next()) {
                        pstmtcustomer.setString(1, rsAc.getString("ID_CUSTOMER"));
                        ResultSet rsCus = pstmtcustomer.executeQuery();
                        if (rsCus.next()) {
                            sNIFCIF = rsCus.getString("DOCUMENT_NUMBER");
                        }
                        rsCus.close();
                    }
                    rsAc.close();
                    //System.out.println(rs.getString("MSISDN") + ";" + rs.getString("PRODUCT_NAME") + ";" + sNIFCIF);
                    psmtClis.setString(1, sNIFCIF);
                    ResultSet rsCl1 = psmtClis.executeQuery();
                    if (rsCl1.next()) {

                        int iCodCliente = rsCl1.getInt("cod_cliente");

                        psmtCliEmp.setString(1, sNIFCIF);
                        ResultSet rsT = psmtCliEmp.executeQuery();

                        if (rsT.next()) {
                            iCodCliente = rsT.getInt("cod_cliente");
                        }

                        rsT.close();

                        pstmtDir.setInt(1, iCodCliente);
                        ResultSet rsDir = pstmtDir.executeQuery();

                        if (rsDir.next()) {
                            int lCodDireccion = rsDir.getInt(1);
                            // creamos la linea
                            JSONObject oPrincipal = new JSONObject();

                            JSONObject oCliente = new JSONObject();
                            oCliente.put("id", iCodCliente);
                            oPrincipal.put("cliente", oCliente);

                            JSONObject oCiclo = new JSONObject();
                            oCiclo.put("id", 1);
                            oPrincipal.put("ciclo", oCiclo);

                            oPrincipal.put("txtAlias", "migracion");

                            JSONObject oDireccion = new JSONObject();
                            oDireccion.put("id", lCodDireccion);
                            oPrincipal.put("direccion", oDireccion);

                            JSONObject oPaquete = new JSONObject();
                            oPaquete.put("id", 1222); // ver cual pongo
                            oPrincipal.put("paquete", oPaquete);

                            oPrincipal.put("txtTerminal", rs.getString("MSISDN"));

                            DateTime oFechaInstalacion = fmt.parseDateTime(rs.getString("INIT_DATE"));

                            oPrincipal.put("fecInstalacion", oFechaInstalacion.getMillis());



                            System.out.println(rs.getString("MSISDN") + " " + iCodCliente + " " + oFechaInstalacion.toString());


                        }

                    } else
                        System.out.println("NO " + rs.getString("MSISDN") + ";" + rs.getString("PRODUCT_NAME") + ";" + sNIFCIF);
                    rsCl1.close();
                } else {
                    //System.out.println("La encuentra");
                }
                rsC.close();
            }
            rs.close();



        } catch (SQLException  op) {
            op.printStackTrace();
        }
    }

}