package es.gossan.proc.parlem;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.TreeSet;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class MasMovilParlemJschEMPRESAS {

    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pstmtSql = connOra.prepareStatement("select * from DWH_CUSTOMER");

            PreparedStatement pstmtAccount = connOra.prepareStatement("select * from DWH_ACCOUNT where id_customer =? and id_billing_type=1");

            PreparedStatement pstmtSubscription = connOra.prepareStatement("select * from DWH_SUBSCRIPTION where ID_ACCOUNT = ? and status_id=3");

            PreparedStatement pstmtClientes = connOra.prepareStatement(
                    "select * from CC_CLIENTES a where TXT_INDFISCAL=? and cod_sec in (select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");
            TreeSet<String> oC = new TreeSet<String>();

            ResultSet rs = pstmtSql.executeQuery();
            while (rs.next()) {
                pstmtAccount.setString(1, rs.getString("ID_CUSTOMER"));
                // if (!oFExis.exists())
                ResultSet rsC = pstmtAccount.executeQuery();

                while (rsC.next()) {
                    pstmtSubscription.setString(1, rsC.getString("ID_ACCOUNT"));
                    ResultSet rsA = pstmtSubscription.executeQuery();
                    while (rsA.next()) {
                        oC.add(rs.getString("DOCUMENT_NUMBER"));
                        // System.out.println(rs.getString("DOCUMENT_NUMBER"));
                    }
                    rsA.close();
                }
                rsC.close();
            }
            rs.close();

            System.out.println(oC.size());
            for (String sS : oC) {
                pstmtClientes.setString(1, sS);
                ResultSet rsC = pstmtClientes.executeQuery();
                if (!rsC.next())
                    System.out.println(sS);
            }

        } catch (Exception op) {
            op.printStackTrace();
        }

    }

}