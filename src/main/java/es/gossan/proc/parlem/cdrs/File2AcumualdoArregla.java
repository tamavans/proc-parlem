package es.gossan.proc.parlem.cdrs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.zip.GZIPInputStream;

public class File2AcumualdoArregla {

    public static void main(String[] args) {
        // TODO Auto-generated method stub
        String sBaseDir = "/home/gossan/RA/Backups";

        String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

        Connection connOra;
        try {
            connOra = DriverManager.getConnection(strConexionOra);

            connOra.setAutoCommit(true);

            PreparedStatement pst = connOra.prepareStatement("UPDATE RA_ACUMULADO SET DUR_LLAMADA2 = ? WHERE COD_PERIODO = ? AND COD_ABONADO = ?");

            File f = new File(sBaseDir + "/" + args[0]);

            String[] pathnames = f.list();

            // For each pathname in the pathnames array
            if (pathnames != null) {
                for (String pathname : pathnames) {
                    // Print the names of files and directories
                    // System.out.println(pathname);

                    System.out.println(pathname);
                    System.out.println(pathname.substring(0, pathname.indexOf(".")));
                    try {
                        File oFichero = new File(sBaseDir + "/" + args[0] + "/" + pathname);
                        FileInputStream fis = new FileInputStream(oFichero);
                        GZIPInputStream gzis = new GZIPInputStream(fis);
                        InputStreamReader reader2 = new InputStreamReader(gzis);
                        BufferedReader brStdIn = new BufferedReader(reader2);
                        // ajara
                        String s;
                        Double oD = new Double(0);
                        while ((s = brStdIn.readLine()) != null) {
                            String[] oZalma = s.split(";");
                            oD += new Double(oZalma[27]);
                        }

                        System.out.println(oD);
                        pst.setDouble(1, oD);
                        pst.setString(3, pathname.substring(0, pathname.indexOf(".")));
                        pst.setString(2, args[0]);
                        pst.executeUpdate();

                    } catch (IOException ex) {
                        ex.printStackTrace();
                    }

                }
            }
        } catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

}
