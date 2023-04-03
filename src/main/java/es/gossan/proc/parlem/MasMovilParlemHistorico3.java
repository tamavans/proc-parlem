package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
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

public class MasMovilParlemHistorico3 {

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

        MasMovilParlemHistorico3 oFtpCdrs = new MasMovilParlemHistorico3();
        try {
            oFtpCdrs.getListing(args[0], args[1]);
        } catch (ArrayIndexOutOfBoundsException a) {
            // oFtpCdrs.getListing(p, null);
            DateTime oNow = new DateTime();
            DateTimeFormatter formatter2 = DateTimeFormat.forPattern("yyyyMMdd");

            String sNow = "/home/gossan/DWH/test/" + oNow.toString(formatter2) + "_0900\\DWH_HISTORICO_CAMBIO_TARIFA_03.txt";
            oNow = oNow.minusDays(1);

            System.out.println(oNow.toString(formatter2) + " " + sNow);

            oFtpCdrs.getListing(oNow.toString(formatter2), sNow);
            // a.printStackTrace();
        }
    }

    public void getListing(String sParam, String sFile) {

        try {
            // sParam = "20210224";
            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pst = connOra.prepareStatement(
                    "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

            PreparedStatement pstCli = connOra.prepareStatement( // cod_cliente in (10166,10133)
                    "select distinct cod_cliente from cc_abonados where   cod_paquete not  in (10000,10001,10022,10023,12,10020,22) order by cod_cliente");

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

            PreparedStatement pUpdBI = connOra.prepareStatement(
                    "update bi_abonados a set cod_paqueteservicio = ?, fec_hasta =? where cod_abonado=? and cod_sec = (select max(cod_sec)-1 from bi_abonados b where b.cod_abonado=a.cod_Abonado)");
            PreparedStatement pUpdCC = connOra.prepareStatement(
                    "update cc_abonados a set cod_paquete = ?, fec_hasta =? where cod_abonado=? and cod_sec = (select max(cod_sec)-1 from bi_abonados b where b.cod_abonado=a.cod_Abonado)");

            PreparedStatement pInsCC = connOra
                    .prepareStatement(" INSERT INTO CC_ABONADO_SERVICIO (  COD_SEC, COD_ABONADO, COD_SERVICIO,  FEC_DESDE, FEC_HASTA, IMP_PRECIO,  "
                            + " NUM_CICLOS_FACT, NUM_CICLOS_APLICAR, IND_FACTURABLE, " + " COD_EMPRESA, IND_PRORRATEO, NUM_CONTADOR_DESC, "
                            + " NUM_CONTADOR_ORIG, COD_ARTICULOS, NUM_CICLOS_APLICAR_SERVICIO, " + " TXT_CONCEPTO, FEC_BAJA, NUM_UNIDADES, "
                            + " IND_TIPO_DESCUENTO, NUM_DESCUENTO)  "
                            + " VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,to_date(?,'DD/MM/YYYY HH24:MI:SS'),?,?,?)");

            PreparedStatement pInsBI = connOra.prepareStatement(
                    "INSERT INTO BI_ABONADOSERVICIO ( " + " COD_ABONADO, COD_SEC, COD_SERVICIO, " + " FEC_DESDE, FEC_HASTA, NUM_CONTADOR_DESC, "
                            + " NUM_CONTADOR_ORIG, COD_EMPRESA, IMP_SERVICIO, " + " NUM_CICLOS_APLICAR_SERVICIO, IND_PRORRATEO, NUM_UNIDADES, "
                            + " IND_TIPO_DESCUENTO, NUM_DESCUENTO) " + " VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,? )");
            PreparedStatement pInsBIAbo = null;
            PreparedStatement pInsCCAbo = null;
            pInsBIAbo = connOra.prepareStatement("INSERT INTO BI_ABONADOS (COD_ABONADO, COD_SEC, COD_CLIENTE, "
                    + "   FEC_DESDE, FEC_HASTA, TXT_TERMINAL,    COD_PATRONTASABLE, COD_PAQUETESERVICIO, COD_AGRUPACIONDESCUENTOS, "
                    + "   NUM_FACTINTERNO, COD_EMPRESA, IND_ACTUACION,    COD_PATRONTASABLE_DESCUENTO, COD_CICLO, COD_PERIODO_FACTURADO, "
                    + "   COD_PREPAGO, NUM_MINUTOSLIBRES, COD_CTAFACTURABLE,   IND_ACTUACION_OLD, COD_MASMOVIL) SELECT "
                    + "   COD_ABONADO, COD_SEC+1, COD_CLIENTE,    ?, NULL, TXT_TERMINAL, "
                    + "   COD_PATRONTASABLE, ?, COD_AGRUPACIONDESCUENTOS,    NUM_FACTINTERNO, COD_EMPRESA, IND_ACTUACION, "
                    + "   COD_PATRONTASABLE_DESCUENTO, COD_CICLO, COD_PERIODO_FACTURADO, " + "   COD_PREPAGO, NUM_MINUTOSLIBRES, COD_CTAFACTURABLE, "
                    + "   IND_ACTUACION_OLD, COD_MASMOVIL FROM BI_ABONADOS b WHERE COD_ABONADO=? AND COD_SEC  = (SELECT MAX(COD_SEC) FROM BI_ABONADOS c WHERE c.COD_ABONADO=b.cod_abonado)");

            pInsCCAbo = connOra.prepareStatement("INSERT INTO CC_ABONADOS (   COD_ABONADO, COD_SEC, COD_CLIENTE, "
                    + "   TXT_TERMINAL, COD_DIRECCION, FEC_ALTA,    FEC_BAJA, FEC_INSTALACION, FEC_DESDE, "
                    + "   FEC_HASTA, COD_PAQUETE, COD_AGRUPACIONDESCUENTO,    COD_PLANTARIFARIO, COD_DESCUENTOTARIFARIO, TXT_OBSERVACIONES, "
                    + "   COD_EMPRESA, COD_PREPAGO, IND_SNMP,    TXT_ALIAS, COD_CICLO, COD_CTAFACTURABLE, "
                    + "   NUM_MINUTOSLIBRES, COD_TECNOLOGIA, COD_PASS_TOKEN,    COD_PROVISION, COD_COMERCIAL, COD_MASMOVIL, "
                    + "   COD_CHEMA) SELECT COD_ABONADO, COD_SEC+1, COD_CLIENTE, "
                    + "   TXT_TERMINAL, COD_DIRECCION, FEC_ALTA,    FEC_BAJA, FEC_INSTALACION, ?, "
                    + "   NULL, ?, COD_AGRUPACIONDESCUENTO,  COD_PLANTARIFARIO, COD_DESCUENTOTARIFARIO, TXT_OBSERVACIONES, "
                    + "   COD_EMPRESA, COD_PREPAGO, IND_SNMP,    TXT_ALIAS, COD_CICLO, COD_CTAFACTURABLE, "
                    + "   NUM_MINUTOSLIBRES, COD_TECNOLOGIA, COD_PASS_TOKEN,    COD_PROVISION, COD_COMERCIAL, COD_MASMOVIL, "
                    + "   COD_CHEMA FROM CC_ABONADOS b WHERE COD_ABONADO=? AND COD_SEC  = (SELECT MAX(COD_SEC) FROM CC_ABONADOS c WHERE c.COD_ABONADO=b.cod_abonado)");

            PreparedStatement pInsCCSec = connOra
                    .prepareStatement("select max(cod_sec) from CC_ABONADO_SERVICIO where cod_abonado=? and cod_servicio=?");
            PreparedStatement pInsBISec = connOra
                    .prepareStatement("select max(cod_sec) from BI_ABONADOSERVICIO  where cod_abonado=? and cod_servicio=?");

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
                            // FileInputStream fis = new FileInputStream("/guarrerias/DWH_HISTORICO_CAMBIO_TARIFA_0311.txt");
                            FileInputStream fis = new FileInputStream(sFile);
                            // "/home/gossan/DWH/20201209_0900/DWH_HISTORICO_CAMBIO_TARIFA_03.txt");

                            InputStreamReader fisr = new InputStreamReader(fis, "ISO-8859-1");
                            BufferedReader brStdIn = new BufferedReader(fisr);
                            int i = 0;
                            {

                                String s;
                                DateTime dtAnt = null;
                                while ((s = brStdIn.readLine()) != null) {
                                    // if (!s.contains("19514626"))
                                    // continue;
                                    String[] oZalma = null;
                                    oZalma = s.split("\\|");

                                    long iI = new Long(oZalma[1]).longValue();

                                    DateTime dt = formatter.parseDateTime(oZalma[4]);
                                    if (dtAnt == null)
                                        dtAnt = dt;

                                    if (dt.getMillis() > dtParam.getMillis())
                                        continue;

                                    if (!(oZalma[2].equals("5025") || oZalma[2].equals("5004") || oZalma[2].equals("5040"))) {
                                        i++;
                                        TreeMap<Long, String> oR = oMap.get(oZalma[1]);
                                        if (oR != null) {
                                            oR.put(new Long(dt.getMillis() + ""), s);
                                        } else {
                                            oR = new TreeMap<Long, String>();
                                            oR.put(new Long(dt.getMillis() + ""), s);
                                        }
                                        oMap.put(oZalma[1], oR);
                                        dtAnt = dt;
                                    }
                                }

                            }

                            // System.out.println(oMap.get("19514626"));
                            Set oSet = oMap.keySet();

                            for (Object treeKey : oSet.toArray()) {
                                // System.out.println(treeKey);
                                TreeMap<Long, String> oV = oMap.get(treeKey);

                                Long dtAnt = null;
                                Long KeyAnt = null;

                                Set<Long> keys = oV.keySet();
                                Long[] array = keys.toArray(new Long[keys.size()]);

                                TreeSet<Long> vAux = new TreeSet<Long>();

                                for (int l = 0; l < array.length; l++) {

                                    if (l == 0) {
                                        dtAnt = array[l];
                                    }
                                    if ((dtAnt.longValue() + 1 * 86400000) < array[l].longValue()) {
                                        // System.out.println("2 " + array[l] + " " + l + " " + dtAnt);

                                        vAux.add(dtAnt);
                                        dtAnt = array[l];

                                    } else
                                        dtAnt = array[l];

                                }
                                vAux.add(dtAnt);
                                // System.out.println("FF " + oV.toString());
                                TreeMap<Long, String> oV1 = new TreeMap<Long, String>();

                                boolean bAlguno = false;
                                DateTime oTAnt = null;
                                for (Object oI : vAux.toArray()) {
                                    oV1.put((Long) oI, oV.get(oI));
                                    DateTime dt = new DateTime((Long) oI);
                                    if (dt.getMillis() > fDesde.getMillis())
                                        bAlguno = true;
                                    if (oTAnt != null && oTAnt.getMillis() < fDesde.getMillis() && dt.getMillis() < fDesde.getMillis())
                                        oV1.remove(oTAnt.getMillis());

                                    oTAnt = dt;
                                }

                                if (oV1.size() == 1) // Si solo hay un registro tiene que ser el ultimo y por lo tanto lo quito
                                    bAlguno = false;

                                if (oV1 != null && bAlguno) {

                                    oMap.put((String) treeKey, oV1);
                                } else {
                                    oMap.remove((String) treeKey);
                                }
                            }

                            for (String treeKey : oMap.keySet()) {
                                TreeMap<Long, String> oV = oMap.get(treeKey);
                                TreeMap<Long, String> oVacio = new TreeMap<Long, String>();
                                int kk = 0;
                                oV.size();
                                // System.out.println("AA1 " + oMap.get(treeKey).toString());
                                for (Long treeKey2 : oV.keySet()) {

                                    if (kk > oV.size() - 3) {
                                        oVacio.put(treeKey2, oV.get(treeKey2));
                                    }
                                    kk++;
                                }
                                oMap.put(treeKey, oVacio);

                                // System.out.println("AA " + oMap.get(treeKey).toString());

                            }
                            for (String treeKey : oMap.keySet()) {
                                TreeMap<Long, String> oV = oMap.get(treeKey);

                                // System.out.println("AA1 " + oV.toString());

                            }
                            // System.out.println("Fin: " + oMap.get("19514626"));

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
                                        // System.out.println("WW " + oRegistro.toString() + " [" + oR1 + "] " + rsDWHS.getString("ID_ORIGIN"));
                                        if (rsDWHS.getString("ID_ORIGIN").equals("4") && oR1 == null) {
                                            // System.out.println("Entras");
                                            pstDWHSubscriptorHisto.setString(1, oRegistro.TXT_TERMINAL);
                                            ResultSet rsDWHH = pstDWHSubscriptorHisto.executeQuery();
                                            if (rsDWHH.next()) {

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
                                                    System.out.println("Bajas " + oRegistro.toString());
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
                                    // System.out.println("oV " + oV.toString());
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
                                    // System.out.println(oAbo.get(treeKey));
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

                                            if (!oZalma[2].equals(oZalmaFirst[2]))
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

                                            modificarBD(pUpdCC, pUpdBI, pInsCC, pInsBI, oAbo, mPaq, connOra, sParam, pInsCCAbo, pInsBIAbo, pInsCCSec,
                                                    pInsBISec, oS);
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
                    // System.out.println("EEE " + oAbo.get(treeKey2).ID_ACCOUNT + " " + oAbo.get(treeKey).ID_ACCOUNT + " " + treeKey2 + " "
                    // + oAbo.get(treeKey2).ID_PRODUCT + " " + oAbo.get(treeKey).ID_PRODUCT);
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
                        // System.out.println(treeKey + " " + treeKey2 + " " + oAbo.get(treeKey).ID_PRODUCT + " " + oAbo.get(treeKey2).ID_PRODUCT);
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

                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5022") && oAbo.get(treeKey2).ID_PRODUCT.equals("601"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5041") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5042") && oAbo.get(treeKey2).ID_PRODUCT.equals("577"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5048") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5048") && oAbo.get(treeKey2).ID_PRODUCT.equals("606"))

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

    void modificarBD(PreparedStatement pUpdCC, PreparedStatement pUpdBI, PreparedStatement pInsCC, PreparedStatement pInsBI,
            TreeMap<String, cRegistro> oAbo, TreeMap<String, TreeSet<String>> mPaq, Connection con, String sParam, PreparedStatement pInsCCAbo,
            PreparedStatement pInsBIAbo, PreparedStatement pInsCCSec, PreparedStatement pInsBISec, TreeSet<String> oS) throws SQLException {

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

                    // si mi cambio ya esta en bd updatea solo
                    PreparedStatement PstSAbo = con.prepareStatement(
                            "select cod_sec,fec_desde,fec_hasta from cc_abonados where cod_abonado=? and fec_desde=to_date(?,'YYYYMMDD')");
                    PstSAbo.setInt(1, oFijo.iCodAbonado);
                    // System.out.println(sFecha);
                    PstSAbo.setString(2, sFecha);
                    ResultSet rsSAbo = PstSAbo.executeQuery();
                    boolean bEsta = false;
                    Date fDesdeAbo = null;
                    Date fHastaAbo = null;
                    // System.out.println("OPA3 " + oFijo.toString());

                    if (rsSAbo.next()) {
                        // System.out.println("OPA5 " + oFijo.toString());

                        // Updaate no insert select
                        // System.out.println("No puede ser");
                        bEsta = true;
                        fDesdeAbo = rsSAbo.getDate("FEC_DESDE");
                        fHastaAbo = rsSAbo.getDate("FEC_HASTA");
                        PreparedStatement pUpdBI2 = con
                                .prepareStatement("update bi_abonados a set cod_paqueteservicio = ? where cod_abonado=? and cod_sec = ?");
                        PreparedStatement pUpdCC2 = con
                                .prepareStatement("update cc_abonados a set cod_paquete = ? where cod_abonado=? and cod_sec = ?");
                        pUpdBI2.setString(1, sPaq1[0]);

                        pUpdBI2.setInt(2, oFijo.iCodAbonado);
                        pUpdBI2.setInt(3, rsSAbo.getInt("cod_sec"));
                        pUpdBI2.executeUpdate();
                        pUpdBI2.close();

                        // Updateamos bi y CC abonados
                        pUpdCC2.setString(1, sPaq1[0]);

                        pUpdCC2.setInt(2, oFijo.iCodAbonado);
                        pUpdCC2.setInt(3, rsSAbo.getInt("cod_sec"));

                        pUpdCC2.executeUpdate();
                        pUpdCC2.close();
                    } else {
                        // System.out.println("No puede ser11");
                        // InsertSelect
                        // System.out.println("OPA6 " + oFijo.toString());
                        PreparedStatement pInsBIAbup = con.prepareStatement(
                                "update BI_ABONADOS b set fec_hasta=? where COD_ABONADO=? AND COD_SEC  = (SELECT MAX(COD_SEC) FROM BI_ABONADOS c WHERE c.COD_ABONADO=b.cod_abonado)");
                        pInsBIAbup.setDate(1, oFijo.FEC_DESDE_SERV);

                        pInsBIAbup.setInt(2, oFijo.iCodAbonado);
                        pInsBIAbup.executeUpdate();
                        pInsBIAbup.close();

                        PreparedStatement pInsCCAbup = con.prepareStatement(
                                "update CC_ABONADOS b set fec_hasta=? where COD_ABONADO=? AND COD_SEC  = (SELECT MAX(COD_SEC) FROM CC_ABONADOS c WHERE c.COD_ABONADO=b.cod_abonado)");
                        pInsCCAbup.setDate(1, oFijo.FEC_DESDE_SERV);

                        pInsCCAbup.setInt(2, oFijo.iCodAbonado);
                        pInsCCAbup.executeUpdate();
                        pInsCCAbup.close();

                        pInsBIAbo.setDate(1, oFijo.FEC_DESDE_SERV);
                        pInsBIAbo.setString(2, sPaq1[0]);
                        pInsBIAbo.setInt(3, oFijo.iCodAbonado);
                        pInsBIAbo.executeUpdate();

                        pInsCCAbo.setDate(1, oFijo.FEC_DESDE_SERV);
                        pInsCCAbo.setString(2, sPaq1[0]);
                        pInsCCAbo.setInt(3, oFijo.iCodAbonado);
                        pInsCCAbo.executeUpdate();

                    }
                    rsSAbo.close();
                    PstSAbo.close();
                    // System.out.println("OPA4 " + oFijo.toString());

                    pInsCCSec.setInt(1, oFijo.iCodAbonado);
                    pInsCCSec.setInt(2, new Integer(sServicio[0]));
                    ResultSet rsCodSecCC = pInsCCSec.executeQuery();
                    int iCodSecCC2 = 1;
                    while (rsCodSecCC.next()) {
                        iCodSecCC2 = rsCodSecCC.getInt(1) + 1;
                    }
                    rsCodSecCC.close();
                    // Updateamos lo anterior si hay de abonado servicio
                    PreparedStatement pstUPCCA = con
                            .prepareStatement("select cod_servicio,rowid from cc_abonado_servicio where cod_abonado =? and fec_hasta is null");
                    PreparedStatement pstUPCCAb = con.prepareStatement("UPDATE CC_ABONADO_SERVICIO SET FEC_HASTA=? WHERE ROWID =?");
                    pstUPCCA.setInt(1, oFijo.iCodAbonado);
                    ResultSet rsUPCCA = pstUPCCA.executeQuery();
                    while (rsUPCCA.next()) {
                        if (oS.contains(rsUPCCA.getString(1))) {
                            pstUPCCAb.setDate(1, oFijo.FEC_DESDE_SERV);
                            pstUPCCAb.setString(2, rsUPCCA.getString(2));
                            pstUPCCAb.executeUpdate();
                        }

                    }
                    rsUPCCA.close();
                    pstUPCCA.close();
                    pstUPCCAb.close();

                    PreparedStatement pstUPBIA = con
                            .prepareStatement("select cod_servicio,rowid from bi_abonadoservicio where cod_abonado =? and fec_hasta is null");
                    PreparedStatement pstUPBIAb = con.prepareStatement("UPDATE BI_ABONADOSERVICIO SET FEC_HASTA=? WHERE ROWID =?");
                    pstUPBIA.setInt(1, oFijo.iCodAbonado);
                    ResultSet rsUPBIA = pstUPBIA.executeQuery();
                    while (rsUPBIA.next()) {
                        if (oS.contains(rsUPBIA.getString(1))) {
                            pstUPBIAb.setDate(1, oFijo.FEC_DESDE_SERV);
                            pstUPBIAb.setString(2, rsUPBIA.getString(2));
                            pstUPBIAb.executeUpdate();
                        }

                    }
                    rsUPBIA.close();
                    pstUPBIA.close();
                    pstUPBIAb.close();

                    // Insertamos en abonado-servicio
                    // CC
                    pInsCC.setInt(1, iCodSecCC2);// COD_SEC
                    pInsCC.setInt(2, oFijo.iCodAbonado);// COD_ABONADO
                    pInsCC.setString(3, sServicio[0]);// COD_SERVICIO

                    pInsCC.setDate(4, oFijo.FEC_DESDE_SERV);// FEC_DESDE,
                    pInsCC.setDate(5, null);// FEC_HASTA,

                    // System.out.println(sPaq1[1] + " " + oFijo.toString());
                    Double oD = new Double(sPaq1[1]);

                    pInsCC.setDouble(6, oD.doubleValue());// IMP_PRECIO,
                    pInsCC.setInt(7, 1);// NUM_CICLOS_FACT,
                    pInsCC.setNull(8, java.sql.Types.INTEGER);// NUM_CICLOS_APLICAR,
                    pInsCC.setInt(9, 1);// IND_FACTURABLE, " + "
                    pInsCC.setNull(10, java.sql.Types.VARCHAR);// ;COD_EMPRESA,
                    pInsCC.setInt(11, 1);// IND_PRORRATEO,
                    pInsCC.setNull(12, java.sql.Types.INTEGER);// NUM_CONTADOR_DESC, "
                    pInsCC.setNull(13, java.sql.Types.INTEGER);// + " NUM_CONTADOR_ORIG,
                    pInsCC.setNull(14, java.sql.Types.VARCHAR);// COD_ARTICULOS,
                    pInsCC.setNull(15, java.sql.Types.INTEGER);// NUM_CICLOS_APLICAR_SERVICIO, " + "
                    pInsCC.setNull(16, java.sql.Types.VARCHAR);// TXT_CONCEPTO,
                    pInsCC.setNull(17, java.sql.Types.DATE);// FEC_BAJA,
                    // pInsCC.setDate(5, oFijo.FEC_DESDE_SERV);// FEC_HASTA,
                    pInsCC.setInt(18, 1);// NUM_UNIDADES, "
                    pInsCC.setInt(19, 0);// IND_TIPO_DESCUENTO,
                    pInsCC.setNull(20, java.sql.Types.INTEGER);// NUM_DESCUENTO)
                    pInsCC.executeUpdate();

                    pInsBISec.setInt(1, oFijo.iCodAbonado);
                    pInsBISec.setInt(2, new Integer(sServicio[0]));
                    ResultSet rsCodSecBI = pInsBISec.executeQuery();
                    int iCodSecBI = 1;
                    while (rsCodSecBI.next()) {
                        iCodSecBI = rsCodSecBI.getInt(1) + 1;
                    }
                    rsCodSecBI.close();

                    // System.out.println(oFijo.iCodAbonado + " " + sServicio[0]);
                    pInsBI.setInt(1, oFijo.iCodAbonado);// COD_ABONADO
                    pInsBI.setInt(2, iCodSecBI);// COD_SEC
                    pInsBI.setString(3, sServicio[0]);// COD_SERVICIO

                    pInsBI.setDate(4, oFijo.FEC_DESDE_SERV);// FEC_DESDE,
                    pInsBI.setDate(5, null);// FEC_HASTA,

                    pInsBI.setDouble(6, 1);// NUM_CONTADOR_DESC,
                    pInsBI.setInt(7, 1);// NUM_CONTADOR_ORIG,
                    pInsBI.setNull(8, java.sql.Types.VARCHAR);// COD_EMPRESA,
                    pInsBI.setDouble(9, oD.doubleValue());// IMP_SERVICIO, " + "
                    pInsBI.setNull(10, java.sql.Types.VARCHAR);// ;NUM_CICLOS_APLICAR_SERVICIO,
                    pInsBI.setInt(11, 1);// IND_PRORRATEO,
                    pInsBI.setInt(12, 1);// NUM_UNIDADES, "
                    pInsBI.setInt(13, 0);// + " IND_TIPO_DESCUENTO,
                    pInsBI.setNull(14, java.sql.Types.INTEGER);// NUM_DESCUENTO,
                    pInsBI.executeUpdate();

                } else {
                    if (sServicio.length == 1 && sServicio[0].equals("fijo")) {
                        PreparedStatement pstUPCCA = con
                                .prepareStatement("select cod_servicio,rowid from cc_abonado_servicio where cod_abonado =? and fec_hasta is null");
                        PreparedStatement pstUPCCAb = con.prepareStatement("UPDATE CC_ABONADO_SERVICIO SET FEC_HASTA=? WHERE ROWID =?");
                        pstUPCCA.setInt(1, oFijo.iCodAbonado);
                        ResultSet rsUPCCA = pstUPCCA.executeQuery();
                        while (rsUPCCA.next()) {
                            if (oS.contains(rsUPCCA.getString(1))) {
                                pstUPCCAb.setDate(1, oFijo.FEC_DESDE_SERV);
                                pstUPCCAb.setString(2, rsUPCCA.getString(2));
                                pstUPCCAb.executeUpdate();
                            }

                        }
                        rsUPCCA.close();
                        pstUPCCA.close();
                        pstUPCCAb.close();

                        PreparedStatement pstUPBIA = con
                                .prepareStatement("select cod_servicio,rowid from bi_abonadoservicio where cod_abonado =? and fec_hasta is null");
                        PreparedStatement pstUPBIAb = con.prepareStatement("UPDATE BI_ABONADOSERVICIO SET FEC_HASTA=? WHERE ROWID =?");
                        pstUPBIA.setInt(1, oFijo.iCodAbonado);
                        ResultSet rsUPBIA = pstUPBIA.executeQuery();
                        while (rsUPBIA.next()) {
                            if (oS.contains(rsUPBIA.getString(1))) {
                                pstUPBIAb.setDate(1, oFijo.FEC_DESDE_SERV);
                                pstUPBIAb.setString(2, rsUPBIA.getString(2));
                                pstUPBIAb.executeUpdate();
                            }

                        }
                        rsUPBIA.close();
                        pstUPBIA.close();
                        pstUPBIAb.close();
                    }
                }
            }
        }
    }
}