package es.gossan.proc.parlem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class HistoricoMigracion3 {

    class cRegistro {

        public String ID_SUBSCRIPCION = null;
        public String ID_ACCOUNT = null;
        public String ICCID = null;
        public String ID_PRODUCT = null;
        public String PRODUCT_NAME = null;
        public String INIT_DATE = null;
        public String STATUS_ID = null;
        public String STATUS_NAME = null;
        public String MSISDN = null;
        public int iCodAbonado = 0;
        public String TXT_TERMINAL = null;
        public Date FEC_DESDE = null;
        public Date FEC_INSTALACION = null;
        public int iCodPaquete = 0;
        public boolean bProcesado = false;
        public String sCruce = null;
        public int iCodCliente = 0;
        public String sServicio = null;
        public String END_DATE = null;
        public Date FEC_DESDE_SERV = null;
        public String CUSTOMER = null;

        @Override
        public String toString() {
            return "Reg " + TXT_TERMINAL + ";" + iCodCliente + ";" + FEC_DESDE + ";" + FEC_INSTALACION + ";" + iCodPaquete + ";" + ID_SUBSCRIPCION
                    + ";" + ID_ACCOUNT + ";" + MSISDN + ";" + ICCID + ";[" + ID_PRODUCT + "];" + PRODUCT_NAME + ";" + INIT_DATE + ";" + END_DATE + ";"
                    + STATUS_ID + ";" + STATUS_NAME + ";" + FEC_DESDE_SERV + ";" + bProcesado + ";" + sCruce + ";[" + sServicio + "]";

        }

    }

    public static void main(String[] args) throws InterruptedException {

        HistoricoMigracion3 oFtpCdrs = new HistoricoMigracion3();
        try {
            oFtpCdrs.getListing(args[0]);
        } catch (ArrayIndexOutOfBoundsException a) {
            // oFtpCdrs.getListing(p, null);
            DateTime oNow = new DateTime();
            DateTimeFormatter formatter2 = DateTimeFormat.forPattern("yyyyMMdd");

            oNow = oNow.minusDays(1);

            System.out.println(oNow.toString(formatter2));

            oFtpCdrs.getListing(oNow.toString(formatter2));
            // a.printStackTrace();
        }
    }

    public void getListing(String sParam) {

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pst = connOra.prepareStatement(
                    "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

            PreparedStatement pstCli = connOra.prepareStatement( // cod_cliente in (10166,10133)
                    "select distinct cod_cliente from cc_abonados where  cod_paquete not  in (10000,10001,10022,10023,12,10020,22) order by cod_cliente");

            PreparedStatement pstDWHSubscriptor = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");
            PreparedStatement pstDWHSubscriptorBajas = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is not null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstDWHSubscriptorHisto = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and TO_CHAR(TO_DATE(END_DATE,'DD/MM/YYYY HH24:MI:SS'),'YYYYMMDD')='" + sParam
                            + "' and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstDWHSubscriptorAccount = connOra.prepareStatement(
                    "select * from dwh_subscription where ID_ACCOUNT=? and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");
            PreparedStatement pstAbo2 = connOra.prepareStatement(
                    "select * from cc_abonados where TXT_TERMINAL=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate)  ");

            PreparedStatement pInsBISec = connOra.prepareStatement("INSERT INTO ABOS2 (COD_ABONADO) VALUES ( ? )");

            PreparedStatement Pr = connOra.prepareStatement("Select * from PR_SERVICIO_PARLEM_DWH");

            ResultSet rsPr = Pr.executeQuery();
            TreeMap<String, String> oM1 = new TreeMap<String, String>();

            while (rsPr.next()) {
                String sPa = rsPr.getString("ID_PAQUETE");
                if (rsPr.wasNull())
                    sPa = "nulo";
                String sIdMovil = rsPr.getString("ID_MOVIL");
                if (rsPr.wasNull())
                    sIdMovil = "nulo";
                oM1.put(sPa + ";" + sIdMovil, rsPr.getString("COD_SERVICIO") + ";" + rsPr.getString("COD_SERVICIO_DESCUENTO") + ";"
                        + rsPr.getString("IMP_DESCUENTO") + ";" + rsPr.getString("NUM_MESES_DESCUENTO"));

            }
            rsPr.close();

            TreeSet<String> oS = new TreeSet<String>();
            rsPr = Pr.executeQuery();

            while (rsPr.next()) {
                oS.add(rsPr.getString("COD_SERVICIO"));
            }
            rsPr.close();

            TreeMap<String, TreeSet<String>> mPaq = new TreeMap<String, TreeSet<String>>();
            PreparedStatement pQ = connOra.prepareStatement("Select *  from mk_paquete_servicio");
            ResultSet rsPaq = pQ.executeQuery();

            while (rsPaq.next()) {

                TreeSet<String> oT = mPaq.get(rsPaq.getString("COD_SERVICIO"));
                if (oT == null)
                    oT = new TreeSet<String>();

                Date fMKDesde = rsPaq.getDate("FEC_DESDE");
                if (fMKDesde == null)
                    fMKDesde = new Date(1970, 01, 01);
                Date fMKHasta = rsPaq.getDate("FEC_HASTA");
                if (fMKHasta == null)
                    fMKHasta = new Date(Long.MAX_VALUE);

                oT.add(rsPaq.getString("COD_PAQUETE") + ";" + rsPaq.getString("IMP_PRECIO") + ";" + fMKDesde.getTime() + ";" + fMKHasta.getTime());

                mPaq.put(rsPaq.getString("COD_SERVICIO"), oT);
            }
            rsPaq.close();
            pQ.close();

            TreeSet<String> oM = new TreeSet<String>();
            TreeMap<String, TreeMap<Long, String>> oMap = new TreeMap<String, TreeMap<Long, String>>();
            DateTimeFormatter formatter = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
            DateTimeFormatter formatter2 = DateTimeFormat.forPattern("yyyyMMddHHmmss");
            DateTime dtParam = formatter2.parseDateTime(sParam + "235959");
            DateTime dtParamDesde = formatter2.parseDateTime(sParam + "000000");

            DateTime fDesde = new DateTime(2020, 12, 01, 0, 0, 0);
            {
                {
                    {
                        {

                            int i = 0;

                            Set oSet = oMap.keySet();

                            ResultSet rs = pstCli.executeQuery();
                            while (rs.next()) {
                                TreeMap<String, cRegistro> oAbo = new TreeMap<String, cRegistro>();
                                pst.setInt(1, rs.getInt(1));
                                ResultSet rsAb = pst.executeQuery();

                                int inTeracciones = 0;

                                while (rsAb.next()) {
                                    cRegistro oRegistro = new cRegistro();
                                    oRegistro.TXT_TERMINAL = rsAb.getString("TXT_TERMINAL");
                                    oRegistro.FEC_DESDE = rsAb.getDate("FEC_DESDE");
                                    oRegistro.FEC_INSTALACION = rsAb.getDate("FEC_INSTALACION");
                                    oRegistro.iCodAbonado = rsAb.getInt("COD_ABONADO");
                                    oRegistro.iCodPaquete = rsAb.getInt("COD_PAQUETE");
                                    oRegistro.iCodCliente = rs.getInt(1);

                                    pstDWHSubscriptor.setString(1, rsAb.getString("TXT_TERMINAL"));
                                    ResultSet rsDWHS = pstDWHSubscriptor.executeQuery();
                                    int iEncontrado = 0;
                                    // System.out.println("EE " + oRegistro.toString());
                                    while (rsDWHS.next()) {
                                        iEncontrado = 1;
                                        oRegistro.ID_SUBSCRIPCION = rsDWHS.getString("ID_SUBSCRIPCION");
                                        oRegistro.ID_ACCOUNT = rsDWHS.getString("ID_ACCOUNT");
                                        oRegistro.ICCID = rsDWHS.getString("ICCID");
                                        oRegistro.ID_PRODUCT = rsDWHS.getString("ID_PRODUCT");
                                        oRegistro.PRODUCT_NAME = rsDWHS.getString("PRODUCT_NAME");
                                        oRegistro.INIT_DATE = rsDWHS.getString("INIT_DATE");
                                        oRegistro.STATUS_ID = rsDWHS.getString("STATUS_ID");
                                        oRegistro.STATUS_NAME = rsDWHS.getString("STATUS_NAME");

                                        oRegistro.MSISDN = rsDWHS.getString("MSISDN");
                                        // System.out.println("WW " + oRegistro.toString());
                                        TreeMap<Long, String> oR1 = oMap.get(oRegistro.ID_SUBSCRIPCION);
                                        // System.out.println("AAAA1");
                                        if (rsDWHS.getString("ID_ORIGIN").equals("4") && oR1 == null) {
                                            // System.out.println("AAAA " + oRegistro.toString());
                                            pstDWHSubscriptorHisto.setString(1, oRegistro.TXT_TERMINAL);
                                            ResultSet rsDWHH = pstDWHSubscriptorHisto.executeQuery();
                                            if (rsDWHH.next()) {
                                                // System.out.println("BBB");
                                                TreeMap<Long, String> oR = oMap.get(oRegistro.ID_SUBSCRIPCION);
                                                DateTime dt = formatter.parseDateTime(rsDWHH.getString("END_DATE"));
                                                dt = dt.minusMonths(4);
                                                String s = "111|" + oRegistro.ID_SUBSCRIPCION + "|" + rsDWHH.getString("ID_PRODUCT") + "|"
                                                        + rsDWHH.getString("PRODUCT_NAME") + "|" + dt.toString(formatter) + "|"
                                                        + rsDWHH.getString("END_DATE") + "|3";
                                                DateTime dt1 = formatter.parseDateTime(oRegistro.INIT_DATE);
                                                String s1 = "111|" + oRegistro.ID_SUBSCRIPCION + "|" + oRegistro.ID_PRODUCT + "|"
                                                        + oRegistro.PRODUCT_NAME + "|" + rsDWHH.getString("END_DATE") + "|"
                                                        + rsDWHH.getString("END_DATE") + "|3";

                                                if (oR != null) {
                                                    oR.put(new Long(dt.getMillis() + ""), s);
                                                } else {
                                                    oR = new TreeMap<Long, String>();
                                                    oR.put(new Long(dt.getMillis() + ""), s);
                                                }
                                                oR.put(new Long(dt1.getMillis() + ""), s1);
                                                oMap.put(oRegistro.ID_SUBSCRIPCION, oR);
                                                // System.out.println("AQUI " + oR.toString());
                                            }
                                            rsDWHH.close();
                                        }
                                    }
                                    rsDWHS.close();
                                    if (iEncontrado == 0) {
                                        pstDWHSubscriptorBajas.setString(1, rsAb.getString("TXT_TERMINAL"));
                                        ResultSet rsDWHSB = pstDWHSubscriptorBajas.executeQuery();
                                        int bajas = 0;
                                        while (rsDWHSB.next()) {
                                            // bajas++;
                                            if (bajas == 0) {

                                                DateTime dt = formatter.parseDateTime(rsDWHSB.getString("END_DATE"));
                                                // System.out.println(dt.toString() + " " + fDesde.toString());
                                                if (dt.getMillis() > fDesde.getMillis()) {
                                                    bajas++;
                                                    oRegistro.ID_SUBSCRIPCION = rsDWHSB.getString("ID_SUBSCRIPCION");
                                                    oRegistro.ID_ACCOUNT = rsDWHSB.getString("ID_ACCOUNT");
                                                    oRegistro.ICCID = rsDWHSB.getString("ICCID");
                                                    oRegistro.ID_PRODUCT = rsDWHSB.getString("ID_PRODUCT");
                                                    oRegistro.PRODUCT_NAME = rsDWHSB.getString("PRODUCT_NAME");
                                                    oRegistro.INIT_DATE = rsDWHSB.getString("INIT_DATE");
                                                    oRegistro.STATUS_ID = rsDWHSB.getString("STATUS_ID");
                                                    oRegistro.STATUS_NAME = rsDWHSB.getString("STATUS_NAME");
                                                    oRegistro.END_DATE = rsDWHSB.getString("END_DATE");
                                                    oRegistro.MSISDN = rsDWHSB.getString("MSISDN");
                                                    // System.out.println("Bajas2 " + oRegistro.toString());
                                                }
                                            } else {

                                                DateTime dt = formatter.parseDateTime(rsDWHSB.getString("END_DATE"));
                                                DateTime dtAnt = formatter.parseDateTime(oRegistro.END_DATE);
                                                // System.out.println(dt.toString() + " " + fDesde.toString());
                                                if (dt.getMillis() > fDesde.getMillis() && dt.getMillis() > dtAnt.getMillis()) {
                                                    oRegistro.END_DATE = rsDWHSB.getString("END_DATE");
                                                    // System.out.println("Bajas " + oRegistro.toString());
                                                }

                                            }

                                        }
                                        rsDWHSB.close();
                                    }
                                    // Buscar en
                                    TreeMap<Long, String> oV = null;
                                    if (oRegistro.ID_SUBSCRIPCION != null)
                                        oV = oMap.get(oRegistro.ID_SUBSCRIPCION); // introduzco el registro para tratarse por tener
                                                                                  // movimiento
                                    if (oV != null)
                                        oAbo.put(rsAb.getString("TXT_TERMINAL"), oRegistro);
                                    if (oV != null)
                                        inTeracciones = oV.size() - 1;
                                    // if (oV != null)
                                    // System.out.println("BA " + oV.toString());
                                }
                                rsAb.close();
                                String sAcount = null;

                                String sAnt = "";
                                for (String treeKey : oAbo.keySet()) {

                                    cRegistro oR = oAbo.get(treeKey);
                                    if (oR.ID_ACCOUNT == null)
                                        break;
                                    if (sAcount == null)
                                        sAcount = oR.ID_ACCOUNT;
                                    if (!sAcount.equals(oR.ID_ACCOUNT)) {
                                        // System.out.println(rs.getInt(1) + ";" + sAnt + ";" + oR.ID_ACCOUNT);
                                    }
                                    sAnt = oR.ID_ACCOUNT;
                                }

                                {
                                    // System.out.println("inTeracciones " + inTeracciones);

                                    if (inTeracciones == 1) {

                                        boolean AlaM = false;
                                        for (String treeKey : oAbo.keySet()) {
                                            cRegistro oR = oAbo.get(treeKey);

                                            // modifcas registro
                                            TreeMap<Long, String> oV = oMap.get(oR.ID_SUBSCRIPCION);

                                            String[] oZalma = oV.lastEntry().getValue().split("\\|");
                                            String[] oZalmaFirst = oV.firstEntry().getValue().split("\\|");

                                            // if (oZalma[2].equals(oZalmaFirst[2]))
                                            AlaM = true;
                                            DateTime dt = formatter.parseDateTime(oZalma[4]);
                                            // System.out.println(oZalma[4]);
                                            oR.FEC_DESDE_SERV = new Date(dt.getMillis()); // Fecha del cambio
                                            // oR.ID_PRODUCT = oZalmaFirst[2];
                                            // oR.PRODUCT_NAME = oZalmaFirst[3];
                                            oAbo.put(treeKey, oR);
                                        }
                                        if (AlaM) {
                                            // System.out.println("e");
                                            getPRDWH(oAbo, oM1);
                                            // LOG
                                            // System.out.println("1");

                                            modificarBD(oAbo, mPaq, connOra, sParam, pInsBISec, oS);
                                            // insert select del maxmodificando el max y la fecha desde
                                            // update del max -1 , fecha hasta y el paquete
                                            // System.out.println("2");

                                            for (String treeKey : getKey(oAbo, "fijo")) {
                                                cRegistro oFijo = oAbo.get(treeKey);
                                                // System.out.println(treeKey);

                                                // System.out.println("LOG " + oAbo.get(treeKey).toString());

                                            }
                                            // LOG Movil
                                            for (String treeKey : getKey(oAbo, "movil")) {
                                                cRegistro oFijo = oAbo.get(treeKey);
                                                // System.out.println("LOGM " + oAbo.get(treeKey).toString());
                                            }
                                        }
                                    }
                                    // System.out.println("Cli " + rs.getInt(1) + " " + inTeracciones);

                                }
                            }
                            rs.close();

                        }
                    }
                }
                //
            }

        } catch (Exception op) {
            op.printStackTrace();
        }

    }

    public String[] getKey(TreeMap<String, cRegistro> oM, String operacion) {

        TreeSet<String> oSe = new TreeSet<String>();

        for (String treeKey : oM.keySet()) {
            if (operacion.equals("movil") && (treeKey.startsWith("6") || treeKey.startsWith("7"))) {
                oSe.add(treeKey);
            }
            if (operacion.equals("fijo") && (treeKey.startsWith("8") || treeKey.startsWith("9"))) {
                oSe.add(treeKey);
            }
        }
        String[] sS = new String[oSe.size()];
        Object[] sO = oSe.toArray();

        for (int i = 0; i < sS.length; i++)
            sS[i] = (String) sO[i];

        return sS;
    }

    public void getPRDWH(TreeMap<String, cRegistro> oAbo, TreeMap<String, String> oM1) {
        for (String treeKey : getKey(oAbo, "fijo")) {
            // System.out.println(treeKey + " " + oAbo.get(treeKey).ID_ACCOUNT + " " + oAbo.get(treeKey).MSISDN);

            cRegistro oR = oAbo.get(treeKey);
            // Si eres un fijo
            if (treeKey.startsWith("9") || treeKey.startsWith("8")) { // Convergentes Fibra MM

                // Este fijo tiene un convergente

                for (String treeKey2 : getKey(oAbo, "movil")) {
                    // System.out.println("EEE " + oAbo.get(treeKey2).ID_ACCOUNT + " " + oAbo.get(treeKey).ID_ACCOUNT + " " + treeKey2 + "
                    // "
                    // + oAbo.get(treeKey2).ID_PRODUCT);
                    if (oAbo.get(treeKey).ID_ACCOUNT != null && oAbo.get(treeKey2).ID_ACCOUNT != null
                            && oAbo.get(treeKey).ID_ACCOUNT.equals(oAbo.get(treeKey2).ID_ACCOUNT)
                            && (treeKey2.startsWith("6") || treeKey2.startsWith("7"))
                            && !(oAbo.get(treeKey2).ID_PRODUCT.equals("5031") || oAbo.get(treeKey2).ID_PRODUCT.equals("5032")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("5033") || oAbo.get(treeKey2).ID_PRODUCT.equals("5034")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("5035") || oAbo.get(treeKey2).ID_PRODUCT.equals("5057"))
                            && (oAbo.get(treeKey2).ID_PRODUCT.equals("577") || oAbo.get(treeKey2).ID_PRODUCT.equals("586")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("588") || oAbo.get(treeKey2).ID_PRODUCT.equals("589")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("590") || oAbo.get(treeKey2).ID_PRODUCT.equals("600")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("601") || oAbo.get(treeKey2).ID_PRODUCT.equals("602")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("604") || oAbo.get(treeKey2).ID_PRODUCT.equals("605")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("606") || oAbo.get(treeKey2).ID_PRODUCT.equals("607")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("608"))) {

                        // Recorrer los que tengan el oAbo.get(treeKey2).ID_ACCOUNT por si hubiera otro candidato... espero que no
                        for (String posibles : getKey(oAbo, "movil")) {
                            if (oAbo.get(treeKey).ID_ACCOUNT.equals(oAbo.get(posibles).ID_ACCOUNT)
                                    && (posibles.startsWith("6") || posibles.startsWith("7"))
                                    && !(oAbo.get(posibles).ID_PRODUCT.equals("5031") || oAbo.get(posibles).ID_PRODUCT.equals("5032")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("5033") || oAbo.get(posibles).ID_PRODUCT.equals("5034")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("5035") || oAbo.get(posibles).ID_PRODUCT.equals("5057"))
                                    && (oAbo.get(posibles).ID_PRODUCT.equals("577") || oAbo.get(posibles).ID_PRODUCT.equals("586")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("588") || oAbo.get(posibles).ID_PRODUCT.equals("589")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("590") || oAbo.get(posibles).ID_PRODUCT.equals("600")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("601") || oAbo.get(posibles).ID_PRODUCT.equals("602")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("604") || oAbo.get(posibles).ID_PRODUCT.equals("605")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("606") || oAbo.get(posibles).ID_PRODUCT.equals("607")
                                            || oAbo.get(posibles).ID_PRODUCT.equals("608"))) {
                                if (!(posibles.equals(treeKey2))) {
                                    System.out.println("Error de candidata" + oAbo.get(treeKey2).toString());
                                }
                            }
                        }
                        if (!((oAbo.get(treeKey).ID_PRODUCT.equals("5016") && oAbo.get(treeKey2).ID_PRODUCT.equals("577")) // Los
                                                                                                                           // separados de
                                                                                                                           // Ferran email
                                                                                                                           // 6/
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5019") && oAbo.get(treeKey2).ID_PRODUCT.equals("577"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5021") && oAbo.get(treeKey2).ID_PRODUCT.equals("577"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5023") && oAbo.get(treeKey2).ID_PRODUCT.equals("577"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5019") && oAbo.get(treeKey2).ID_PRODUCT.equals("588"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5021") && oAbo.get(treeKey2).ID_PRODUCT.equals("588"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5023") && oAbo.get(treeKey2).ID_PRODUCT.equals("589"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5026") && oAbo.get(treeKey2).ID_PRODUCT.equals("601"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5020") && oAbo.get(treeKey2).ID_PRODUCT.equals("602"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5026") && oAbo.get(treeKey2).ID_PRODUCT.equals("602"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5027") && oAbo.get(treeKey2).ID_PRODUCT.equals("602"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5020") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5029") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5030") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5026") && oAbo.get(treeKey2).ID_PRODUCT.equals("606"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5029") && oAbo.get(treeKey2).ID_PRODUCT.equals("606"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5027") && oAbo.get(treeKey2).ID_PRODUCT.equals("606"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5030") && oAbo.get(treeKey2).ID_PRODUCT.equals("606")) // ajara
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5020") && oAbo.get(treeKey2).ID_PRODUCT.equals("601")) // 20/11
                                                                                                                                // separado
                                                                                                                                // ferran
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5027") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5028") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5029") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5002") && oAbo.get(treeKey2).ID_PRODUCT.equals("586")) // ajara
                                                                                                                                // 30/11
                                                                                                                                // por
                                                                                                                                // ferran
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5002") && oAbo.get(treeKey2).ID_PRODUCT.equals("588"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5018") && oAbo.get(treeKey2).ID_PRODUCT.equals("604"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5021") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5022") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5024") && oAbo.get(treeKey2).ID_PRODUCT.equals("601"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5030") && oAbo.get(treeKey2).ID_PRODUCT.equals("608"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5036") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5038") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5042") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))

                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5000") && oAbo.get(treeKey2).ID_PRODUCT.equals("586"))

                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5030") && oAbo.get(treeKey2).ID_PRODUCT.equals("607")))) {
                            String sRes = (String) oM1.get(oAbo.get(treeKey).ID_PRODUCT + ";" + oAbo.get(treeKey2).ID_PRODUCT);
                            cRegistro oMov = oAbo.get(treeKey2);
                            oMov.sCruce = treeKey;
                            if (sRes != null)
                                oMov.sServicio = "fijo";
                            oAbo.put(treeKey2, oMov);
                            cRegistro oFijo = oAbo.get(treeKey);
                            oFijo.sCruce = treeKey2;
                            if (sRes != null)
                                oFijo.sServicio = sRes;
                            oAbo.put(treeKey, oFijo);
                        }

                        // System.out.println("CC " + oAbo.get(treeKey).toString() + " " + oAbo.get(treeKey2).toString());
                        // Convergentes
                    } else {
                        // fijos que tienen nulo el id_account Fibra Adamo o ADSL
                        // System.out.println("NN " + oAbo.get(treeKey).toString() + " " + oAbo.get(treeKey2).toString());
                        // System.out.println("NN " + oAbo.get(treeKey).ID_ACCOUNT + " " + oAbo.get(treeKey2).ID_ACCOUNT);
                        if (oAbo.get(treeKey).ID_ACCOUNT == null && oAbo.get(treeKey2).ID_ACCOUNT != null && (oAbo.get(treeKey).iCodPaquete == 10079)
                                && (treeKey2.startsWith("6") || treeKey2.startsWith("7"))
                                && !(oAbo.get(treeKey2).ID_PRODUCT.equals("5031") || oAbo.get(treeKey2).ID_PRODUCT.equals("5032")
                                        || oAbo.get(treeKey2).ID_PRODUCT.equals("5033") || oAbo.get(treeKey2).ID_PRODUCT.equals("5034")
                                        || oAbo.get(treeKey2).ID_PRODUCT.equals("5035") || oAbo.get(treeKey2).ID_PRODUCT.equals("5057"))
                                && (oAbo.get(treeKey2).ID_PRODUCT.equals("585") || oAbo.get(treeKey2).ID_PRODUCT.equals("593")
                                        || oAbo.get(treeKey2).ID_PRODUCT.equals("609"))) {

                            String sRes = (String) oM1.get("-1;" + oAbo.get(treeKey2).ID_PRODUCT);

                            cRegistro oMov = oAbo.get(treeKey2);
                            oMov.sCruce = treeKey;
                            if (sRes != null)
                                oMov.sServicio = "fijo";
                            oAbo.put(treeKey2, oMov);
                            cRegistro oFijo = oAbo.get(treeKey);
                            oFijo.sCruce = treeKey2;
                            if (sRes != null)
                                oFijo.sServicio = sRes;
                            oAbo.put(treeKey, oFijo);

                            // System.out.println("AA " + oAbo.get(treeKey).toString() + " " + oAbo.get(treeKey2).toString());
                        }

                    }
                }

            }

            // if (oR.ID_PRODUCT.equals("5031") || oR.ID_PRODUCT.equals("5032") || oR.ID_PRODUCT.equals("5033") ||
            // oR.ID_PRODUCT.equals("5034") || oR.ID_PRODUCT.equals("5035") )

            // Linea adicional

            // Lo que sea y al final
            // oR.bProcesado=true;
            // oAbo.put(treeKey, oR);

        }
        for (String treeKey : getKey(oAbo, "fijo")) { // Segunda vuelta para intentar casar los fijos con moviles por
            // medio de pr
            // System.out.println(treeKey + " " + oAbo.get(treeKey).ID_ACCOUNT + " " + oAbo.get(treeKey).MSISDN);

            cRegistro oR = oAbo.get(treeKey);

            if (oAbo.get(treeKey).sCruce == null) {

                for (String treeKey2 : getKey(oAbo, "movil")) {
                    // System.out.println("M " + oAbo.get(treeKey2));
                    if (oAbo.get(treeKey2).ID_PRODUCT != null
                            && !(oAbo.get(treeKey2).ID_PRODUCT.equals("5031") || oAbo.get(treeKey2).ID_PRODUCT.equals("5032")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("5033") || oAbo.get(treeKey2).ID_PRODUCT.equals("5034")
                                    || oAbo.get(treeKey2).ID_PRODUCT.equals("5035") || oAbo.get(treeKey2).ID_PRODUCT.equals("5057"))) {
                        String sRes = (String) oM1.get(oAbo.get(treeKey).ID_PRODUCT + ";" + oAbo.get(treeKey2).ID_PRODUCT);
                        if (sRes != null) {
                            cRegistro oMov = oAbo.get(treeKey2);
                            oMov.sCruce = treeKey;
                            oMov.sServicio = "fijo";
                            oAbo.put(treeKey2, oMov);
                            cRegistro oFijo = oAbo.get(treeKey);
                            oFijo.sCruce = treeKey2;
                            oFijo.sServicio = sRes;
                            oAbo.put(treeKey, oFijo);

                            // System.out.println("AA1 " + oAbo.get(treeKey).toString() + " " +
                            // oAbo.get(treeKey2).toString());
                        }
                    }
                }
            }
        }
        // Tercera iteracion sobre fijos,,, para buscar si no tiene posible cruce
        for (String treeKey : getKey(oAbo, "fijo")) {
            if (oAbo.get(treeKey).sCruce == null) {
                String sRes = (String) oM1.get(oAbo.get(treeKey).ID_PRODUCT + ";nulo");
                if (sRes != null) {
                    cRegistro oFijo = oAbo.get(treeKey);
                    oFijo.sServicio = sRes;
                    oAbo.put(treeKey, oFijo);
                    // System.out.println("BB1 " + oFijo.toString());
                }
            }
        }
        for (String treeKey : getKey(oAbo, "movil")) {
            if (oAbo.get(treeKey).sCruce == null) {
                String sRes = (String) oM1.get("nulo;" + oAbo.get(treeKey).ID_PRODUCT);
                if (sRes != null) {
                    cRegistro oMovil = oAbo.get(treeKey);
                    oMovil.sServicio = sRes;
                    oAbo.put(treeKey, oMovil);
                    // System.out.println("BB1 " + oMovil.toString());
                }
            }
        }
    }

    public void log(TreeMap<String, cRegistro> oAbo, PreparedStatement pstDWHSubscriptorBajas) throws SQLException {
        // LOG
        for (String treeKey : getKey(oAbo, "fijo")) {
            cRegistro oFijo = oAbo.get(treeKey);
            // System.out.println(treeKey);
            if (oFijo.sServicio == null) {
                if (oFijo.sCruce != null) {
                    // oErrores.add(oFijo.ID_PRODUCT + ";" + oAbo.get(oFijo.sCruce).ID_PRODUCT);
                } else {
                    // oErrores.add(oFijo.ID_PRODUCT + ";");
                }
                if (oFijo.sCruce == null && !(oFijo.iCodPaquete == 10010 || oFijo.iCodPaquete == 10012 || oFijo.iCodPaquete == 10021
                        || oFijo.iCodPaquete == 32 || oFijo.iCodPaquete == 10011)) {
                    try {
                        pstDWHSubscriptorBajas.setString(1, treeKey);
                    } catch (SQLException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                    ResultSet rsBaja = pstDWHSubscriptorBajas.executeQuery();
                    int iBaja = 0;
                    while (rsBaja.next()) {
                        // System.out.println("LOG " + oAbo.get(treeKey).toString());
                        iBaja = 6;
                    }
                    if (iBaja == 0) {
                        // System.out.println("LOG " + oAbo.get(treeKey).toString() + " " + iBaja);
                    }
                }
            }
            // if (oAbo.get(treeKey).ID_PRODUCT != null && oAbo.get(treeKey).sServicio == null &&
            // oAbo.get(treeKey).END_DATE == null)
            // System.out.println("LOG " + oAbo.get(treeKey).toString());

        }
        // LOG Movil
        for (String treeKey : getKey(oAbo, "movil")) {
            cRegistro oFijo = oAbo.get(treeKey);
            if (oFijo.sServicio == null) {
                pstDWHSubscriptorBajas.setString(1, treeKey);
                ResultSet rsBaja = pstDWHSubscriptorBajas.executeQuery();
                int iBaja = 0;
                while (rsBaja.next()) {
                    // System.out.println("LOG " + oAbo.get(treeKey).toString());
                    iBaja = 6;
                }
                if (iBaja == 0 && oAbo.get(treeKey).ID_ACCOUNT == null) {
                    // System.out.println("LOG " + oAbo.get(treeKey).toString() + " " + iBaja);
                }
            }
            // if (oAbo.get(treeKey).ID_PRODUCT != null && oAbo.get(treeKey).sServicio == null && oAbo.get(treeKey).END_DATE == null)
            // System.out.println("LOGM " + oAbo.get(treeKey).toString());
        }

    }

    void modificarBD(TreeMap<String, cRegistro> oAbo, TreeMap<String, TreeSet<String>> mPaq, Connection con, String sParam,
            PreparedStatement pInsCCAbo, TreeSet<String> oS) throws SQLException {
        // System.out.println("OPA1 ");
        for (String treeKey : oAbo.keySet()) {
            cRegistro oFijo = oAbo.get(treeKey);
            // System.out.println("OPA " + oFijo.toString());
            if (oFijo.sServicio != null) {

                String[] sServicio = oFijo.sServicio.split(";");
                if (sServicio != null && sServicio.length > 1) {
                    // insert select del maxmodificando el max y la fecha desde
                    // update del max -1 , fecha hasta y el paquete
                    TreeSet<String> sPaq = mPaq.get(sServicio[0]);
                    String[] sPaq1 = null;
                    DateTime oFecAux = new DateTime(oFijo.FEC_DESDE_SERV.getTime());
                    for (String keyS : sPaq) {
                        sPaq1 = keyS.split(";");
                        DateTime fDesde = new DateTime(new Long(sPaq1[2]).longValue());
                        DateTime fHasta = new DateTime(new Long(sPaq1[3]).longValue());
                        if (fDesde.getMillis() < oFecAux.getMillis() && oFecAux.getMillis() < fHasta.getMillis())
                            break;

                    }

                    int iMes = oFijo.FEC_DESDE_SERV.getMonth() + 1;
                    String sMes = iMes + "";
                    if (iMes < 9)
                        sMes = "0" + iMes;

                    int iDia = oFijo.FEC_DESDE_SERV.getMonth() + 1;
                    String sDia = iDia + "";
                    if (iDia < 9)
                        sMes = "0" + iMes;
                    DateTimeFormatter fmt2 = DateTimeFormat.forPattern("yyyyMMdd");

                    String sFecha = oFecAux.toString(fmt2);
                    // System.out.println("OPA3 " + oFijo.toString() + " " + sFecha + " " + sParam);
                    if (!sFecha.equals(sParam)) // con esto evitar cambios en otros dias
                        continue;
                    System.out.println("OPA2 " + oFijo.toString());

                    pInsCCAbo.setInt(1, oFijo.iCodCliente);
                    try {
                        pInsCCAbo.executeUpdate();
                    } catch (SQLException op) {

                    }

                }
            }
        }
    }
}