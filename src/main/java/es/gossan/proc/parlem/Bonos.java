package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Vector;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class Bonos {

    private static final String COD_PERIODO = "10822";
    private static final DateTime FEC_DESDE_PERIODO = new DateTime(2022, 8, 1, 0, 0, 0);
    private static final DateTime FEC_HASTA_PERIODO = new DateTime(2022, 9, 1, 0, 0, 0);

    static PreparedStatement pstmtSql;

    public static void main(String[] args) {

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@127.0.0.1:1521:XE";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String sQlsInt = "SELECT * FROM BI_ABONADOS WHERE txt_TERMINAL=? ";// and fec_desde<TO_DATE(?,'YYYY-MM-DD HH24:MI:SS') and
                                                                               // (fec_hasta>TO_DATE(?,'YYYY-MM-DD HH24:MI:SS') or fec_hasta is
                                                                               // null)";
            pstmtSql = connOra.prepareStatement(sQlsInt);

            String selAbos = "select cod_abonado,cod_cliente from cc_abonados where txt_terminal = ? and rownum=1 and fec_hasta is null";
            String intCargo = "Insert into BI_CARGOS   (NUM_EJECUCION, NUM_CARGO, COD_CLIENTE, COD_ABONADO,     COD_MODULO, NUM_UNIDADES, IMP_CARGO, FEC_CARGOS, NUM_FACTINTERNO, NOM_USUARORA, IND_FACTURABLE, IND_DEBE, TXT_CONCEPTO,COD_PERIODO,COD_CONCEPTO,DWH_ID_CREDIT_DEBIT) "
                    + " Values    (BI_SEQ_NUM_EJECUCION.nextval, 1, ?, ?,     6, 1, ?, SYSDATE, 0, 'GOSSANBOLSAS', 1, ?, ?, ?, ?,?)";
            PreparedStatement pst = connOra.prepareStatement(
                    "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

            PreparedStatement pstCli = connOra.prepareStatement( // cod_cliente in (10166,10133)
                    "select distinct cod_cliente from cc_abonados where   cod_paquete not  in (10000,10001,10022,10023,12,10020,22) order by cod_cliente");

            PreparedStatement pstDWHSubscriptor = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");
            PreparedStatement pstDWHSubscriptorBajas = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is not null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement stI = connOra.prepareStatement(intCargo);

            TreeSet<String> oM = new TreeSet<String>();
            TreeMap<String, Vector<String>> oMap = new TreeMap<String, Vector<String>>();
            // 1for (ChannelSftp.LsEntry file : files)
            {
                // 1System.out.printf("DIrectory file : %s%n", file.getFilename());

                // 1File oFExis = new File(sftp.lpwd() + "/" + file.getFilename());

                // 1if (!oFExis.exists())
                {
                    // 1sftp.get(file.getFilename(), file.getFilename());
                    // oFExis.createNewFile();
                    // 1File f = new File(sftp.lpwd() + "/" + file.getFilename());
                    // 1Archive a = null;
                    // 1a = new Archive(new FileVolumeManager(f));
                    // 1if (a != null)
                    {
                        // 1a.getMainHeader().print();
                        // 1FileHeader fh = a.nextFileHeader();
                        // 1while (fh != null)
                        {

                            // 1 File out = new File("/home/gossan/DWH/test/" + fh.getFileNameString().trim());

                            FileInputStream fis = new FileInputStream("/home/gossan/DWH_BONOS_03_mensual.txt");
                            // FileInputStream fis = new FileInputStream("/Users/alfred/Documents/DWH_BONOS_03_mensual.txt");

                            InputStreamReader fisr = new InputStreamReader(fis, "ISO-8859-1");
                            BufferedReader brStdIn = new BufferedReader(fisr);

                            // 1System.out.println(out.getAbsolutePath());
                            // 1FileOutputStream os = new FileOutputStream(out);
                            // 1a.extractFile(fh, os);
                            // 1os.close();
                            DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
                            DateTime dtHastaNull = new DateTime(2030, 12, 01, 0, 0, 0);

                            // 1if (fh.getFileNameString().trim().contains("DWH_SUBSCRIPTION"))
                            {

                                String s;
                                while ((s = brStdIn.readLine()) != null) {
                                    String[] oZalma = null;
                                    oZalma = s.split("\\|");
                                    // if (!s.contains("19926178"))
                                    // continue;
                                    int iI = new Integer(oZalma[2]).intValue();

                                    if (oZalma[4].length() > 10) {
                                        // System.out.println(s + " " + oZalma[4]);
                                        DateTime dt = fmt.parseDateTime(oZalma[4]);

                                        DateTime dtH = dtHastaNull;
                                        try {
                                            dtH = fmt.parseDateTime(oZalma[5]);
                                        } catch (IllegalArgumentException | UnsupportedOperationException o) {

                                        }
                                        // System.out.println("aaa " + iI);
                                        if ((FEC_DESDE_PERIODO.getMillis() <= dt.getMillis() && (dt.getMillis() < FEC_HASTA_PERIODO.getMillis()))
                                                && (dtH.getMillis() == dtHastaNull.getMillis() || dtH.getMillis() <= FEC_HASTA_PERIODO.getMillis())
                                                || (dt.getMillis() < FEC_DESDE_PERIODO.getMillis() && dtH.getMillis() == dtHastaNull.getMillis())
                                                || (dt.getMillis() < FEC_DESDE_PERIODO.getMillis()
                                                        && dtH.getMillis() > FEC_HASTA_PERIODO.getMillis())) {
                                            // System.out.println(iI);
                                            if (iI == 521 || iI == 520 || iI == 611 || iI == 612 || iI == 621 || iI == 631 || iI == 566 || iI == 504
                                                    || iI == 505 || iI == 506 || iI == 507 || iI == 508 || iI == 509 || iI == 518 || iI == 519
                                                    || iI == 533 || iI == 548 || iI == 568 || iI == 567 || iI == 630 || iI == 677 //
                                                    || iI == 684 //
                                                    || iI == 685 //
                                            ) {
                                                // System.out.println(s + " " + oZalma[5]);
                                                // if (oZalma[5].length() < 5)
                                                {
                                                    // System.out.println(s + " 11 " + oZalma[5]);
                                                    Vector<String> oR = (Vector<String>) oMap.get(oZalma[1]);
                                                    if (oR != null) {
                                                        oR.add(s);

                                                    } else {
                                                        oR = new Vector<String>();
                                                        oR.add(s);
                                                    }
                                                    oMap.put(oZalma[1], oR);
                                                }
                                            }
                                            //
                                        }
                                    }
                                }
                            }

                            System.out.println("TAM " + oMap.size());
                            for (String treeKey : oMap.keySet()) {
                                Vector oV = oMap.get(treeKey);
                                for (int i = 0; i < oV.size(); i++) {
                                    System.out.println("DD " + oV.get(i));

                                }
                            }
                            // 1fh = a.nextFileHeader();
                        }
                    }
                }
                // Repetir solo con FEEESSSS

            }
            // System.out.println("aqui");

            ResultSet rs1 = pstCli.executeQuery();
            while (rs1.next()) {

                pst.setInt(1, rs1.getInt("COD_CLIENTE"));
                int iCodCliente = rs1.getInt("COD_CLIENTE");
                // System.out.println(rs1.getInt("COD_CLIENTE"));
                ResultSet rsA = pst.executeQuery();
                while (rsA.next()) {
                    pstDWHSubscriptor.setString(1, rsA.getString("TXT_TERMINAL"));
                    ResultSet rsDWHS = pstDWHSubscriptor.executeQuery();
                    // System.out.println("red" + rsA.getString("COD_ABONADO"));
                    int iCodAbonado = rsA.getInt("COD_ABONADO");
                    String sSubsCriptor = null;
                    String sIdProd = null;

                    while (rsDWHS.next()) {
                        sSubsCriptor = rsDWHS.getString("ID_SUBSCRIPCION");
                        sIdProd = rsDWHS.getString("ID_PRODUCT");
                    }
                    rsDWHS.close();

                    if (sSubsCriptor == null) {
                        pstDWHSubscriptorBajas.setString(1, rsA.getString("TXT_TERMINAL"));
                        ResultSet rsDWHSB = pstDWHSubscriptorBajas.executeQuery();
                        while (rsDWHSB.next()) {
                            // bajas++;
                            DateTimeFormatter formatter = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
                            DateTime dt = formatter.parseDateTime(rsDWHSB.getString("END_DATE"));
                            // System.out.println(dt.toString() + " " + fDesde.toString());
                            if (dt.getMillis() > FEC_HASTA_PERIODO.getMillis() && dt.getMillis() > FEC_DESDE_PERIODO.getMillis()) {
                                sSubsCriptor = rsDWHSB.getString("ID_SUBSCRIPCION");
                                sIdProd = rsDWHSB.getString("ID_PRODUCT");
                            }
                        }
                    }
                    // System.out.println("KKK1 " + sSubsCriptor);
                    // Tengo el subscriptor mirp si tiene bono
                    if (sSubsCriptor != null) {
                        Vector<String> oR = (Vector<String>) oMap.get(sSubsCriptor);
                        if (oR != null) {
                            for (int i = 0; i < oR.size(); i++) {
                                // System.out.println("KKK1 " + oR.get(i));

                                String s = oR.get(i);
                                String[] oZalma = s.split("\\|");

                                stI.setInt(1, iCodCliente);
                                stI.setInt(2, iCodAbonado);
                                if (oZalma[2].equals("521"))
                                    stI.setDouble(3, 2.4793);
                                if (oZalma[2].equals("520"))
                                    stI.setDouble(3, 2.47933);
                                if (oZalma[2].equals("612"))
                                    stI.setDouble(3, 8.26446);
                                if (oZalma[2].equals("621"))
                                    stI.setDouble(3, 4.5454);
                                if (oZalma[2].equals("677"))
                                    stI.setDouble(3, 4.13223);
                                if (oZalma[2].equals("611"))
                                    stI.setDouble(3, 5.78512);
                                if (oZalma[2].equals("631"))
                                    stI.setDouble(3, 2.4793);
                                if (oZalma[2].equals("566"))
                                    stI.setDouble(3, 2.3966);

                                if (oZalma[2].equals("504"))
                                    stI.setDouble(3, 9.0082);
                                if (oZalma[2].equals("505"))
                                    stI.setDouble(3, 12.3966);
                                if (oZalma[2].equals("506"))
                                    stI.setDouble(3, 15);
                                if (oZalma[2].equals("507"))
                                    stI.setDouble(3, 4.1322);
                                if (oZalma[2].equals("508"))
                                    stI.setDouble(3, 6.6115);
                                if (oZalma[2].equals("509"))
                                    stI.setDouble(3, 14.8760);
                                if (oZalma[2].equals("518"))
                                    stI.setDouble(3, 5.7851);
                                if (oZalma[2].equals("519"))
                                    stI.setDouble(3, 9.0092);
                                if (oZalma[2].equals("533"))
                                    stI.setDouble(3, 8.2644);
                                if (oZalma[2].equals("548"))
                                    stI.setDouble(3, 4.1322);
                                if (oZalma[2].equals("568"))
                                    stI.setDouble(3, 4.9586);
                                if (oZalma[2].equals("567"))
                                    stI.setDouble(3, 2.4793);
                                if (oZalma[2].equals("630"))
                                    stI.setDouble(3, 0);

                                if (oZalma[2].equals("684"))
                                    stI.setDouble(3, 9.9174);

                                if (oZalma[2].equals("685"))
                                    stI.setDouble(3, 14.8760);

                                stI.setInt(4, 1);

                                stI.setString(5, oZalma[3]);
                                stI.setString(6, COD_PERIODO);
                                stI.setInt(7, 1000);

                                stI.setString(8, oZalma[0]);

                                // grupo1
                                // System.out.println(sIdProd + " " + oZalma[2]);
                                if ((sIdProd.equals("503") && (oZalma[2].equals("504") || oZalma[2].equals("505") || oZalma[2].equals("506")
                                        || oZalma[2].equals("507") || oZalma[2].equals("508") || oZalma[2].equals("509") || oZalma[2].equals("518")
                                        || oZalma[2].equals("519") || oZalma[2].equals("533") || oZalma[2].equals("548")))
                                        // 511
                                        || (sIdProd.equals("511") && (oZalma[2].equals("504") || oZalma[2].equals("505") || oZalma[2].equals("506")
                                                || oZalma[2].equals("507") || oZalma[2].equals("508") || oZalma[2].equals("509")
                                                || oZalma[2].equals("518") || oZalma[2].equals("519") || oZalma[2].equals("533")
                                                || oZalma[2].equals("548")))
                                        // 512
                                        || (sIdProd.equals("512") && (oZalma[2].equals("504") || oZalma[2].equals("505") || oZalma[2].equals("506")
                                                || oZalma[2].equals("507") || oZalma[2].equals("508") || oZalma[2].equals("509")
                                                || oZalma[2].equals("518") || oZalma[2].equals("519") || oZalma[2].equals("533")
                                                || oZalma[2].equals("548")))
                                        // Grupo2
                                        || (sIdProd.equals("549") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("550") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("551") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("552") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("553") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("566") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("567") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("568") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("569") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("570") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("581") && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                        || (sIdProd.equals("582") && (oZalma[2].equals("567") || oZalma[2].equals("568"))) || oZalma[2].equals("566")
                                        || oZalma[2].equals("621") || oZalma[2].equals("612") || oZalma[2].equals("520") || oZalma[2].equals("521")
                                        || oZalma[2].equals("611") || oZalma[2].equals("630") || oZalma[2].equals("677") //
                                        || oZalma[2].equals("684") //
                                        || oZalma[2].equals("685") //
                                ) {
                                    stI.executeUpdate();
                                    // System.out.println("Ejem");
                                }
                            }
                        }
                    }
                }
            }
            rs1.close();

            // 1channel.disconnect();
            // 1session.disconnect();
        } catch (Exception op) {
            op.printStackTrace();
        }
        // 1 channel.disconnect();
        // 1session.disconnect();
    }

}