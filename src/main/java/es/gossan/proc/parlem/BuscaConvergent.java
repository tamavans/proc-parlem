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

public class BuscaConvergent {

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

        BuscaConvergent oFtpCdrs = new BuscaConvergent();
        try {
            oFtpCdrs.getListing();
        } catch (ArrayIndexOutOfBoundsException a) {

            // a.printStackTrace();
        }
    }

    public void getListing() {

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pst = connOra.prepareStatement(
                    "select * from cc_abonados where fec_desde>to_date('20210201','YYYYMMDD') and cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22) and length(txt_terminal)=9 and (txt_terminal like '9%' or txt_terminal like '8%') and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

            PreparedStatement pstCli = connOra.prepareStatement( // cod_cliente in (10166,10133)
                    "select distinct cod_cliente from cc_abonados where   cod_cliente not in (11768) and  cod_paquete not  in (10000,10001,10022,10023,12,10020,22) order by cod_cliente");
            PreparedStatement pstAbosT = connOra.prepareStatement(
                    "select * from cc_abonados where cod_cliente=? and TXT_TERMINAL=? and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

            PreparedStatement pstAbosSer = connOra.prepareStatement(
                    "select cod_servicio from cc_abonado_servicio where cod_abonado=? and cod_servicio!=10028 and fec_hasta is null");

            PreparedStatement pstDWHSubscriptor = connOra.prepareStatement(
                    "select * from dwh_subscription where msisdn=?  and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstDWHSubscriptorAccount = connOra.prepareStatement(
                    "select * from dwh_subscription where ID_ACCOUNT=? and msisdn!=? and id_product in (606,641,605,620,607,640,608,602,577,586,601,639,588,600,578,621,619) and product_name not like '%GRATIS%' and product_name not like '%Ad%' and product_name not like '%GRATUIT%' and init_date is not null and end_date is null and (id_product!='5004' and id_product!='5025' and id_product!='5040')");

            PreparedStatement pstUPD = connOra
                    .prepareStatement("update cc_abonado_servicio set fec_hasta=? where cod_Abonado=? and  cod_servicio=? and fec_hasta is null");
            PreparedStatement pstUPD11 = connOra
                    .prepareStatement("update bi_abonadoservicio set fec_hasta=? where cod_Abonado=? and  cod_servicio=? and fec_hasta is null");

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
                                        String idAccount = rsDWHS.getString("ID_ACCOUNT");
                                        pstDWHSubscriptorAccount.setString(1, idAccount);
                                        pstDWHSubscriptorAccount.setString(2, rsAb.getString("TXT_TERMINAL"));

                                        ResultSet rsT = pstDWHSubscriptorAccount.executeQuery();
                                        int i1 = 0;
                                        while (rsT.next()) {
                                            i1++;
                                            // System.out.println(oRegistro.iCodCliente + " " + rsAb.getString("TXT_TERMINAL") + " "
                                            // + rsT.getString("MSISDN") + " " + idAccount);
                                            if (i1 > 1)
                                                System.out.println(i);

                                            pstAbosT.setInt(1, oRegistro.iCodCliente);
                                            pstAbosT.setString(2, rsT.getString("MSISDN"));
                                            ResultSet rsAT = pstAbosT.executeQuery();
                                            while (rsAT.next()) {
                                                pstAbosSer.setInt(1, rsAT.getInt("cod_abonado"));
                                                ResultSet rsAk = pstAbosSer.executeQuery();
                                                // System.out.println("SSS");
                                                while (rsAk.next()) {

                                                    System.out.println(oRegistro.iCodCliente + " " + rsAb.getString("TXT_TERMINAL") + " "
                                                            + rsT.getString("MSISDN") + " " + idAccount + " " + rsAT.getInt("cod_abonado") + " "
                                                            + oRegistro.FEC_DESDE.toString());
                                                    pstUPD.setDate(1, oRegistro.FEC_DESDE);
                                                    pstUPD.setInt(2, rsAT.getInt("cod_abonado"));
                                                    pstUPD.setInt(3, rsAk.getInt("cod_servicio"));

                                                    int ll = pstUPD.executeUpdate();
                                                    System.out.println(ll);
                                                    pstUPD11.setDate(1, oRegistro.FEC_DESDE);
                                                    pstUPD11.setInt(2, rsAT.getInt("cod_abonado"));
                                                    pstUPD11.setInt(3, rsAk.getInt("cod_servicio"));

                                                    ll = pstUPD11.executeUpdate();
                                                    System.out.println(ll);
                                                }
                                                rsAk.close();

                                            }
                                            rsAT.close();

                                        }
                                        rsT.close();

                                    }
                                    rsDWHS.close();
                                    if (iEncontrado == 0) {
                                    }
                                    // Buscar en

                                }
                                rsAb.close();
                                String sAcount = null;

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

}