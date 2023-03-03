package es.gossan.proc.parlem;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Vector;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class MasMovilParlemJschBAJAS {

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
                    "select * from DWH_SUBSCRIPTION where   INIT_DATE is not null AND LEAVING_REASON != 'Migracion Massiva De Contrato' "
                            + "AND LEAVING_REASON != 'Migracion De Contrato' AND LEAVING_REASON != 'Cambio Domicilio' "
                            + "AND to_date(END_DATE,'DD/MM/YYYY HH24:MI:SS') > to_Date('01/03/2021','DD/MM/YYYY') "
                            + "AND ID_PRODUCT not in  ('5004','5025','5040') AND LEAVING_REASON != 'Migracion Tecnologia'");

            PreparedStatement ps = connOra.prepareStatement(
                    "select * from DWH_SUBSCRIPTION where msisdn=? and  status_id in (7,3,10) and id_product not in ('501','502','504','505','506','508','510','513','525','526','530','531','573','574','575','5004','5025','5040')");
            PreparedStatement pstmtClientes = connOra.prepareStatement(
                    "select * from CC_ABONADOS a where COD_PAQUETE NOT IN (50000,50001,50005,50006) AND TXT_TERMiNaL=? and fec_instalacion is not null and fec_hasta is null and cod_sec in (select max(cod_sec) from cc_abonados b where b.cod_abonado=a.cod_abonado)");

            PreparedStatement upAboCC = connOra
                    .prepareStatement("update CC_ABONADO_servicio set fec_hasta =?,fec_baja=?   where fec_hasta is null and cod_abonado=?");
            PreparedStatement upAboBI = connOra
                    .prepareStatement("update BI_ABONADOservicio set fec_hasta =?   where fec_hasta is null and cod_abonado=?");
            PreparedStatement upAbo = connOra.prepareStatement(
                    "update CC_abonados set txt_OBSERVACIONES=txt_OBSERVACIONES||' :AJARA:' , fec_hasta=?, fec_baja=?  where fec_hasta is null and cod_abonado=?");

            PreparedStatement upAbo2 = connOra
                    .prepareStatement("update BI_abonados set  fec_hasta=?,ind_actuacion=2  where fec_hasta is null and cod_abonado=?");

            DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

            // OkHttpClient client = new OkHttpClient.Builder().build();
            // OkHttpClient client = generateDefaultOkHttp();
            Vector<String> oV = new Vector<String>();

            ResultSet rs = pstmtSubscription.executeQuery();
            while (rs.next()) {
                pstmtClientes.setString(1, rs.getString("MSISDN"));

                ResultSet rsC = pstmtClientes.executeQuery();
                // System.out.println(rs.getString("MSISDN") + ";" + rs.getString("PRODUCT_NAME") + ";");
                if (rsC.next()) {
                    String sNIFCIF = null;
                    // System.out.println("Dentro");

                    System.out.println(rs.getString("MSISDN") + ";" + rsC.getString("COD_CLIENTE") + ";" + rsC.getString("COD_ABONADO"));

                    ps.setString(1, rs.getString("MSISDN"));
                    ResultSet rs2 = ps.executeQuery();
                    int i = 0;
                    if (!rs2.next()) {
                        System.out.println("ENTRAS");
                        i = 2;
                    }
                    rs2.close();

                    if (i > 1) {
                        int lCodDireccion = 1;//
                        // creamos la linea

                        DateTime oFecha = fmt.parseDateTime(rs.getString("END_DATE"));

                        upAboCC.setTimestamp(1, new Timestamp(oFecha.getMillis()));
                        upAboCC.setTimestamp(2, new Timestamp(oFecha.getMillis()));
                        upAboCC.setLong(3, rsC.getLong("COD_ABONADO"));
                        upAboCC.executeUpdate();

                        upAboBI.setTimestamp(1, new Timestamp(oFecha.getMillis()));
                        upAboBI.setLong(2, rsC.getLong("COD_ABONADO"));
                        upAboBI.executeUpdate();

                        upAbo.setTimestamp(1, new Timestamp(oFecha.getMillis()));
                        upAbo.setTimestamp(2, new Timestamp(oFecha.getMillis()));
                        upAbo.setLong(3, rsC.getLong("COD_ABONADO"));
                        upAbo.executeUpdate();

                        upAbo2.setTimestamp(1, new Timestamp(oFecha.getMillis()));
                        upAbo2.setLong(2, rsC.getLong("COD_ABONADO"));
                        upAbo2.executeUpdate();

                    }

                }
            }
            rs.close();

        } catch (SQLException op) {
            op.printStackTrace();
        }
    }

}