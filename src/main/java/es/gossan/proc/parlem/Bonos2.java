package es.gossan.proc.parlem;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class Bonos2 {

    private static final String COD_PERIODO = "10722";
    private static final String FEC_DESDE_PERIODO = "20220701";
    private static final String FEC_HASTA_PERIODO = "20220801";

    // Cambiar fechas en dos querys y codigo de periodo
    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@127.0.0.1:1521:XE";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String sQlsInt = "SELECT * FROM BI_ABONADOS a WHERE txt_TERMINAL=? and cod_sec=(select max(cod_sec) from bi_Abonados b where b.cod_Abonado=a.cod_Abonado) and (fec_hasta is null or "
                    + "FEC_HASTA >= to_date('" + FEC_DESDE_PERIODO + "','YYYYMMDD') and FEC_HASTA < to_date('" + FEC_HASTA_PERIODO + "','YYYYMMDD'))";// and
            // fec_desde<TO_DATE(?,'YYYY-MM-DD
            // HH24:MI:SS') and
            // (fec_hasta>TO_DATE(?,'YYYY-MM-DD HH24:MI:SS') or fec_hasta is
            // null)";
            PreparedStatement pstmtSql = connOra.prepareStatement(sQlsInt);

            String selAbos = "select cod_abonado,cod_cliente from cc_abonados where txt_terminal = ? and rownum=1 and fec_hasta is null";
            String intCargo = "Insert into BI_CARGOS   (NUM_EJECUCION, NUM_CARGO, COD_CLIENTE, COD_ABONADO,     COD_MODULO, NUM_UNIDADES, IMP_CARGO, FEC_CARGOS, NUM_FACTINTERNO, NOM_USUARORA, IND_FACTURABLE, IND_DEBE, TXT_CONCEPTO,COD_PERIODO,COD_CONCEPTO,DWH_ID_CREDIT_DEBIT) "
                    + " Values    (BI_SEQ_NUM_EJECUCION.nextval, 1, ?, ?,     6, 1, ?, SYSDATE, 0, 'GOSSANBOLSAS2', 1, ?, ?, ?, ?,?)";
            PreparedStatement pst = connOra.prepareStatement(
                    "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

            PreparedStatement pstFees = connOra.prepareStatement( // cod_cliente in (10166,10133) añado 32 y 124
                    "select * from DWH_FEES where  (movement_type in (71,83,70,232,206,273,32,124) or movement_description like 'SVA%') and to_Date(movement_date,'YYYY-MM-DD HH24:MI:SS')>=to_Date('"
                            + FEC_DESDE_PERIODO + "','YYYYMMDD') and  to_Date(movement_date,'YYYY-MM-DD HH24:MI:SS')<to_Date('" + FEC_HASTA_PERIODO
                            + "','YYYYMMDD')");

            PreparedStatement pstDWHSubscriptor = connOra
                    .prepareStatement("select * from dwh_subscription where id_subscripcion=?  and end_date is null and init_date is not null ");
            PreparedStatement pstDWHSubscriptorBajas = connOra
                    .prepareStatement("select * from dwh_subscription where id_subscripcion=?  and end_date is not null ");

            PreparedStatement pstCliente = connOra.prepareStatement(
                    "select * from cc_clientes a where cod_cliente=?  and cod_sec=(select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");

            PreparedStatement stA = connOra.prepareStatement(selAbos);
            PreparedStatement stI = connOra.prepareStatement(intCargo);

            ResultSet rs = pstFees.executeQuery();
            while (rs.next()) {
                String sTerminal = null;
                System.out.println(rs.getString("id_subscripcion"));
                pstDWHSubscriptor.setString(1, rs.getString("id_subscripcion"));
                ResultSet rsSub = pstDWHSubscriptor.executeQuery();
                if (rsSub.next()) {
                    sTerminal = rsSub.getString("msisdn");
                }
                rsSub.close();

                if (sTerminal == null) {
                    pstDWHSubscriptorBajas.setString(1, rs.getString("id_subscripcion"));
                    ResultSet rsSub1 = pstDWHSubscriptorBajas.executeQuery();
                    if (rsSub1.next()) {
                        sTerminal = rsSub1.getString("msisdn");
                    }
                    rsSub1.close();
                }
                System.out.println(sTerminal);
                pstmtSql.setString(1, sTerminal);

                ResultSet rsAbo = pstmtSql.executeQuery();
                if (rsAbo.next()) {
                    System.out.println("ABO ENC");
                    stI.setString(1, rsAbo.getString("COD_cliente"));
                    stI.setString(2, rsAbo.getString("COD_ABONADO"));
                    Double oD = new Double(rs.getString("LIQUID_MONEY").replaceAll(",", "."));

                    stI.setDouble(3, oD.doubleValue());
                    String sMov = "";
                    if (rs.getString("movement_type").equals("234")) {
                        double oFactor = ((oD.doubleValue() * 100) / 12);

                        // Cliente con CIF o con NIF, hay 14,049586776859504 para residenciales
                        double precio = ((oFactor * 14.049586) / 100);
                        pstCliente.setLong(1, rsAbo.getLong("COD_cliente"));
                        ResultSet rsCli = pstCliente.executeQuery();
                        while (rsCli.next()) {
                            if (rsCli.getInt("COD_TIPINDFISCAL") == 2) {
                                precio = ((oFactor * 21.4876) / 100);
                            }
                        }
                        rsCli.close();

                        stI.setDouble(3, precio);

                        sMov = rs.getString("movement_description").replace("SVA IP FIJA", "Servei IP Fixa");
                    } else if (rs.getString("movement_type").equals("206") || rs.getString("movement_type").equals("232")
                            || rs.getString("movement_type").equals("70") || rs.getString("movement_type").equals("83")
                            || rs.getString("movement_type").equals("71")) {
                        sMov = "Duplicat de SIM";
                    } else if (rs.getString("movement_type").equals("124") || rs.getString("movement_type").equals("32")) {
                        sMov = rs.getString("movement_description");
                    } else {
                        sMov = "BONO EXTRA TRUCADES FIX A MÒBIL";
                    }

                    stI.setInt(4, 1);

                    stI.setString(5, sMov);
                    stI.setString(6, COD_PERIODO);
                    stI.setInt(7, 1000);
                    if (rs.getInt("movement_type") == 32 || rs.getInt("movement_type") == 124)
                        stI.setInt(7, 1001);

                    stI.setString(8, rs.getString("id_FEE"));

                    System.out.println("Insert");
                    stI.executeUpdate();
                }
                rsAbo.close();

            }
            rs.close();

            // 1channel.disconnect();
            // 1session.disconnect();
        } catch (Exception op) {
            op.printStackTrace();
        }
        // 1 channel.disconnect();
        // 1session.disconnect();
    }

}