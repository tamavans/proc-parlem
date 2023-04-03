package es.gossan.proc.parlem.cdrs;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class Acumulado2File2 {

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

            System.out.println(pathnames.length);
            // For each pathname in the pathnames array

        } catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

}
