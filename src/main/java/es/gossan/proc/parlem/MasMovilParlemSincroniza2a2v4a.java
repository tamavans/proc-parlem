package es.gossan.proc.parlem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.TreeMap;
import java.util.TreeSet;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

//ALTER TABLE BILLING.cc_ABONADOS ADD (IND_PARLEM_NO_TRATAR  NUMBER(2)               DEFAULT 0);
//update cc_abonados set ind_parlem_no_tratar=1 where cod_paqueteservicio  in (10000,10001,10022,10023,12,10020);

/*
1   INSTALADO
10  BLOQUEO LIMITE CONSUMO
2   PORTA EN CURSO
2   PRE-ACTIVADO
3   ACTIVO
39  SUSPENSI¿ PENDIENTE
4   BLOQUEO POR SALDO
50  PENDIENTE BLOQUEO TEMPORAL
6   TERMINADO
7   BLOQUEO TEMPORAL
9   PENDIENTE TERMINACION

*/
public class MasMovilParlemSincroniza2a2v4a {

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
        public String CUSTOMER = null;
        public String ORIGIN_ID = "0";

        @Override
        public String toString() {
            return "Reg " + TXT_TERMINAL + ";" + iCodCliente + ";" + iCodAbonado + ";" + FEC_DESDE + ";" + FEC_INSTALACION + ";" + iCodPaquete + ";"
                    + ID_SUBSCRIPCION + ";" + ID_ACCOUNT + ";" + MSISDN + ";" + ICCID + ";" + ORIGIN_ID + ";" + ID_PRODUCT + ";" + PRODUCT_NAME + ";"
                    + INIT_DATE + ";" + END_DATE + ";" + STATUS_ID + ";" + STATUS_NAME + ";" + bProcesado + ";" + sCruce + ";[" + sServicio + "]";
        }
    }

    public static void main(String[] args) throws InterruptedException {

        MasMovilParlemSincroniza2a2v4a oFtpCdrs = new MasMovilParlemSincroniza2a2v4a();
        try {
            oFtpCdrs.getListing();
        } catch (ArrayIndexOutOfBoundsException a) {
            // oFtpCdrs.getListing(p, null);
            a.printStackTrace();
        }
    }

    public void getListing() {

        try {
            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());

            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";// 1977

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);
            PreparedStatement pstCli = connOra.prepareStatement( // cod_cliente in (10166,10133)
                    "select distinct cod_cliente from cc_abonados where cod_cliente in  (select cod_Abonado from abos) and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) order by cod_cliente");

            PreparedStatement pstDeleAbos = connOra.prepareStatement("delete abos where cod_abonado=?");

            PreparedStatement pst = connOra.prepareStatement(
                    "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null ");

            PreparedStatement pstDWHSubscriptor = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstDWHSubscriptorAccount = connOra.prepareStatement(
                    "select * from dwh_subscription where ID_ACCOUNT=?  and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstDWHSubscriptorBajas = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is not null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstAbo2 = connOra.prepareStatement(
                    "select * from cc_abonados where TXT_TERMINAL=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate)  ");

            PreparedStatement pstDWHAccount = connOra.prepareStatement("select *  from DWH_ACCOUNT where id_account=?");
            PreparedStatement Pr = connOra.prepareStatement("Select * from PR_SERVICIO_PARLEM_DWH");

            PreparedStatement sUpdCC = connOra.prepareStatement(
                    "update bi_abonados a set cod_paqueteservicio = ? where cod_abonado=? and cod_sec = (select max(cod_sec) from bi_abonados b where b.cod_abonado=a.cod_Abonado)");
            PreparedStatement sUpdBI = connOra.prepareStatement(
                    "update cc_abonados a set cod_paquete = ? where cod_abonado=? and cod_sec = (select max(cod_sec) from bi_abonados b where b.cod_abonado=a.cod_Abonado)");

            PreparedStatement pUpdBI = connOra.prepareStatement(
                    "update bi_abonados a set cod_paqueteservicio = ? where cod_abonado=? and cod_sec = (select max(cod_sec) from bi_abonados b where b.cod_abonado=a.cod_Abonado)");
            PreparedStatement pUpdCC = connOra.prepareStatement(
                    "update cc_abonados a set cod_paquete = ? where cod_abonado=? and cod_sec = (select max(cod_sec) from bi_abonados b where b.cod_abonado=a.cod_Abonado)");

            // Para saber el paquete
            PreparedStatement pQ = connOra.prepareStatement("Select *  from mk_paquete_servicio");

            PreparedStatement pInsCC = connOra
                    .prepareStatement(" INSERT INTO CC_ABONADO_SERVICIO (  COD_SEC, COD_ABONADO, COD_SERVICIO,  FEC_DESDE, FEC_HASTA, IMP_PRECIO,  "
                            + " NUM_CICLOS_FACT, NUM_CICLOS_APLICAR, IND_FACTURABLE, " + " COD_EMPRESA, IND_PRORRATEO, NUM_CONTADOR_DESC, "
                            + " NUM_CONTADOR_ORIG, COD_ARTICULOS, NUM_CICLOS_APLICAR_SERVICIO, " + " TXT_CONCEPTO, FEC_BAJA, NUM_UNIDADES, "
                            + " IND_TIPO_DESCUENTO, NUM_DESCUENTO)  "
                            + " VALUES (?,?,?,?,to_date(?,'DD/MM/YYYY HH24:MI:SS'), ?,?,?,?,?, ?,?,?,?,?, ?,to_date(?,'DD/MM/YYYY HH24:MI:SS'),?,?,?)");

            PreparedStatement pInsBI = connOra.prepareStatement(
                    "INSERT INTO BI_ABONADOSERVICIO ( " + " COD_ABONADO, COD_SEC, COD_SERVICIO, " + " FEC_DESDE, FEC_HASTA, NUM_CONTADOR_DESC, "
                            + " NUM_CONTADOR_ORIG, COD_EMPRESA, IMP_SERVICIO, " + " NUM_CICLOS_APLICAR_SERVICIO, IND_PRORRATEO, NUM_UNIDADES, "
                            + " IND_TIPO_DESCUENTO, NUM_DESCUENTO) " + " VALUES (?,?,?,?,to_date(?,'DD/MM/YYYY HH24:MI:SS'), ?,?,?,?,?, ?,?,?,? )");

            PreparedStatement pInsCCSec = connOra
                    .prepareStatement("select max(cod_sec) from CC_ABONADO_SERVICIO where cod_abonado=? and cod_servicio=?");
            PreparedStatement pInsBISec = connOra
                    .prepareStatement("select max(cod_sec) from BI_ABONADOSERVICIO  where cod_abonado=? and cod_servicio=?");

            PreparedStatement pUpdCCfecha = connOra.prepareStatement(
                    "update CC_abonados a set fec_desde = ?,fec_instalacion=fec_desde where cod_abonado=? and cod_sec = (select max(cod_sec) from bi_abonados b where b.cod_abonado=a.cod_Abonado)");
            PreparedStatement pUpdBIfecha = connOra.prepareStatement(
                    "update bi_abonados a set fec_desde = ? where cod_abonado=? and cod_sec = (select max(cod_sec) from bi_abonados b where b.cod_abonado=a.cod_Abonado)");

            TreeSet<String> oErrores = new TreeSet<String>();
            ResultSet rsPr = Pr.executeQuery();
            TreeMap<String, String> oM1 = new TreeMap<String, String>();
            TreeSet<String> oM1ser = new TreeSet<String>();

            while (rsPr.next()) {
                String sPa = rsPr.getString("ID_PAQUETE");
                if (rsPr.wasNull())
                    sPa = "nulo";
                String sIdMovil = rsPr.getString("ID_MOVIL");
                if (rsPr.wasNull())
                    sIdMovil = "nulo";
                oM1ser.add(rsPr.getString("COD_SERVICIO"));
                oM1.put(sPa + ";" + sIdMovil, rsPr.getString("COD_SERVICIO") + ";" + rsPr.getString("COD_SERVICIO_DESCUENTO") + ";"
                        + rsPr.getString("IMP_DESCUENTO") + ";" + rsPr.getString("NUM_MESES_DESCUENTO"));

            }
            rsPr.close();

            // System.out.println(oM1.toString());

            // paquetes
            TreeMap<String, String> mPaq = new TreeMap<String, String>();

            ResultSet rsPaq = pQ.executeQuery();

            while (rsPaq.next()) {
                mPaq.put(rsPaq.getString("COD_SERVICIO"), rsPaq.getString("COD_PAQUETE") + ";" + rsPaq.getString("IMP_PRECIO"));
            }
            rsPaq.close();
            pQ.close();

            ResultSet rs = pstCli.executeQuery();
            // int i = 0;

            while (rs.next()) {
                int iCodCliente = rs.getInt(1);
                pst.setInt(1, rs.getInt(1));
                ResultSet rsAbo = pst.executeQuery();
                TreeMap<String, cRegistro> oAbo = new TreeMap<String, cRegistro>();

                TreeMap<String, String> oMCustomers = new TreeMap<String, String>();
                while (rsAbo.next()) {

                    cRegistro oRegistro = new cRegistro();
                    oRegistro.TXT_TERMINAL = rsAbo.getString("TXT_TERMINAL");
                    oRegistro.FEC_DESDE = rsAbo.getDate("FEC_DESDE");
                    oRegistro.FEC_INSTALACION = rsAbo.getDate("FEC_INSTALACION");
                    oRegistro.iCodAbonado = rsAbo.getInt("COD_ABONADO");
                    oRegistro.iCodPaquete = rsAbo.getInt("COD_PAQUETE");
                    oRegistro.iCodCliente = rs.getInt(1);

                    pstDWHSubscriptor.setString(1, rsAbo.getString("TXT_TERMINAL"));
                    ResultSet rsDWHS = pstDWHSubscriptor.executeQuery();
                    // System.out.println("red" + rsAbo.getString("TXT_TERMINAL"));

                    int iEncontrado = 0;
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
                        oRegistro.ORIGIN_ID = rsDWHS.getString("ID_ORIGIN");

                        pstDWHAccount.setString(1, oRegistro.ID_ACCOUNT);

                        ResultSet rsACCOUNT = pstDWHAccount.executeQuery();
                        if (rsACCOUNT.next()) {
                            oRegistro.CUSTOMER = rsACCOUNT.getString("ID_CUSTOMER");
                            oMCustomers.put(oRegistro.ID_ACCOUNT, oRegistro.CUSTOMER);
                        }
                        rsACCOUNT.close();
                    }
                    rsDWHS.close();
                    if (iEncontrado == 0) {
                        pstDWHSubscriptorBajas.setString(1, rsAbo.getString("TXT_TERMINAL"));
                        ResultSet rsDWHSB = pstDWHSubscriptorBajas.executeQuery();
                        int bajas = 0;
                        while (rsDWHSB.next()) {
                            // bajas++;
                            if (bajas == 0) {
                                DateTime fDesde = new DateTime(2020, 11, 01, 0, 0, 0);

                                DateTimeFormatter formatter = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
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
                                    oRegistro.ORIGIN_ID = rsDWHSB.getString("ID_ORIGIN");
                                    // System.out.println("Bajas2 " + oRegistro.toString());
                                }
                            } else {
                                DateTime fDesde = new DateTime(2020, 11, 01, 0, 0, 0);

                                DateTimeFormatter formatter = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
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

                    // System.out.println("BB " + oRegistro.toString());
                    oAbo.put(rsAbo.getString("TXT_TERMINAL"), oRegistro);
                }
                rsAbo.close();
                // posibles errores
                // hay mas de un account

                String sAcount = null;

                if (oAbo.size() == 0) {
                    pstDeleAbos.setInt(1, iCodCliente);
                    pstDeleAbos.executeUpdate();
                }
                String sAnt = "";
                for (String treeKey : oAbo.keySet()) {
                    // System.out.println(treeKey + " " + oAbo.get(treeKey).toString());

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

                // Solo hay un account
                // VAmos a buscar por el account y mirar si estan todas
                // System.out.println("sAnt " + sAnt);
                boolean bError = false;
                for (String sKey : oMCustomers.keySet()) {
                    // System.out.println(sKey);
                    pstDWHSubscriptorAccount.setString(1, sKey);
                    ResultSet rsAccount = pstDWHSubscriptorAccount.executeQuery();

                    while (rsAccount.next()) {
                        String sMSISDN = rsAccount.getString("MSISDN");
                        if (oAbo.get(sMSISDN) == null && rsAccount.getInt("STATUS_ID") == 3) {
                            bError = true;
                            System.out.print("error " + sMSISDN + ";" + sAnt + ";" + rs.getInt(1) + "; " + iCodCliente + " ");
                            pstAbo2.setString(1, sMSISDN);
                            ResultSet rsAbo2 = pstAbo2.executeQuery();
                            while (rsAbo2.next()) {
                                System.out.print(";" + rsAbo2.getInt("COD_CLIENTE"));
                            }
                            rsAbo2.close();
                            System.out.println("");
                        }
                    }
                    rsAccount.close();
                }

                if (!bError) {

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
                                                        || oAbo.get(posibles).ID_PRODUCT.equals("5033")
                                                        || oAbo.get(posibles).ID_PRODUCT.equals("5034")
                                                        || oAbo.get(posibles).ID_PRODUCT.equals("5035")
                                                        || oAbo.get(posibles).ID_PRODUCT.equals("5057"))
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
                                    if (oAbo.get(treeKey).ID_ACCOUNT == null && oAbo.get(treeKey2).ID_ACCOUNT != null
                                            && (oAbo.get(treeKey).iCodPaquete == 10079) && (treeKey2.startsWith("6") || treeKey2.startsWith("7"))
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

                    for (String treeKey : getKey(oAbo, "fijo")) { // Segunda vuelta para intentar casar los fijos con moviles por medio de pr
                        // System.out.println(treeKey + " " + oAbo.get(treeKey).ID_ACCOUNT + " " + oAbo.get(treeKey).MSISDN);

                        // cRegistro oR = oAbo.get(treeKey);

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

                                        // System.out.println("AA1 " + oAbo.get(treeKey).toString() + " " + oAbo.get(treeKey2).toString());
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
                                // sSystem.out.println("BB1 " + oFijo.toString());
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
                    // LOG
                    for (String treeKey : getKey(oAbo, "fijo")) {
                        cRegistro oFijo = oAbo.get(treeKey);
                        if (oFijo.sServicio == null) {
                            if (oFijo.sCruce != null) {
                                oErrores.add(oFijo.ID_PRODUCT + ";" + oAbo.get(oFijo.sCruce).ID_PRODUCT);
                            } else {
                                oErrores.add(oFijo.ID_PRODUCT + ";");
                            }
                            if (oFijo.sCruce == null && !(oFijo.iCodPaquete == 10010 || oFijo.iCodPaquete == 10012 || oFijo.iCodPaquete == 10021
                                    || oFijo.iCodPaquete == 32 || oFijo.iCodPaquete == 10011)) {
                                pstDWHSubscriptorBajas.setString(1, treeKey);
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
                                // System.out.println("LOG1 " + oAbo.get(treeKey).toString());
                                iBaja = 6;
                            }
                            if (iBaja == 0 && oAbo.get(treeKey).ID_ACCOUNT == null) {
                                System.out.println("LOG2 " + oAbo.get(treeKey).toString() + " " + iBaja);
                            }
                        }
                        // System.out.println("LOGM " + oAbo.get(treeKey).toString());
                    }
                    for (String treeKey : oAbo.keySet()) {
                        cRegistro oFijo = oAbo.get(treeKey);

                        if (oFijo.sServicio != null) {
                            String[] sServicio = oFijo.sServicio.split(";");

                            if (sServicio != null && sServicio.length > 1) {
                                if (treeKey.equals("607436592"))
                                    System.out.println("OP2 " + oFijo.toString() + " " + oFijo.iCodAbonado);
                                String sPaq = mPaq.get(sServicio[0]);
                                String[] sPaq1 = sPaq.split(";");
                                // Updateamos bi y CC abonados
                                // System.out.println("aaaa " + sPaq1[0]);
                                pUpdCC.setString(1, sPaq1[0]);
                                pUpdCC.setInt(2, oFijo.iCodAbonado);
                                pUpdCC.executeUpdate();

                                pUpdBI.setString(1, sPaq1[0]);
                                pUpdBI.setInt(2, oFijo.iCodAbonado);
                                pUpdBI.executeUpdate();
                                DateTime fDesde = new DateTime(2020, 11, 01, 0, 0, 0);
                                DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

                                DateTime fInitDate = null;
                                if (oFijo.INIT_DATE != null)
                                    fInitDate = fmt.parseDateTime(oFijo.INIT_DATE);

                                if (fInitDate != null && fInitDate.getMillis() > fDesde.getMillis() && !oFijo.ORIGIN_ID.equals("4")) {
                                    pUpdCCfecha.setDate(1, new Date(fInitDate.getMillis()));
                                    pUpdCCfecha.setInt(2, oFijo.iCodAbonado);
                                    pUpdCCfecha.executeUpdate();

                                    pUpdBIfecha.setDate(1, new Date(fInitDate.getMillis()));
                                    pUpdBIfecha.setInt(2, oFijo.iCodAbonado);
                                    pUpdBIfecha.executeUpdate();
                                    oFijo.FEC_DESDE = new Date(fInitDate.getMillis());
                                    oFijo.FEC_INSTALACION = new Date(fInitDate.getMillis());
                                }
                                // Insertamos en abonado-servicio
                                // CC

                                PreparedStatement pInsCCupd = connOra.prepareStatement("delete CC_ABONADO_SERVICIO where cod_abonado = ?");
                                PreparedStatement pInsBIupd = connOra.prepareStatement("delete BI_ABONADOSERVICIO  where cod_abonado = ?");

                                pInsCCupd.setInt(1, oFijo.iCodAbonado);
                                pInsCCupd.executeUpdate();
                                pInsCCupd.close();

                                pInsBIupd.setInt(1, oFijo.iCodAbonado);
                                pInsBIupd.executeUpdate();
                                pInsBIupd.close();

                                pInsCCSec.setInt(1, oFijo.iCodAbonado);
                                pInsCCSec.setInt(2, new Integer(sServicio[0]).intValue());
                                ResultSet rsCodSec = pInsCCSec.executeQuery();
                                int iCodSecCC = 1;
                                while (rsCodSec.next()) {
                                    iCodSecCC = rsCodSec.getInt(1) + 1;
                                }
                                rsCodSec.close();
                                // if (treeKey.equals("640164528"))
                                // System.out.println(iCodSecCC + " " + oFijo.iCodAbonado + " " + new Integer(sServicio[0]).intValue());
                                pInsCC.setInt(1, iCodSecCC);// COD_SEC
                                pInsCC.setInt(2, oFijo.iCodAbonado);// COD_ABONADO
                                pInsCC.setString(3, sServicio[0]);// COD_SERVICIO

                                pInsCC.setDate(4, oFijo.FEC_DESDE);// FEC_DESDE,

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
                                if (oFijo.END_DATE == null) {
                                    pInsCC.setNull(17, java.sql.Types.DATE);// FEC_BAJA,
                                    pInsCC.setNull(5, java.sql.Types.DATE);// FEC_HASTA,
                                } else {
                                    pInsCC.setString(17, oFijo.END_DATE);// FEC_BAJA,
                                    pInsCC.setString(5, oFijo.END_DATE);// FEC_HASTA,
                                }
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

                                // System.out.println(iCodSecBI + " BI " + oFijo.iCodAbonado + " " + new Integer(sServicio[0]).intValue() + " " + oD);

                                pInsBI.setInt(1, oFijo.iCodAbonado);// COD_ABONADO
                                pInsBI.setInt(2, iCodSecBI);// COD_SEC
                                pInsBI.setString(3, sServicio[0]);// COD_SERVICIO
                                pInsBI.setDate(4, oFijo.FEC_DESDE);// FEC_DESDE,
                                if (oFijo.END_DATE == null)
                                    pInsBI.setNull(5, java.sql.Types.DATE);// FEC_HASTA,
                                else
                                    pInsBI.setString(5, oFijo.END_DATE);// FEC_HASTA,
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

                                if (!sServicio[1].equals("null")) // Hay codigo servicio descuento
                                {

                                    DateTime oFecha = new DateTime();
                                    DateTime oFecDesde = null;
                                    // System.out.println(oFijo.FEC_INSTALACION.toString());
                                    // || oFijo.FEC_DESDE.getTime() > oFijo.FEC_INSTALACION.getTime()
                                    if (oFijo.FEC_INSTALACION == null)
                                        oFecDesde = new DateTime(oFijo.FEC_DESDE.getTime());
                                    else
                                        oFecDesde = new DateTime(oFijo.FEC_INSTALACION.getTime());
                                    // System.out.println(oFecDesde.toString());

                                    DateTime oFecHasta = oFecDesde.plusMonths(new Integer(sServicio[3]).intValue());
                                    // DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
                                    // int m = Months.monthsBetween(oFecDesde, oFecha).getMonths();
                                    // int iMes = new Integer(sServicio[3]).intValue();
                                    // System.out.println(oFecDesde.toString() + " " + oFecHasta.toString());
                                    {
                                        // Insertamos en abonado-servicio
                                        // CC
                                        pInsCCSec.setInt(1, oFijo.iCodAbonado);
                                        pInsCCSec.setInt(2, new Integer(sServicio[0]));
                                        ResultSet rsCodSecCC = pInsCCSec.executeQuery();
                                        int iCodSecCC2 = 1;
                                        while (rsCodSecCC.next()) {
                                            iCodSecCC2 = rsCodSecCC.getInt(1) + 1;
                                        }
                                        rsCodSecCC.close();

                                        pInsCC.setInt(1, iCodSecCC2);// COD_SEC
                                        pInsCC.setInt(2, oFijo.iCodAbonado);// COD_ABONADO
                                        pInsCC.setString(3, sServicio[1]);// COD_SERVICIO

                                        pInsCC.setDate(4, new Date(oFecDesde.getMillis()));// FEC_DESDE,
                                        if (oFijo.END_DATE == null)
                                            pInsCC.setString(5, oFecHasta.toString(fmt));// FEC_HASTA,
                                        else
                                            pInsCC.setString(5, oFijo.END_DATE);// FEC_HASTA,

                                        pInsCC.setString(5, oFecHasta.toString(fmt));// FEC_HASTA,
                                        Double oD2 = new Double(sServicio[2]);
                                        pInsCC.setDouble(6, oD2.doubleValue());// IMP_PRECIO,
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

                                        pInsCC.setString(17, oFecHasta.toString(fmt));// FEC_BAJA,
                                        pInsCC.setInt(18, 1);// NUM_UNIDADES, "
                                        pInsCC.setInt(19, 0);// IND_TIPO_DESCUENTO,
                                        pInsCC.setNull(20, java.sql.Types.INTEGER);// NUM_DESCUENTO)
                                        pInsCC.executeUpdate();

                                        pInsBISec.setInt(1, oFijo.iCodAbonado);
                                        pInsBISec.setInt(2, new Integer(sServicio[0]));
                                        ResultSet rsCodSec2 = pInsBISec.executeQuery();
                                        int iCodS = 1;
                                        while (rsCodSec2.next()) {
                                            iCodS = rsCodSec2.getInt(1) + 1;
                                        }
                                        rsCodSec2.close();

                                        pInsBI.setInt(1, oFijo.iCodAbonado);// COD_ABONADO
                                        pInsBI.setInt(2, iCodS);// COD_SEC
                                        pInsBI.setString(3, sServicio[1]);// COD_SERVICIO
                                        pInsBI.setDate(4, new Date(oFecDesde.getMillis()));// FEC_DESDE,
                                        if (oFijo.END_DATE == null)
                                            pInsBI.setString(5, oFecHasta.toString(fmt));// FEC_HASTA,
                                        else
                                            pInsBI.setString(5, oFijo.END_DATE);// FEC_HASTA,

                                        pInsBI.setInt(6, 1);// NUM_CONTADOR_DESC,
                                        pInsBI.setInt(7, 1);// NUM_CONTADOR_ORIG,
                                        pInsBI.setNull(8, java.sql.Types.VARCHAR);// COD_EMPRESA,
                                        pInsBI.setDouble(9, oD2.doubleValue());// IMP_SERVICIO, " + "
                                        pInsBI.setString(10, sServicio[3]);// ;NUM_CICLOS_APLICAR_SERVICIO,
                                        pInsBI.setInt(11, 1);// IND_PRORRATEO,
                                        pInsBI.setInt(12, 1);// NUM_UNIDADES, "
                                        pInsBI.setInt(13, 0);// + " IND_TIPO_DESCUENTO,
                                        pInsBI.setNull(14, java.sql.Types.INTEGER);// NUM_DESCUENTO,
                                        pInsBI.executeUpdate();
                                    }
                                }
                                pstDeleAbos.setInt(1, oFijo.iCodCliente);
                                pstDeleAbos.executeUpdate();
                            } else {
                                if (sServicio.length == 1 && sServicio[0].equals("fijo")) {
                                    // System.out.println("update convergente");
                                    pUpdCC.setString(1, "1000");
                                    pUpdCC.setInt(2, oFijo.iCodAbonado);
                                    pUpdCC.executeUpdate();

                                    pUpdBI.setString(1, "1000");
                                    pUpdBI.setInt(2, oFijo.iCodAbonado);
                                    pUpdBI.executeUpdate();
                                }
                            }
                        }
                    }
                }
            }

            System.out.println(oErrores.toString());

            rs.close();
            pst.close();
        } catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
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

}
