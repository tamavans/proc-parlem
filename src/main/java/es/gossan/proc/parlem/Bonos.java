package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.Map;
import java.util.TreeMap;
import java.util.Vector;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class Bonos {

    private static class Periodo {
        private Date fecDesde;
        private Date fecHasta;

        public Date getFecDesde() {
            return fecDesde;
        }

        public void setFecDesde(Date fecDesde) {
            this.fecDesde = fecDesde;
        }

        public Date getFecHasta() {
            return fecHasta;
        }

        public void setFecHasta(Date fecHasta) {
            this.fecHasta = fecHasta;
        }
    }

    private static class DwhSubscription {
        private String idSubscripcion;
        private String idProduct;

        public String getIdSubscripcion() {
            return idSubscripcion;
        }

        public void setIdSubscripcion(String idSubscripcion) {
            this.idSubscripcion = idSubscripcion;
        }

        public String getIdProduct() {
            return idProduct;
        }

        public void setIdProduct(String idProduct) {
            this.idProduct = idProduct;
        }
    }

    public static void main(String[] args) {
        try {
            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());

            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";
            int codPeriodo = Integer.parseInt(args[0]);

            Connection connection = DriverManager.getConnection(strConexionOra);

            connection.setAutoCommit(true);

            Periodo periodo = findPeriodo(codPeriodo, connection);

            if (periodo != null) {
                TreeMap<String, Vector<String>> oMap = new TreeMap<>();

                FileInputStream fis = new FileInputStream("/home/gossan/DWH_BONOS_03_mensual.txt");
                InputStreamReader fisr = new InputStreamReader(fis, StandardCharsets.ISO_8859_1);

                try (BufferedReader brStdIn = new BufferedReader(fisr)) {

                    DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
                    DateTime dtHastaNull = new DateTime(2030, 12, 01, 0, 0, 0);
                    String s;

                    while ((s = brStdIn.readLine()) != null) {

                        String[] oZalma = s.split("\\|");

                        int iI = Integer.parseInt((oZalma[2]));

                        if (oZalma[4].length() > 10) {

                            DateTime dt = fmt.parseDateTime(oZalma[4]);
                            DateTime dtH = dtHastaNull;

                            try {
                                dtH = fmt.parseDateTime(oZalma[5]);
                            } catch (IllegalArgumentException | UnsupportedOperationException o) {

                            }

                            if ((periodo.getFecDesde().getTime() <= dt.getMillis() && (dt.getMillis() < periodo.getFecHasta().getTime()))
                                    && (dtH.getMillis() == dtHastaNull.getMillis() || dtH.getMillis() <= periodo.getFecHasta().getTime())
                                    || (dt.getMillis() < periodo.getFecDesde().getTime() && dtH.getMillis() == dtHastaNull.getMillis())
                                    || (dt.getMillis() < periodo.getFecDesde().getTime() && dtH.getMillis() > periodo.getFecHasta().getTime())) {

                                if (iI == 521 //
                                        || iI == 520 //
                                        || iI == 611 //
                                        || iI == 612 //
                                        || iI == 621 //
                                        || iI == 631 //
                                        || iI == 566 //
                                        || iI == 504 //
                                        || iI == 505 //
                                        || iI == 506 //
                                        || iI == 507 //
                                        || iI == 508 //
                                        || iI == 509 //
                                        || iI == 518 //
                                        || iI == 519 //
                                        || iI == 533 //
                                        || iI == 548 //
                                        || iI == 568 //
                                        || iI == 567 //
                                        || iI == 630 //
                                        || iI == 677 //
                                        || iI == 684 //
                                        || iI == 685 //
                                ) {
                                    Vector<String> oR = oMap.get(oZalma[1]);
                                    if (oR != null) {
                                        oR.add(s);

                                    } else {
                                        oR = new Vector<>();
                                        oR.add(s);
                                    }
                                    oMap.put(oZalma[1], oR);
                                }
                            }
                        }
                    }
                }

                System.out.println("TAM " + oMap.size());

                for (Map.Entry<String, Vector<String>> entry : oMap.entrySet()) {
                    Vector<String> oV = entry.getValue();
                    for (int i = 0; i < oV.size(); i++) {
                        System.out.println("DD " + oV.get(i));

                    }
                }

                try (PreparedStatement psAbonados = connection.prepareStatement(
                        "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ")) {

                    try (PreparedStatement psInsertCargos = connection.prepareStatement(
                            "Insert into BI_CARGOS   (NUM_EJECUCION, NUM_CARGO, COD_CLIENTE, COD_ABONADO,     COD_MODULO, NUM_UNIDADES, IMP_CARGO, FEC_CARGOS, NUM_FACTINTERNO, NOM_USUARORA, IND_FACTURABLE, IND_DEBE, TXT_CONCEPTO,COD_PERIODO,COD_CONCEPTO,DWH_ID_CREDIT_DEBIT) Values    (BI_SEQ_NUM_EJECUCION.nextval, 1, ?, ?,     6, 1, ?, SYSDATE, 0, 'GOSSANBOLSAS', 1, ?, ?, ?, ?,?)")) {

                        try (PreparedStatement psClientes = connection.prepareStatement(
                                "select distinct cod_cliente from cc_abonados where   cod_paquete not  in (10000,10001,10022,10023,12,10020,22) order by cod_cliente")) {

                            try (ResultSet rsClientes = psClientes.executeQuery()) {

                                while (rsClientes.next()) {

                                    int iCodCliente = rsClientes.getInt("COD_CLIENTE");

                                    psAbonados.setInt(1, rsClientes.getInt("COD_CLIENTE"));

                                    try (ResultSet rsAbonados = psAbonados.executeQuery()) {

                                        while (rsAbonados.next()) {

                                            int iCodAbonado = rsAbonados.getInt("COD_ABONADO");

                                            DwhSubscription dwhSubscription = findDwhSubscription(rsAbonados.getString("TXT_TERMINAL"), periodo,
                                                    connection);

                                            // Tengo el subscriptor mirp si tiene bono
                                            if (dwhSubscription != null) {

                                                Vector<String> oR = oMap.get(dwhSubscription.getIdSubscripcion());

                                                if (oR != null) {

                                                    for (int i = 0; i < oR.size(); i++) {

                                                        String[] oZalma = oR.get(i).split("\\|");

                                                        psInsertCargos.setInt(1, iCodCliente);
                                                        psInsertCargos.setInt(2, iCodAbonado);

                                                        if (oZalma[2].equals("521"))
                                                            psInsertCargos.setDouble(3, 2.4793);
                                                        if (oZalma[2].equals("520"))
                                                            psInsertCargos.setDouble(3, 2.47933);
                                                        if (oZalma[2].equals("612"))
                                                            psInsertCargos.setDouble(3, 8.26446);
                                                        if (oZalma[2].equals("621"))
                                                            psInsertCargos.setDouble(3, 4.5454);
                                                        if (oZalma[2].equals("677"))
                                                            psInsertCargos.setDouble(3, 4.13223);
                                                        if (oZalma[2].equals("611"))
                                                            psInsertCargos.setDouble(3, 5.78512);
                                                        if (oZalma[2].equals("631"))
                                                            psInsertCargos.setDouble(3, 2.4793);
                                                        if (oZalma[2].equals("566"))
                                                            psInsertCargos.setDouble(3, 2.3966);
                                                        if (oZalma[2].equals("504"))
                                                            psInsertCargos.setDouble(3, 9.0082);
                                                        if (oZalma[2].equals("505"))
                                                            psInsertCargos.setDouble(3, 12.3966);
                                                        if (oZalma[2].equals("506"))
                                                            psInsertCargos.setDouble(3, 15);
                                                        if (oZalma[2].equals("507"))
                                                            psInsertCargos.setDouble(3, 4.1322);
                                                        if (oZalma[2].equals("508"))
                                                            psInsertCargos.setDouble(3, 6.6115);
                                                        if (oZalma[2].equals("509"))
                                                            psInsertCargos.setDouble(3, 14.8760);
                                                        if (oZalma[2].equals("518"))
                                                            psInsertCargos.setDouble(3, 5.7851);
                                                        if (oZalma[2].equals("519"))
                                                            psInsertCargos.setDouble(3, 9.0092);
                                                        if (oZalma[2].equals("533"))
                                                            psInsertCargos.setDouble(3, 8.2644);
                                                        if (oZalma[2].equals("548"))
                                                            psInsertCargos.setDouble(3, 4.1322);
                                                        if (oZalma[2].equals("568"))
                                                            psInsertCargos.setDouble(3, 4.9586);
                                                        if (oZalma[2].equals("567"))
                                                            psInsertCargos.setDouble(3, 2.4793);
                                                        if (oZalma[2].equals("630"))
                                                            psInsertCargos.setDouble(3, 0);
                                                        if (oZalma[2].equals("684"))
                                                            psInsertCargos.setDouble(3, 9.9174);
                                                        if (oZalma[2].equals("685"))
                                                            psInsertCargos.setDouble(3, 14.8760);

                                                        psInsertCargos.setInt(4, 1);
                                                        psInsertCargos.setString(5, oZalma[3]);
                                                        psInsertCargos.setInt(6, codPeriodo);
                                                        psInsertCargos.setInt(7, 1000);
                                                        psInsertCargos.setString(8, oZalma[0]);

                                                        if ((dwhSubscription.getIdProduct().equals("503") && (oZalma[2].equals("504")
                                                                || oZalma[2].equals("505") || oZalma[2].equals("506") || oZalma[2].equals("507")
                                                                || oZalma[2].equals("508") || oZalma[2].equals("509") || oZalma[2].equals("518")
                                                                || oZalma[2].equals("519") || oZalma[2].equals("533") || oZalma[2].equals("548")))

                                                                || (dwhSubscription.getIdProduct().equals("511")
                                                                        && (oZalma[2].equals("504") || oZalma[2].equals("505")
                                                                                || oZalma[2].equals("506") || oZalma[2].equals("507")
                                                                                || oZalma[2].equals("508") || oZalma[2].equals("509")
                                                                                || oZalma[2].equals("518") || oZalma[2].equals("519")
                                                                                || oZalma[2].equals("533") || oZalma[2].equals("548")))

                                                                || (dwhSubscription.getIdProduct().equals("512")
                                                                        && (oZalma[2].equals("504") || oZalma[2].equals("505")
                                                                                || oZalma[2].equals("506") || oZalma[2].equals("507")
                                                                                || oZalma[2].equals("508") || oZalma[2].equals("509")
                                                                                || oZalma[2].equals("518") || oZalma[2].equals("519")
                                                                                || oZalma[2].equals("533") || oZalma[2].equals("548")))

                                                                || (dwhSubscription.getIdProduct().equals("549")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("550")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("551")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("552")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("553")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("566")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("567")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("568")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("569")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("570")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("581")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || (dwhSubscription.getIdProduct().equals("582")
                                                                        && (oZalma[2].equals("567") || oZalma[2].equals("568")))
                                                                || oZalma[2].equals("566") || oZalma[2].equals("621") || oZalma[2].equals("612")
                                                                || oZalma[2].equals("520") || oZalma[2].equals("521") || oZalma[2].equals("611")
                                                                || oZalma[2].equals("630") || oZalma[2].equals("677") //
                                                                || oZalma[2].equals("684") //
                                                                || oZalma[2].equals("685") //
                                                        ) {
                                                            psInsertCargos.executeUpdate();
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                System.out.println("Periodo no encontrado");
            }
        } catch (Exception op) {
            op.printStackTrace();
        }
    }

    private static Periodo findPeriodo(long codPeriodo, Connection connection) throws SQLException {
        Periodo periodo = null;

        try (PreparedStatement ps = connection
                .prepareStatement("SELECT FEC_DESDE, TRUNC (FEC_HASTA) + 1 FEC_HASTA FROM bi_periodos WHERE cod_periodo = ?")) {

            ps.setLong(1, codPeriodo);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    periodo = new Periodo();
                    periodo.setFecDesde(rs.getDate("FEC_DESDE"));
                    periodo.setFecHasta(rs.getDate("FEC_HASTA"));
                }
            }
        }

        return periodo;
    }

    private static DwhSubscription findDwhSubscription(String txtTerminal, Periodo periodo, Connection connection) throws SQLException {
        DwhSubscription dwhSubscription = null;

        try (PreparedStatement psDWHSubscriptor = connection.prepareStatement(
                "select * from dwh_subscription where msisdn=?  and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')")) {

            psDWHSubscriptor.setString(1, txtTerminal);

            try (ResultSet rsDWHSubscriptor = psDWHSubscriptor.executeQuery()) {

                while (rsDWHSubscriptor.next()) {
                    dwhSubscription = new DwhSubscription();
                    dwhSubscription.setIdSubscripcion(rsDWHSubscriptor.getString("ID_SUBSCRIPCION"));
                    dwhSubscription.setIdProduct(rsDWHSubscriptor.getString("ID_PRODUCT"));
                }
            }
        }

        if (dwhSubscription == null) {
            DateTimeFormatter formatter = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

            try (PreparedStatement psDWHSubscriptorBajas = connection.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is not null and (id_product!='5004' and id_product!='5025' and id_product!='5040')")) {

                psDWHSubscriptorBajas.setString(1, txtTerminal);

                try (ResultSet rsDWHSubscriptorBajas = psDWHSubscriptorBajas.executeQuery()) {

                    while (rsDWHSubscriptorBajas.next()) {
                        DateTime dt = formatter.parseDateTime(rsDWHSubscriptorBajas.getString("END_DATE"));
                        if (dt.getMillis() > periodo.getFecHasta().getTime() && dt.getMillis() > periodo.getFecDesde().getTime()) {
                            dwhSubscription = new DwhSubscription();
                            dwhSubscription.setIdSubscripcion(rsDWHSubscriptorBajas.getString("ID_SUBSCRIPCION"));
                            dwhSubscription.setIdProduct(rsDWHSubscriptorBajas.getString("ID_PRODUCT"));
                        }
                    }
                }
            }
        }

        return dwhSubscription;
    }
}