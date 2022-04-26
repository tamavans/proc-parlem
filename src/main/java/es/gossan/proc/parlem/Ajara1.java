package es.gossan.proc.parlem;

import java.sql.*;

public class Ajara1 {

    /*
     * This is very bad practice and should NOT be used in production.
     */

    public static void main(String[] args)  {


        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@127.0.0.1:1677:XE";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pstmtSubscription = connOra.prepareStatement(
                    " select cod_abonado from abos   order by cod_abonado");

            System.out.println("AAAA");
            PreparedStatement pstS = connOra.prepareStatement(
                    " select count(*), ind_debe from bi_conceptos where cod_concepto in (select cod_concepto_cargo from mk_servicios where " +
                            "cod_servicio!= 1009 and cod_servicio in (select cod_servicio from bi_abonadoservicio where cod_abonado=? and fec_hasta is null )) group by ind_debe HAVING COUNT(*) > 1");

            PreparedStatement pstS1 = connOra.prepareStatement(
                    " select max(fec_desde)  from bi_Abonadoservicio where cod_abonado=?  and fec_hasta is null ");

            PreparedStatement pstUp = connOra.prepareStatement("update bi_abonadoservicio set fec_hasta=? where cod_abonado=? and fec_desde != ?  and fec_hasta is null and cod_Servicio!=10351");
            PreparedStatement pstUpCC = connOra.prepareStatement("update cc_abonado_servicio set fec_hasta=? where cod_abonado=? and fec_desde != ?  and fec_hasta is null and cod_Servicio!=10351");
            System.out.println("BBBB");
            ResultSet rs = pstmtSubscription.executeQuery();
            while (rs.next()) {

                int iCodAbo =rs.getInt("cod_abonado");
                System.out.println("Entra "+iCodAbo);
                pstS.setInt(1,iCodAbo);
                ResultSet rs1 = pstS.executeQuery();
                while(rs1.next())
                {
                    pstS1.setInt(1,iCodAbo);


                    ResultSet rs3 = pstS1.executeQuery();
                    if (rs3.next())
                    {
                        Date oF = rs3.getDate(1);
                        pstUp.setDate(1,oF);
                        pstUp.setInt(2,iCodAbo);
                        pstUp.setDate(3,oF);

                        int iNum = pstUp.executeUpdate();
                        if (iNum>0)
                        {
                            pstUpCC.setDate(1,oF);
                            pstUpCC.setInt(2,iCodAbo);
                            pstUpCC.setDate(3,oF);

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
