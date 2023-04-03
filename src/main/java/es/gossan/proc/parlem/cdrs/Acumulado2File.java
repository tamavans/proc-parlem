package es.gossan.proc.parlem.cdrs;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Acumulado2File {

    public static void main(String[] args) {
        // TODO Auto-generated method stub
        String sBaseDir = "/home/gossan/RA/Backups";

        String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

        Connection connOra;
        try {
            connOra = DriverManager.getConnection(strConexionOra);

            connOra.setAutoCommit(true);

            PreparedStatement pst = connOra.prepareStatement("select * from RA_ACUMULADO  WHERE COD_PERIODO = ? AND cod_operador=22");

            File f = new File(sBaseDir + "/" + args[0]);

            String[] pathnames = f.list();

            pst.setString(1, args[0]);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                int iEnc = 0;
                for (int i = 0; i < pathnames.length; i++) {

                    if (pathnames[i].equals(rs.getString("COD_ABONADO"))) {
                        i = pathnames.length;
                        iEnc = 1;
                    }
                }
                if (iEnc == 0) {
                    System.out.println(rs.getString("COD_ABONADO"));
                }
            }
            rs.close();
            pst.close();
            // For each pathname in the pathnames array

        } catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

}
