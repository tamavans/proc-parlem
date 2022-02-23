package es.gossan.proc.parlem;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;
import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

import java.sql.*;
import java.util.Vector;

public class Ajara {

    /*
     * This is very bad practice and should NOT be used in production.
     */

    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@127.0.0.1:1677:XE";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pstmtSubscription = connOra.prepareStatement(
                    " select cod_abonado from abos  order by cod_abonado");

            System.out.println("AAAA");
            PreparedStatement pstS = connOra.prepareStatement(
                    " select count(*),imp_servicio from bi_Abonadoservicio where cod_abonado=? and fec_hasta is null  group by imp_servicio HAVING COUNT(*) > 1");

            PreparedStatement pstS1 = connOra.prepareStatement(
                    " select max(fec_desde)  from bi_Abonadoservicio where cod_abonado=? and imp_servicio=? and fec_hasta is null ");

            PreparedStatement pstUp = connOra.prepareStatement("update bi_abonadoservicio set fec_hasta=? where cod_abonado=? and fec_desde != ? and imp_servicio=? and fec_hasta is null");
            PreparedStatement pstUpCC = connOra.prepareStatement("update cc_abonado_servicio set fec_hasta=? where cod_abonado=? and fec_desde != ? and imp_precio=? and fec_hasta is null");
            //System.out.println("BBBB");
            ResultSet rs = pstmtSubscription.executeQuery();
            while (rs.next()) {
                System.out.println("Entra");
                int iCodAbo =rs.getInt("cod_abonado");
                pstS.setInt(1,iCodAbo);
                ResultSet rs1 = pstS.executeQuery();
                while(rs1.next())
                {
                    pstS1.setInt(1,iCodAbo);
                    pstS1.setFloat(2,rs1.getFloat(2));

                    ResultSet rs3 = pstS1.executeQuery();
                    if (rs3.next())
                    {
                        Date oF = rs3.getDate(1);
                        pstUp.setDate(1,oF);
                        pstUp.setInt(2,iCodAbo);
                        pstUp.setDate(3,oF);
                        pstUp.setFloat(4,rs1.getFloat(2));
                        int iNum = pstUp.executeUpdate();
                        if (iNum>0)
                        {
                            pstUpCC.setDate(1,oF);
                            pstUpCC.setInt(2,iCodAbo);
                            pstUpCC.setDate(3,oF);
                            pstUpCC.setFloat(4,rs1.getFloat(2));
                            pstUpCC.executeUpdate();
                        }
                        System.out.println(iNum);
                    }
                    rs3.close();
                }
                rs1.close();
            }
            //connOra.commit();
            rs.close();

        } catch (SQLException op) {
            op.printStackTrace();
        }
    }

}