package es.gossan.proc.parlem.cdrs;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class BackupCDRS2Disk {

    public static void main(String[] args) throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        // TODO Auto-generated method stub

        final String UNIQUE_VIOLATION = "23505";

        try {
            Connection conn;
            Connection connOra;

            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            // "jdbc:mysql://cdrs02.carrier-enabler.com/wikiker_r2?user=wikiker&password=wikiker2017";

            String query = "";
            // and 'sortant'
            PreparedStatement pstmtDel = connOra.prepareStatement("DELETE RA_LLAMADA WHERE ROWID = ?");

            query = "SELECT NUM_LLAMANTE, NUM_LLAMADO, FEC_INILLAMADA, " + " TIE_INILLAMADA, DUR_LLAMADA, COD_PERIODO, "
                    + " COD_PROVINCIAORI, COD_DISTRITORI, FEC_HASTALLAM, " + " COD_ABONADO, COD_CLIENTE, COD_TARIFA, "
                    + " COD_PROVINCIADES, COD_DISTRITODES, DES_DESTINO, " + " IMP_VENTA, IMP_COSTE, IMP_NETO, "
                    + " COD_CARRIER, FEC_TASACION, COD_TIPLLAMADA, " + " NUM_BLOQUE, COD_FRANJAHORARIA, IMP_TARIFA, "
                    + " COD_NRN, TXT_ORIGEN, COD_BOLSA, " + " DUR_LLAMADA2, NUM_ORIGEN, ROWID FROM RA_LLAMADA WHERE COD_PERIODO=? and cod_abonado=?";

            PreparedStatement pstmt = connOra.prepareStatement(query);

            PreparedStatement pstAcu = connOra.prepareStatement(
                    "select cod_abonado from ra_Acumulado where cod_operador=22 and cod_periodo=10521 and cod_abonado like '%" + args[0] + "'");

            String sBaseDir = "/home/gossan/RA/Backups";

            ResultSet rsA = pstAcu.executeQuery();

            while (rsA.next()) {

                pstmt.setInt(1, 10521);
                pstmt.setInt(2, rsA.getInt("COD_ABONADO"));

                ResultSet rs = pstmt.executeQuery();

                // VER si ha traido registros
                int iNoEncontrado = 0;
                while (rs.next()) {

                    try {
                        File fBaseMasPeriodo = new File(sBaseDir + "/" + rs.getLong("COD_PERIODO"));
                        if (!fBaseMasPeriodo.exists())
                            fBaseMasPeriodo.mkdir();

                        String filename = sBaseDir + "/" + rs.getLong("COD_PERIODO") + "/" + rs.getLong("COD_ABONADO");
                        FileWriter fw = new FileWriter(filename, true); // the true will append the new data

                        String s = rs.getString("NUM_LLAMANTE") + ";" + rs.getString("NUM_LLAMADO") + ";" + rs.getTimestamp("FEC_INILLAMADA") + ";"
                                + rs.getString("TIE_INILLAMADA") + ";" + rs.getString("DUR_LLAMADA") + ";" + rs.getLong("COD_PERIODO") + ";"
                                + rs.getString("COD_PROVINCIAORI") + ";" + rs.getString("COD_DISTRITORI") + ";" + rs.getTimestamp("FEC_HASTALLAM")
                                + ";" + rs.getLong("COD_ABONADO") + ";" + rs.getLong("COD_CLIENTE") + ";" + rs.getString("COD_TARIFA") + ";"
                                + rs.getString("COD_PROVINCIADES") + ";" + rs.getString("COD_DISTRITODES") + ";" + rs.getString("DES_DESTINO") + ";"
                                + rs.getDouble("IMP_VENTA") + ";" + rs.getDouble("IMP_COSTE") + ";" + rs.getDouble("IMP_NETO") + ";"
                                + rs.getInt("COD_CARRIER") + ";" + rs.getTimestamp("FEC_TASACION") + ";" + rs.getInt("COD_TIPLLAMADA") + ";"
                                + rs.getLong("NUM_BLOQUE") + ";" + rs.getLong("COD_FRANJAHORARIA") + ";" + rs.getDouble("IMP_TARIFA") + ";"
                                + rs.getString("COD_NRN") + ";" + rs.getString("TXT_ORIGEN") + ";" + rs.getLong("COD_BOLSA") + ";"
                                + rs.getDouble("DUR_LLAMADA2") + ";" + rs.getString("NUM_ORIGEN") + "\n";

                        fw.write(s);// appends the string to the file
                        fw.close();
                    } catch (IOException ioe) {
                        System.err.println("IOException: " + ioe.getMessage());
                    }

                    pstmtDel.setRowId(1, rs.getRowId("ROWID"));
                    pstmtDel.executeUpdate();

                }
                rs.close();

            }
            pstmt.close();

        } catch (SQLException sq) {
            sq.printStackTrace();
            System.out.println("ErrorCode " + sq.getSQLState());
        }

    }

}
