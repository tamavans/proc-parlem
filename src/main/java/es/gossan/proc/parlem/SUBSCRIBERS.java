package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class SUBSCRIBERS {

    private static final String PATTERN_LOG_DATE = "yyyy-MM-dd HH:mm:ss";
    private static final String PATTERN_LOG_FILE_YYYY_MM_DD = "yyyy-MM-dd";
    private static final String LF = "\n";

    // Estos abonados no se tocan
    private TreeSet<Integer> abonadosBloqueados = new TreeSet<>();
    private boolean simulacion;

    public class cRegistro {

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
        public PrServicioParlemDWH sServicio = null;
        public String END_DATE = null;
        public Date FEC_DESDE_SERV = null;
        public String CUSTOMER = null;
        public boolean fijo = false;

        @Override
        public String toString() {
            return "Reg " + TXT_TERMINAL + ";" + iCodCliente + ";" + FEC_DESDE + ";" + FEC_INSTALACION + ";" + iCodPaquete + ";" + ID_SUBSCRIPCION
                    + ";" + ID_ACCOUNT + ";" + MSISDN + ";" + ICCID + ";[" + ID_PRODUCT + "];" + PRODUCT_NAME + ";" + INIT_DATE + ";" + END_DATE + ";"
                    + STATUS_ID + ";" + STATUS_NAME + ";" + FEC_DESDE_SERV + ";" + bProcesado + ";" + sCruce + ";[" + sServicio + "]";

        }

    }

    private class PrServicioParlemDWH {
        private Long idPaquete;
        private Long idMovil;
        private Long codServicio;
        private Long codServicioDescuento;
        private Double impDescuento;
        private Integer numMesesDescuento;
        private List<Long> serviciosEvitar;

        public Long getIdPaquete() {
            return idPaquete;
        }

        public void setIdPaquete(Long idPaquete) {
            this.idPaquete = idPaquete;
        }

        public Long getIdMovil() {
            return idMovil;
        }

        public void setIdMovil(Long idMovil) {
            this.idMovil = idMovil;
        }

        public Long getCodServicio() {
            return codServicio;
        }

        public void setCodServicio(Long codServicio) {
            this.codServicio = codServicio;
        }

        public Long getCodServicioDescuento() {
            return codServicioDescuento;
        }

        public void setCodServicioDescuento(Long codServicioDescuento) {
            this.codServicioDescuento = codServicioDescuento;
        }

        public Double getImpDescuento() {
            return impDescuento;
        }

        public void setImpDescuento(Double impDescuento) {
            this.impDescuento = impDescuento;
        }

        public Integer getNumMesesDescuento() {
            return numMesesDescuento;
        }

        public void setNumMesesDescuento(Integer numMesesDescuento) {
            this.numMesesDescuento = numMesesDescuento;
        }

        public List<Long> getServiciosEvitar() {
            return serviciosEvitar;
        }

        public void setServiciosEvitar(List<Long> serviciosEvitar) {
            this.serviciosEvitar = serviciosEvitar;
        }

        /**
         * @param txtServiciosEvitar
         *            Lista de servicios separados por punto y coma (;)
         */
        public void setTxtServiciosEvitar(String txtServiciosEvitar) {
            this.serviciosEvitar = new ArrayList<>();

            if (txtServiciosEvitar != null) {
                for (String item : StringUtils.split(txtServiciosEvitar, ';')) {
                    this.serviciosEvitar.add(Long.parseLong(item));
                }
            }
        }

        @Override
        public String toString() {
            StringBuilder txt = new StringBuilder();

            txt.append(idPaquete);
            txt.append(";");
            txt.append(idMovil);
            txt.append(";");
            txt.append(codServicio);
            txt.append(";");
            txt.append(codServicioDescuento);
            txt.append(";");
            txt.append(impDescuento);
            txt.append(";");
            txt.append(numMesesDescuento);
            txt.append(";");
            txt.append(serviciosEvitar);

            return txt.toString();
        }
    }

    public static void main(String[] args) throws InterruptedException {

        SUBSCRIBERS oFtpCdrs = new SUBSCRIBERS();
        try {
            oFtpCdrs.getListing(args);
        } catch (ArrayIndexOutOfBoundsException a) {
            // oFtpCdrs.getListing(p, null);

            // a.printStackTrace();
        }
    }

    TreeSet<String> oErrores = new TreeSet<String>();
    DateTime dtDesde = null;

    public void getListing(String[] args) {
        // TODO Auto-generated method stub

        String sss = "";
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:PARLEM/PARLEM@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            try {
                if (args[2] != null) {
                    connOra.setAutoCommit(false);
                    simulacion = true;
                }
            } catch (ArrayIndexOutOfBoundsException ppp) {
                connOra.setAutoCommit(true);
            }

            cargarAbonadosBloqueados(connOra);

            PreparedStatement pstmtIns = connOra.prepareStatement(
                    "INSERT INTO DWH_SUBS_jara (   ID_SUBSCRIPCION, ID_RATOR_SUBSCRIPTION, ID_ACCOUNT,    ICCID, ID_PRODUCT, PRODUCT_NAME,    MSISDN, DONOR_OPERATOR, ID_ORIGIN,    ORIGIN_NAME, INSTALL_DATE, INIT_DATE,    END_DATE, STATUS_ID, STATUS_NAME, USER_ID_CUSTOMER, LEAVING_REASON, FECHA_MODIFICACION) VALUES ( ?, ?, ?, ?, ?,   ?, ?, ?, ?, ?,   ?, ?, ?, ?, ?,   ?, ?,? )");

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

            PreparedStatement pInsBIAbo = connOra.prepareStatement("INSERT INTO BI_ABONADOS (COD_ABONADO, COD_SEC, COD_CLIENTE, "
                    + "   FEC_DESDE, FEC_HASTA, TXT_TERMINAL,    COD_PATRONTASABLE, COD_PAQUETESERVICIO, COD_AGRUPACIONDESCUENTOS, "
                    + "   NUM_FACTINTERNO, COD_EMPRESA, IND_ACTUACION,    COD_PATRONTASABLE_DESCUENTO, COD_CICLO, COD_PERIODO_FACTURADO, "
                    + "   COD_PREPAGO, NUM_MINUTOSLIBRES, COD_CTAFACTURABLE,   IND_ACTUACION_OLD, COD_MASMOVIL) SELECT "
                    + "   COD_ABONADO, COD_SEC+1, COD_CLIENTE,    ?, NULL, TXT_TERMINAL, "
                    + "   COD_PATRONTASABLE, ?, COD_AGRUPACIONDESCUENTOS,    NUM_FACTINTERNO, COD_EMPRESA, IND_ACTUACION, "
                    + "   COD_PATRONTASABLE_DESCUENTO, COD_CICLO, COD_PERIODO_FACTURADO, " + "   COD_PREPAGO, NUM_MINUTOSLIBRES, COD_CTAFACTURABLE, "
                    + "   IND_ACTUACION_OLD, COD_MASMOVIL FROM BI_ABONADOS b WHERE COD_ABONADO=? AND COD_SEC  = (SELECT MAX(COD_SEC) FROM BI_ABONADOS c WHERE c.COD_ABONADO=b.cod_abonado)");

            PreparedStatement pInsCCAbo = connOra.prepareStatement("INSERT INTO CC_ABONADOS (   COD_ABONADO, COD_SEC, COD_CLIENTE, "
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

            //
            PreparedStatement pstInsH = connOra.prepareStatement(
                    "insert into DWH_SUBS_JARA_HIST (ID_SUBSCRIPCION, ID_RATOR_SUBSCRIPTION,ID_ACCOUNT,ICCID,ID_PRODUCT,PRODUCT_NAME,MSISDN ,DONOR_OPERATOR, ID_ORIGIN, ORIGIN_NAME, INSTALL_DATE, INIT_DATE,FECHA_CAMBIO ,STATUS_ID,STATUS_NAME,USER_ID_CUSTOMER,LEAVING_REASON) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");

            PreparedStatement pstmtSelct = connOra.prepareStatement("SELECT * FROM DWH_SUBS_jara where MSISDN=?");
            PreparedStatement pstmtdel = connOra.prepareStatement("delete  DWH_SUBS_jara where MSISDN=?");

            PreparedStatement Pr = connOra.prepareStatement("Select * from PR_SERVICIO_PARLEM_DWH");

            ResultSet rsPr = Pr.executeQuery();
            TreeMap<String, PrServicioParlemDWH> oM1 = new TreeMap<>();
            oErrores = new TreeSet<String>();

            while (rsPr.next()) {
                PrServicioParlemDWH prServicioParlemDWH = new PrServicioParlemDWH();

                prServicioParlemDWH.setIdPaquete(rsPr.getLong("ID_PAQUETE"));
                if (rsPr.wasNull()) {
                    prServicioParlemDWH.setIdPaquete(null);
                }

                prServicioParlemDWH.setIdMovil(rsPr.getLong("ID_MOVIL"));
                if (rsPr.wasNull()) {
                    prServicioParlemDWH.setIdMovil(null);
                }

                prServicioParlemDWH.setCodServicio(rsPr.getLong("COD_SERVICIO"));

                prServicioParlemDWH.setCodServicioDescuento(rsPr.getLong("COD_SERVICIO_DESCUENTO"));
                if (rsPr.wasNull()) {
                    prServicioParlemDWH.setCodServicioDescuento(null);
                }

                prServicioParlemDWH.setImpDescuento(rsPr.getDouble("IMP_DESCUENTO"));
                prServicioParlemDWH.setNumMesesDescuento(rsPr.getInt("NUM_MESES_DESCUENTO"));
                prServicioParlemDWH.setTxtServiciosEvitar(rsPr.getString("SERVICIO_EVITAR"));

                StringBuilder key = new StringBuilder();
                key.append(prServicioParlemDWH.getIdPaquete() == null ? "nulo" : prServicioParlemDWH.getIdPaquete());
                key.append(";");
                key.append(prServicioParlemDWH.getIdMovil() == null ? "nulo" : prServicioParlemDWH.getIdMovil());

                oM1.put(key.toString(), prServicioParlemDWH);
            }
            rsPr.close();

            TreeSet<String> oS = new TreeSet<String>();
            TreeSet<String> oAccount = new TreeSet<String>();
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

            // SshParameters params = new SshParameters("62.175.230.3","gossan","54gossan45");
            // SshParameters params = new SshParameters("127.0.0.1","agossan","agossan2012");

            {

                File out = new File(args[0]);

                {
                    // PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_SUBS_jara");
                    // oPrep.executeUpdate();
                    // oPrep.close();

                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                    BufferedReader brStdIn = new BufferedReader(isrStdIn);

                    DateTimeFormatter fmt = DateTimeFormat.forPattern("yyyyMMdd");
                    DateTimeFormatter fmtR = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

                    dtDesde = fmt.parseDateTime(args[1]);

                    String s;
                    while ((s = brStdIn.readLine()) != null) {
                        String[] oZalma = null;
                        oZalma = s.split("\\|");

                        if (!(oZalma[11] != null && oZalma[11].length() == 19)) // No tiene fecha inicio
                            continue;
                        if ((oZalma[12] != null && oZalma[12].length() == 19)) // tiene fecha fin
                            continue;

                        if (oZalma[4].equals("5004") || oZalma[4].equals("5040") || oZalma[4].equals("5025"))
                            continue;
                        // DateTime dtDesdeR = fmtR.parseDateTime(oZalma[11]);
                        DateTime dtDesdeR = dtDesde; // igualo a la fecha de parametro, para que el cambio sea esa fecha
                        // if (!s.contains("12046465"))
                        // continue;
                        // System.out.println(s + " " + dtDesde.getMillis() + " " + dtDesdeR.getMillis() + " " + dtDesde + " " + dtDesdeR);

                        // if (dtDesde.getMillis() < dtDesdeR.getMillis() )
                        { // parlem que pasa si el cambio no refleja la fecha

                            // System.out.println(dtDesde.toString() + " " + dtDesdeR.toString());
                            pstmtSelct.setString(1, oZalma[6]);
                            // System.out.println(s);
                            ResultSet rs = pstmtSelct.executeQuery();

                            if (rs.next()) {
                                // Comparo

                                if (!rs.getString("ID_ACCOUNT").equals(oZalma[2]) || !rs.getString("ID_PRODUCT").equals(oZalma[4])) {
                                    // updateo
                                    // inserto operativa
                                    if (!oZalma[4].equals("5034") && !oZalma[4].equals("5035") && !oZalma[4].equals("5031")
                                            && !oZalma[4].equals("5032") && !oZalma[4].equals("5033") && !oZalma[4].equals("5057")
                                            && !oZalma[4].equals("5058") && !oZalma[4].equals("5059") && !oZalma[4].equals("5060")
                                            && !oZalma[4].equals("5061") && !oZalma[4].equals("5062") && !oZalma[4].equals("5067")
                                            && !oZalma[4].equals("5069") && !oZalma[4].equals("5071") && !oZalma[4].equals("5072")
                                            && !oZalma[4].equals("5068") && !oZalma[4].equals("5035") && !oZalma[4].equals("5073")
                                            && !oZalma[4].equals("5070") && !oZalma[4].equals("5082") && !oZalma[4].equals("5083")
                                            && !oZalma[4].equals("5062"))
                                        oAccount.add(oZalma[2]);
                                    else
                                        oAccount.add(oZalma[2] + ";" + rs.getString("MSISDN"));

                                    try {
                                        // Genera historico
                                        pstInsH.setInt(1, rs.getInt("ID_SUBSCRIPCION"));
                                        pstInsH.setInt(2, rs.getInt("ID_RATOR_SUBSCRIPTION"));
                                        pstInsH.setInt(3, rs.getInt("ID_ACCOUNT"));
                                        pstInsH.setString(4, rs.getString("ICCID"));
                                        pstInsH.setInt(5, rs.getInt("ID_PRODUCT"));
                                        pstInsH.setString(6, rs.getString("PRODUCT_NAME"));
                                        pstInsH.setString(7, rs.getString("MSISDN"));
                                        pstInsH.setString(8, rs.getString("DONOR_OPERATOR"));
                                        pstInsH.setInt(9, rs.getInt("ID_ORIGIN"));
                                        pstInsH.setString(10, rs.getString("ORIGIN_NAME"));
                                        pstInsH.setDate(11, rs.getDate("INSTALL_DATE"));
                                        pstInsH.setDate(12, rs.getDate("INIT_DATE"));
                                        pstInsH.setDate(13, new Date(dtDesdeR.getMillis()));
                                        pstInsH.setInt(14, rs.getInt("STATUS_ID"));
                                        pstInsH.setString(15, rs.getString("STATUS_NAME"));
                                        pstInsH.setString(16, rs.getString("USER_ID_CUSTOMER"));
                                        pstInsH.setString(17, rs.getString("LEAVING_REASON"));
                                        pstInsH.executeUpdate();
                                    } catch (SQLException a) {
                                        if (a.getErrorCode() == 1) {
                                            pstInsH.setInt(1, rs.getInt("ID_SUBSCRIPCION"));
                                            pstInsH.setInt(2, rs.getInt("ID_RATOR_SUBSCRIPTION"));
                                            pstInsH.setInt(3, rs.getInt("ID_ACCOUNT"));
                                            pstInsH.setString(4, rs.getString("ICCID"));
                                            pstInsH.setInt(5, rs.getInt("ID_PRODUCT"));
                                            pstInsH.setString(6, rs.getString("PRODUCT_NAME"));
                                            pstInsH.setString(7, rs.getString("MSISDN"));
                                            pstInsH.setString(8, rs.getString("DONOR_OPERATOR"));
                                            pstInsH.setInt(9, rs.getInt("ID_ORIGIN"));
                                            pstInsH.setString(10, rs.getString("ORIGIN_NAME"));
                                            pstInsH.setDate(11, rs.getDate("INSTALL_DATE"));
                                            pstInsH.setDate(12, rs.getDate("INIT_DATE"));
                                            pstInsH.setDate(13, new Date(dtDesdeR.getMillis()));
                                            pstInsH.setInt(14, rs.getInt("STATUS_ID"));
                                            pstInsH.setString(15, rs.getString("STATUS_NAME"));
                                            pstInsH.setString(16, rs.getString("USER_ID_CUSTOMER"));
                                            pstInsH.setString(17, rs.getString("LEAVING_REASON"));
                                            pstInsH.executeUpdate();
                                        }
                                    }
                                    pstmtdel.setString(1, oZalma[6]);
                                    pstmtdel.executeUpdate();

                                    if (oZalma[1].equals(""))
                                        oZalma[1] = "0";
                                    pstmtIns.setInt(1, new Integer(oZalma[0]).intValue());
                                    pstmtIns.setInt(2, new Integer(oZalma[1]).intValue());
                                    pstmtIns.setInt(3, new Integer(oZalma[2]).intValue());
                                    pstmtIns.setString(4, oZalma[3]);
                                    pstmtIns.setInt(5, new Integer(oZalma[4]).intValue());
                                    pstmtIns.setString(6, oZalma[5]);
                                    pstmtIns.setString(7, oZalma[6]);
                                    pstmtIns.setString(8, oZalma[7]);
                                    pstmtIns.setInt(9, new Integer(oZalma[8]).intValue());
                                    pstmtIns.setString(10, oZalma[9]);

                                    // System.out.println(oZalma[10]);
                                    DateTime dt = fmtR.parseDateTime(oZalma[10]);

                                    pstmtIns.setDate(11, new Date(dt.getMillis()));

                                    if (oZalma[11] != null && oZalma[11].length() == 19)
                                        pstmtIns.setDate(12, new Date(fmtR.parseDateTime(oZalma[11]).getMillis()));
                                    else
                                        pstmtIns.setNull(12, java.sql.Types.DATE);

                                    if (oZalma[12] != null && oZalma[12].length() == 19)
                                        pstmtIns.setDate(13, new Date(fmtR.parseDateTime(oZalma[12]).getMillis()));
                                    else
                                        pstmtIns.setNull(13, java.sql.Types.DATE);

                                    pstmtIns.setInt(14, new Integer(oZalma[13]).intValue());
                                    pstmtIns.setString(15, oZalma[14]);
                                    pstmtIns.setString(16, oZalma[15]);
                                    pstmtIns.setString(17, oZalma[16]);
                                    pstmtIns.setDate(18, new Date(dtDesde.getMillis()));

                                    sss = s;
                                    pstmtIns.executeUpdate();

                                }

                            } else {
                                if (oZalma[1].equals(""))
                                    oZalma[1] = "0";
                                if (!oZalma[4].equals("5034") && !oZalma[4].equals("5035") && !oZalma[4].equals("5031") && !oZalma[4].equals("5032")
                                        && !oZalma[4].equals("5033") && !oZalma[4].equals("5057") && !oZalma[4].equals("5058")
                                        && !oZalma[4].equals("5059") && !oZalma[4].equals("5060") && !oZalma[4].equals("5061")
                                        && !oZalma[4].equals("5062") && !oZalma[4].equals("5067") && !oZalma[4].equals("5069")
                                        && !oZalma[4].equals("5071") && !oZalma[4].equals("5072") && !oZalma[4].equals("5068")
                                        && !oZalma[4].equals("5035") && !oZalma[4].equals("5073") && !oZalma[4].equals("5070")
                                        && !oZalma[4].equals("5082") && !oZalma[4].equals("5083") && !oZalma[4].equals("5062"))
                                    oAccount.add(oZalma[2]);
                                else
                                    oAccount.add(oZalma[2] + ";" + oZalma[6]);

                                pstmtIns.setInt(1, new Integer(oZalma[0]).intValue());
                                pstmtIns.setInt(2, new Integer(oZalma[1]).intValue());
                                pstmtIns.setInt(3, new Integer(oZalma[2]).intValue());
                                pstmtIns.setString(4, oZalma[3]);
                                pstmtIns.setInt(5, new Integer(oZalma[4]).intValue());
                                pstmtIns.setString(6, oZalma[5]);
                                pstmtIns.setString(7, oZalma[6]);
                                pstmtIns.setString(8, oZalma[7]);
                                pstmtIns.setInt(9, new Integer(oZalma[8]).intValue());
                                pstmtIns.setString(10, oZalma[9]);

                                // System.out.println(oZalma[10]);
                                DateTime dt = fmtR.parseDateTime(oZalma[10]);

                                pstmtIns.setDate(11, new Date(dt.getMillis()));

                                if (oZalma[11] != null && oZalma[11].length() == 19)
                                    pstmtIns.setDate(12, new Date(fmtR.parseDateTime(oZalma[11]).getMillis()));
                                else
                                    pstmtIns.setNull(12, java.sql.Types.DATE);

                                if (oZalma[12] != null && oZalma[12].length() == 19)
                                    pstmtIns.setDate(13, new Date(fmtR.parseDateTime(oZalma[12]).getMillis()));
                                else
                                    pstmtIns.setNull(13, java.sql.Types.DATE);

                                pstmtIns.setInt(14, new Integer(oZalma[13]).intValue());
                                pstmtIns.setString(15, oZalma[14]);
                                pstmtIns.setString(16, oZalma[15]);
                                pstmtIns.setString(17, oZalma[16]);
                                pstmtIns.setDate(18, new Date(dtDesde.getMillis()));

                                sss = s;
                                pstmtIns.executeUpdate();
                                System.out.println("No esta, lo creo");
                            }
                            rs.close();

                        }
                        // }
                        // rs.close();

                    }
                    for (String treeKey : oAccount) {
                        HazCambios(treeKey, connOra, oM1, pInsBI, pInsCC, pInsBIAbo, pInsCCAbo, pInsBISec, pInsCCSec, oS, mPaq);
                    }
                    // si es de account posiblemente sea un cambio a convergente o quitarlo

                    System.out.println("Errores " + oErrores.toString());
                }

            }

        } catch (Exception op) {
            System.out.println(sss);
            op.printStackTrace();
        }

    }

    public int HazCambios(String sAccount, Connection connOra, TreeMap<String, PrServicioParlemDWH> oM1, PreparedStatement pInsBI,
            PreparedStatement pInsCC, PreparedStatement pInsBIAbo, PreparedStatement pInsCCAbo, PreparedStatement pInsBISec,
            PreparedStatement pInsCCSec, TreeSet<String> oS, TreeMap<String, TreeSet<String>> mPaq) throws IOException {
        // TODO Auto-generated method stub

        try {
            // System.out.println("HazCamois " + sAccount)

            String[] sAc = sAccount.split(";");
            // if (122221 ) select * from DWH_SUBS_jara where ID_ACCOUNT=? and msidn?=?
            if (sAc.length == 2)
                System.out.println("sAccount " + sAccount);

            PreparedStatement pstDWHSubscriptorAccount = null;
            if (sAc.length == 1)
                pstDWHSubscriptorAccount = connOra.prepareStatement(
                        "select * from DWH_SUBS_jara where ID_ACCOUNT=? and ID_PRODUCT not in (5034,5035,5031,5032,5033,5057,5058,5058,5058,5059,5060,5060,5061,5062,5067,5067,5069,5069,5067,5069,5071,5071,5072,5068,5058,5069,5067,5073,5070,5071,5082,5083,5062,5058,5073,5069,5069)");
            else {
                pstDWHSubscriptorAccount = connOra.prepareStatement("select * from DWH_SUBS_jara where ID_ACCOUNT=? and MSISDN=?");
                pstDWHSubscriptorAccount.setString(2, sAc[1]);
            }
            pstDWHSubscriptorAccount.setString(1, sAc[0]);

            TreeSet<String> oLip = new TreeSet<String>();

            ResultSet rsAcco = pstDWHSubscriptorAccount.executeQuery();
            while (rsAcco.next()) {
                oLip.add(rsAcco.getString("MSISDN"));
            }
            rsAcco.close();
            pstDWHSubscriptorAccount.close();
            int iCodCliente = 0;
            // System.out.println(oLip.toString());

            for (String treeKey : oLip) {
                PreparedStatement pstAbo2 = connOra.prepareStatement(
                        "select * from cc_abonados where TXT_TERMINAL=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22,10095, 10096, 10098, 10099 , 10100,10101,50000,50001,50005) and length(txt_terminal)=9  and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate)  ");
                pstAbo2.setString(1, treeKey);

                ResultSet rs = pstAbo2.executeQuery();

                if (rs.next()) {
                    if (iCodCliente == 0)
                        iCodCliente = rs.getInt("COD_CLIENTE");
                    else if (iCodCliente != rs.getInt("COD_CLIENTE")) {
                        return -2;
                    }
                }
                rs.close();
                pstAbo2.close();
            }
            // System.out.println(iCodCliente);
            if (iCodCliente > 0) {

                PreparedStatement pst = connOra.prepareStatement(
                        "select * from cc_abonados where cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22,10095, 10096, 10098, 10099 , 10100,10101,50000,50001,50005) and length(txt_terminal)=9 and txt_terminal like '%' and fec_desde < sysdate and (fec_hasta is null or fec_hasta > sysdate) and fec_instalacion is not null  ");

                TreeMap<String, cRegistro> oAbo = new TreeMap<String, cRegistro>();
                pst.setInt(1, iCodCliente);
                ResultSet rsAb = pst.executeQuery();

                int inTeracciones = 0;

                while (rsAb.next()) {
                    if (!oLip.contains(rsAb.getString("TXT_TERMINAL"))) {
                        continue;
                    }
                    cRegistro oRegistro = new cRegistro();
                    oRegistro.TXT_TERMINAL = rsAb.getString("TXT_TERMINAL");
                    oRegistro.FEC_DESDE = rsAb.getDate("FEC_DESDE");
                    oRegistro.FEC_INSTALACION = rsAb.getDate("FEC_INSTALACION");
                    oRegistro.iCodAbonado = rsAb.getInt("COD_ABONADO");
                    oRegistro.iCodPaquete = rsAb.getInt("COD_PAQUETE");
                    oRegistro.iCodCliente = iCodCliente;
                    PreparedStatement pstDWHSubscriptor = connOra.prepareStatement("select * from DWH_SUBS_jara where msisdn=?  ");

                    pstDWHSubscriptor.setString(1, rsAb.getString("TXT_TERMINAL"));
                    ResultSet rsDWHS = pstDWHSubscriptor.executeQuery();
                    int iEncontrado = 0;
                    // System.out.println("EE " + oRegistro.toString());
                    while (rsDWHS.next()) {

                        oRegistro.MSISDN = rsAb.getString("TXT_TERMINAL");

                        oRegistro.ID_SUBSCRIPCION = rsDWHS.getString("ID_SUBSCRIPCION");
                        oRegistro.ID_ACCOUNT = rsDWHS.getString("ID_ACCOUNT");
                        oRegistro.ICCID = rsDWHS.getString("ICCID");
                        oRegistro.ID_PRODUCT = rsDWHS.getString("ID_PRODUCT");
                        oRegistro.PRODUCT_NAME = rsDWHS.getString("PRODUCT_NAME");
                        oRegistro.INIT_DATE = rsDWHS.getString("INIT_DATE");
                        oRegistro.STATUS_ID = rsDWHS.getString("STATUS_ID");
                        oRegistro.STATUS_NAME = rsDWHS.getString("STATUS_NAME");

                        // System.out.println(oZalma[4]);
                        oRegistro.FEC_DESDE_SERV = rsDWHS.getDate("INIT_DATE"); // Fecha del cambio
                        oRegistro.MSISDN = rsDWHS.getString("MSISDN");

                        oAbo.put(rsAb.getString("TXT_TERMINAL"), oRegistro);
                    }
                    rsDWHS.close();
                    pstDWHSubscriptor.close();

                    oLip.remove(rsAb.getString("TXT_TERMINAL"));
                }
                rsAb.close();
                pst.close();
                // System.out.println("ENTRAS222 " + oLip.size());
                if (iCodCliente == 93335459)
                    System.out.println(oLip.size());
                if (oLip.size() > 0) {
                    TreeSet<String> oLip2 = (TreeSet) oLip.clone();
                    for (String treeKey : oLip2) {
                        PreparedStatement pstAbo2 = connOra.prepareStatement(
                                "select * from cc_abonados where TXT_TERMINAL=? and cod_cliente=? and cod_paquete not  in (10000,10001,10022,10023,12,10020,22,50000,50001,50005) and length(txt_terminal)=9  and fec_desde < sysdate and fec_baja is not null  ");
                        pstAbo2.setString(1, treeKey);
                        pstAbo2.setInt(2, iCodCliente);

                        ResultSet rs = pstAbo2.executeQuery();
                        if (rs.next()) {
                            oLip.remove(treeKey);
                        }
                        rs.close();
                        pstAbo2.close();
                    }
                }
                if (iCodCliente == 93335459)
                    System.out.println(oLip.size());
                if (oLip.size() == 0) {
                    // System.out.println("ENTRAS");

                    getPRDWH(oAbo, oM1);
                    for (String treeKey : getKey(oAbo, "fijo")) {
                        cRegistro oFijo = oAbo.get(treeKey);
                        if (oFijo.sServicio == null) {
                            if (oFijo.sCruce != null) {
                                oErrores.add(oFijo.ID_PRODUCT + ";" + oAbo.get(oFijo.sCruce).ID_PRODUCT);
                            } else {
                                oErrores.add(oFijo.ID_PRODUCT + ";");
                            }
                            return 0;
                        }
                        // System.out.println("LOG " + oAbo.get(treeKey).toString());
                    }
                    modificarBD(pInsCC, pInsBI, oAbo, mPaq, connOra, pInsCCAbo, pInsBIAbo, pInsCCSec, pInsBISec, oS);
                    return 0;
                } else {
                    System.out.println("LOG " + iCodCliente);
                }

            }

        } catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();

        }
        return -1;

    }

    public void getPRDWH(TreeMap<String, cRegistro> oAbo, TreeMap<String, PrServicioParlemDWH> oM1) {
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
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5050") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))

                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5022") && oAbo.get(treeKey2).ID_PRODUCT.equals("601"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5041") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5042") && oAbo.get(treeKey2).ID_PRODUCT.equals("577"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5048") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5048") && oAbo.get(treeKey2).ID_PRODUCT.equals("606"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5046") && oAbo.get(treeKey2).ID_PRODUCT.equals("600"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5042") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5050") && oAbo.get(treeKey2).ID_PRODUCT.equals("605"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5042") && oAbo.get(treeKey2).ID_PRODUCT.equals("606"))

                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5048") && oAbo.get(treeKey2).ID_PRODUCT.equals("602"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5042") && oAbo.get(treeKey2).ID_PRODUCT.equals("600"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5050") && oAbo.get(treeKey2).ID_PRODUCT.equals("600"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5050") && oAbo.get(treeKey2).ID_PRODUCT.equals("604"))
                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5048") && oAbo.get(treeKey2).ID_PRODUCT.equals("607"))

                                || (oAbo.get(treeKey).ID_PRODUCT.equals("5030") && oAbo.get(treeKey2).ID_PRODUCT.equals("607")))) {

                            PrServicioParlemDWH sRes = oM1.get(oAbo.get(treeKey).ID_PRODUCT + ";" + oAbo.get(treeKey2).ID_PRODUCT);

                            cRegistro oMov = oAbo.get(treeKey2);
                            oMov.sCruce = treeKey;
                            if (sRes != null) {
                                oMov.sServicio = sRes;
                                oMov.fijo = true;
                            }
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
                                        || oAbo.get(treeKey2).ID_PRODUCT.equals("609") || oAbo.get(treeKey2).ID_PRODUCT.equals("649"))) {

                            PrServicioParlemDWH sRes = oM1.get("-1;" + oAbo.get(treeKey2).ID_PRODUCT);

                            cRegistro oMov = oAbo.get(treeKey2);
                            oMov.sCruce = treeKey;
                            if (sRes != null) {
                                oMov.sServicio = sRes;
                                oMov.fijo = true;
                            }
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
                        PrServicioParlemDWH sRes = oM1.get(oAbo.get(treeKey).ID_PRODUCT + ";" + oAbo.get(treeKey2).ID_PRODUCT);
                        if (sRes != null) {
                            cRegistro oMov = oAbo.get(treeKey2);
                            oMov.sCruce = treeKey;
                            oMov.sServicio = sRes;
                            oMov.fijo = true;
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
                PrServicioParlemDWH sRes = oM1.get(oAbo.get(treeKey).ID_PRODUCT + ";nulo");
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
                PrServicioParlemDWH sRes = oM1.get("nulo;" + oAbo.get(treeKey).ID_PRODUCT);
                if (sRes != null) {
                    cRegistro oMovil = oAbo.get(treeKey);
                    oMovil.sServicio = sRes;
                    oAbo.put(treeKey, oMovil);
                    // System.out.println("BB1 " + oMovil.toString());
                }
            }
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

    void modificarBD(PreparedStatement pInsCC, PreparedStatement pInsBI, TreeMap<String, cRegistro> oAbo, TreeMap<String, TreeSet<String>> mPaq,
            Connection con, PreparedStatement pInsCCAbo, PreparedStatement pInsBIAbo, PreparedStatement pInsCCSec, PreparedStatement pInsBISec,
            TreeSet<String> oS) throws SQLException, IOException {

        boolean modificar = true;

        for (String treeKey : oAbo.keySet()) {
            cRegistro abonado = oAbo.get(treeKey);

            if (abonadosBloqueados.contains(abonado.iCodAbonado)) {
                System.out.println(String.format("Abonado %d a bloquear", abonado.iCodAbonado));
                modificar = false;
                break;
            }
        }

        if (!modificar) {
            System.out.println("Bloqueo de abonado confirmado");
            return;
        }

        for (String treeKey : oAbo.keySet()) {

            // Si a fecha de instalacion no es reciente, haces cambios sino te quedas con lo del tramitador
            PreparedStatement pstGG = con.prepareStatement("Select 1 from cc_abonados where cod_abonado=? and fec_instalacion<sysdate-50");

            cRegistro oFijo = oAbo.get(treeKey);
            pstGG.setInt(1, oFijo.iCodAbonado);
            ResultSet rsGG = pstGG.executeQuery();
            System.out.println("modifica");
            if (!rsGG.next()) {
                System.out.println("Sale");
                rsGG.close();
                pstGG.close();
                continue;

            }
            rsGG.close();
            pstGG.close();

            // System.out.println("OPA " + oFijo.toString());
            if (oFijo.sServicio != null) {
                oFijo.FEC_DESDE_SERV = new Date(dtDesde.getMillis());

                if (!oFijo.fijo) {
                    // insert select del maxmodificando el max y la fecha desde
                    // update del max -1 , fecha hasta y el paquete
                    TreeSet<String> sPaq = mPaq.get(oFijo.sServicio.getCodServicio().toString());
                    String[] sPaq1 = null;
                    DateTime oFecAux = new DateTime(dtDesde);
                    for (String keyS : sPaq) {
                        sPaq1 = keyS.split(";");
                        DateTime fDesde = new DateTime(new Long(sPaq1[2]).longValue());
                        DateTime fHasta = new DateTime(new Long(sPaq1[3]).longValue());
                        if (fDesde.getMillis() < oFecAux.getMillis() && oFecAux.getMillis() < fHasta.getMillis())
                            break;
                    }

                    // System.out.println(sPaq1[0] + " " + oFijo.FEC_DESDE_SERV.toString());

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

                    // System.out.println("OPA2 " + oFijo.toString());

                    if (oFijo.ID_PRODUCT.equals("649") && (oFijo.sServicio.getCodServicio() == 10288 || oFijo.sServicio.getCodServicio() == 10289)) {
                        System.out.println("OPA4 " + oFijo.toString());
                        {
                            PreparedStatement pstUPCCA = con.prepareStatement(
                                    "select cod_servicio from cc_abonado_servicio where cod_abonado =? and cod_servicio=? and fec_hasta is null");

                            pstUPCCA.setInt(1, oFijo.iCodAbonado);
                            pstUPCCA.setString(2, "10286");

                            ResultSet rsUPCCA = pstUPCCA.executeQuery();
                            // System.out.println(sPaq1[0] + " " + oFijo.FEC_DESDE_SERV.toString());
                            if (rsUPCCA.next()) {
                                oFijo.sServicio.setCodServicio(10288l);
                            }

                            rsUPCCA.close();
                            pstUPCCA.close();
                        }
                        {
                            PreparedStatement pstUPCCA = con.prepareStatement(
                                    "select cod_servicio from cc_abonado_servicio where cod_abonado =? and cod_servicio=? and fec_hasta is null");

                            pstUPCCA.setInt(1, oFijo.iCodAbonado);
                            pstUPCCA.setString(2, "10287");

                            ResultSet rsUPCCA = pstUPCCA.executeQuery();
                            // System.out.println(sPaq1[0] + " " + oFijo.FEC_DESDE_SERV.toString());
                            if (rsUPCCA.next()) {
                                oFijo.sServicio.setCodServicio(10289l);
                            }

                            rsUPCCA.close();
                            pstUPCCA.close();
                        }
                    }

                    if (oFijo.sServicio.getServiciosEvitar() != null && !oFijo.sServicio.getServiciosEvitar().isEmpty()) {

                        for (Long servicioEvitar : oFijo.sServicio.getServiciosEvitar()) {

                            PreparedStatement pstUPCCA = con.prepareStatement(
                                    "select cod_servicio from cc_abonado_servicio where cod_abonado =? and cod_servicio=? and fec_hasta is null");

                            pstUPCCA.setInt(1, oFijo.iCodAbonado);
                            pstUPCCA.setLong(2, servicioEvitar);

                            ResultSet rsUPCCA = pstUPCCA.executeQuery();
                            // System.out.println(sPaq1[0] + " " + oFijo.FEC_DESDE_SERV.toString());
                            if (rsUPCCA.next()) {
                                rsUPCCA.close();
                                pstUPCCA.close();
                                // System.out.println("OPA " + oFijo.toString());
                                return;
                            }
                            rsUPCCA.close();
                            pstUPCCA.close();
                        }
                    }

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

                        logInsertBIAbonado(oFijo.iCodAbonado, sPaq1[0], oFijo.FEC_DESDE_SERV);

                        pInsCCAbo.setDate(1, oFijo.FEC_DESDE_SERV);
                        pInsCCAbo.setString(2, sPaq1[0]);
                        pInsCCAbo.setInt(3, oFijo.iCodAbonado);
                        pInsCCAbo.executeUpdate();

                        logInsertCCAbonado(oFijo.iCodAbonado, sPaq1[0], oFijo.FEC_DESDE_SERV);

                        insertMessageAltaAbonado(con, oFijo.iCodAbonado);
                    }
                    rsSAbo.close();
                    PstSAbo.close();
                    // System.out.println("OPA4 " + oFijo.toString());

                    pInsCCSec.setInt(1, oFijo.iCodAbonado);
                    pInsCCSec.setLong(2, oFijo.sServicio.getCodServicio());
                    ResultSet rsCodSecCC = pInsCCSec.executeQuery();
                    int iCodSecCC2 = 1;
                    while (rsCodSecCC.next()) {
                        iCodSecCC2 = rsCodSecCC.getInt(1) + 1;
                    }
                    rsCodSecCC.close();
                    // Updateamos lo anterior si hay de abonado servicio
                    PreparedStatement pstUPCCA = con.prepareStatement(
                            "select cod_servicio,rowid, imp_precio from cc_abonado_servicio where cod_abonado =? and fec_hasta is null");
                    PreparedStatement pstUPCCAb = con.prepareStatement("UPDATE CC_ABONADO_SERVICIO SET FEC_HASTA=? WHERE ROWID =?");
                    pstUPCCA.setInt(1, oFijo.iCodAbonado);
                    ResultSet rsUPCCA = pstUPCCA.executeQuery();
                    // System.out.println(sPaq1[0] + " " + oFijo.FEC_DESDE_SERV.toString());
                    int iSeg = 0;
                    while (rsUPCCA.next()) {
                        if (rsUPCCA.getLong(1) != oFijo.sServicio.getCodServicio()) {
                            iSeg = 1;
                        }
                        if (oS.contains(rsUPCCA.getString(1)) && iSeg == 1) {
                            pstUPCCAb.setDate(1, oFijo.FEC_DESDE_SERV);
                            pstUPCCAb.setString(2, rsUPCCA.getString(2));
                            pstUPCCAb.executeUpdate();

                            logUpdateCCAbonadoServicio(rsUPCCA.getString(2), oFijo.FEC_DESDE_SERV);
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
                        if (oS.contains(rsUPBIA.getString(1)) && iSeg == 1) {
                            pstUPBIAb.setDate(1, oFijo.FEC_DESDE_SERV);
                            pstUPBIAb.setString(2, rsUPBIA.getString(2));
                            pstUPBIAb.executeUpdate();

                            logUpdateBIAbonadoServicio(rsUPBIA.getString(2), oFijo.FEC_DESDE_SERV);
                        }

                    }
                    rsUPBIA.close();
                    pstUPBIA.close();
                    pstUPBIAb.close();

                    if (iSeg == 1) {
                        // Insertamos en abonado-servicio
                        // CC
                        pInsCC.setInt(1, iCodSecCC2);// COD_SEC
                        pInsCC.setInt(2, oFijo.iCodAbonado);// COD_ABONADO
                        pInsCC.setLong(3, oFijo.sServicio.getCodServicio());// COD_SERVICIO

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

                        logInsertCCAbonadoServicio(oFijo.iCodAbonado, oFijo.sServicio.getCodServicio(), iCodSecCC2);

                        pInsBISec.setInt(1, oFijo.iCodAbonado);
                        pInsBISec.setLong(2, oFijo.sServicio.getCodServicio());
                        ResultSet rsCodSecBI = pInsBISec.executeQuery();
                        int iCodSecBI = 1;
                        while (rsCodSecBI.next()) {
                            iCodSecBI = rsCodSecBI.getInt(1) + 1;
                        }
                        rsCodSecBI.close();

                        // System.out.println(oFijo.iCodAbonado + " " + oFijo.sServicio.getCodServicio());
                        pInsBI.setInt(1, oFijo.iCodAbonado);// COD_ABONADO
                        pInsBI.setInt(2, iCodSecBI);// COD_SEC
                        pInsBI.setLong(3, oFijo.sServicio.getCodServicio());// COD_SERVICIO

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

                        logInsertBIAbonadoServicio(oFijo.iCodAbonado, oFijo.sServicio.getCodServicio(), iCodSecBI);

                        if (oFijo.sServicio.getCodServicioDescuento() != null) // Hay codigo servicio descuento
                        {
                            // Busco que no exista el descuento si ya existe, no hago nada
                            PreparedStatement oP = con.prepareStatement("select * from bi_abonadoservicio where cod_abonado=? and cod_servicio=?");
                            oP.setInt(1, oFijo.iCodAbonado);
                            oP.setLong(2, oFijo.sServicio.getCodServicioDescuento());

                            boolean iEnco = false;
                            ResultSet rP = oP.executeQuery();
                            if (rP.next()) {
                                iEnco = true;
                            }
                            rP.close();
                            oP.close();
                            if (iEnco) {

                                DateTime oFecha = new DateTime();
                                DateTime oFecDesde = null;

                                if (oFijo.FEC_INSTALACION == null)
                                    oFecDesde = new DateTime(oFijo.FEC_DESDE.getTime());
                                else
                                    oFecDesde = new DateTime(oFijo.FEC_INSTALACION.getTime());

                                DateTime oFecHasta = oFecDesde.plusMonths(oFijo.sServicio.getNumMesesDescuento());

                                {
                                    // Insertamos en abonado-servicio
                                    // CC
                                    pInsCCSec.setInt(1, oFijo.iCodAbonado);
                                    pInsCCSec.setLong(2, oFijo.sServicio.getCodServicioDescuento());
                                    ResultSet rsCodSecCC2 = pInsCCSec.executeQuery();
                                    int iCodSecCC22 = 1;
                                    while (rsCodSecCC2.next()) {
                                        iCodSecCC22 = rsCodSecCC2.getInt(1) + 1;
                                    }
                                    rsCodSecCC2.close();
                                    DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

                                    pInsCC.setInt(1, iCodSecCC22);// COD_SEC
                                    pInsCC.setInt(2, oFijo.iCodAbonado);// COD_ABONADO
                                    pInsCC.setLong(3, oFijo.sServicio.getCodServicioDescuento());// COD_SERVICIO

                                    pInsCC.setDate(4, new Date(oFecDesde.getMillis()));// FEC_DESDE,
                                    if (oFijo.END_DATE == null)
                                        pInsCC.setString(5, oFecHasta.toString(fmt));// FEC_HASTA,
                                    else
                                        pInsCC.setString(5, oFijo.END_DATE);// FEC_HASTA,

                                    pInsCC.setString(5, oFecHasta.toString(fmt));// FEC_HASTA,
                                    pInsCC.setDouble(6, oFijo.sServicio.getImpDescuento());// IMP_PRECIO,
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
                                    pInsBISec.setLong(2, oFijo.sServicio.getCodServicioDescuento());
                                    ResultSet rsCodSec222 = pInsBISec.executeQuery();
                                    int iCodS22 = 1;
                                    while (rsCodSec222.next()) {
                                        iCodS22 = rsCodSec222.getInt(1) + 1;
                                    }
                                    rsCodSec222.close();

                                    pInsBI.setInt(1, oFijo.iCodAbonado);// COD_ABONADO
                                    pInsBI.setInt(2, iCodS22);// COD_SEC
                                    pInsBI.setLong(3, oFijo.sServicio.getCodServicioDescuento());// COD_SERVICIO
                                    pInsBI.setDate(4, new Date(oFecDesde.getMillis()));// FEC_DESDE,
                                    if (oFijo.END_DATE == null)
                                        pInsBI.setString(5, oFecHasta.toString(fmt));// FEC_HASTA,
                                    else
                                        pInsBI.setString(5, oFijo.END_DATE);// FEC_HASTA,

                                    pInsBI.setInt(6, 1);// NUM_CONTADOR_DESC,
                                    pInsBI.setInt(7, 1);// NUM_CONTADOR_ORIG,
                                    pInsBI.setNull(8, java.sql.Types.VARCHAR);// COD_EMPRESA,
                                    pInsBI.setDouble(9, oFijo.sServicio.getImpDescuento());// IMP_SERVICIO, " + "
                                    pInsBI.setInt(10, oFijo.sServicio.getNumMesesDescuento());// ;NUM_CICLOS_APLICAR_SERVICIO,
                                    pInsBI.setInt(11, 1);// IND_PRORRATEO,
                                    pInsBI.setInt(12, 1);// NUM_UNIDADES, "
                                    pInsBI.setInt(13, 0);// + " IND_TIPO_DESCUENTO,
                                    pInsBI.setNull(14, java.sql.Types.INTEGER);// NUM_DESCUENTO,
                                    pInsBI.executeUpdate();
                                }
                            }
                        }
                    }
                } else {
                    PreparedStatement pstUPCCA = con
                            .prepareStatement("select cod_servicio,rowid from cc_abonado_servicio where cod_abonado =? and fec_hasta is null");
                    PreparedStatement pstUPCCAb = con.prepareStatement("UPDATE CC_ABONADO_SERVICIO SET FEC_HASTA=? WHERE ROWID =?");
                    pstUPCCA.setInt(1, oFijo.iCodAbonado);
                    ResultSet rsUPCCA = pstUPCCA.executeQuery();
                    // System.out.println("11 " + oFijo.FEC_DESDE_SERV.toString());
                    while (rsUPCCA.next()) {
                        if (oS.contains(rsUPCCA.getString(1))) {
                            pstUPCCAb.setDate(1, oFijo.FEC_DESDE_SERV);
                            pstUPCCAb.setString(2, rsUPCCA.getString(2));
                            pstUPCCAb.executeUpdate();

                            logUpdateCCAbonadoServicio(rsUPCCA.getString(2), oFijo.FEC_DESDE_SERV);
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

                            logUpdateBIAbonadoServicio(rsUPBIA.getString(2), oFijo.FEC_DESDE_SERV);
                        }
                    }
                    rsUPBIA.close();
                    pstUPBIA.close();
                    pstUPBIAb.close();
                }
            }
        }
    }

    private void cargarAbonadosBloqueados(Connection conexion) throws SQLException {
        // String sql = "SELECT COD_ABONADO FROM CC_ABONADOS A WHERE A.COD_SEC = (SELECT MAX (A_.COD_SEC) FROM CC_ABONADOS A_ WHERE A_.COD_ABONADO =
        // A.COD_ABONADO) AND EXISTS (SELECT * FROM CC_ABONADO_SERVICIO ASE WHERE ASE.COD_SEC = (SELECT MAX (ASE_.COD_SEC) FROM CC_ABONADO_SERVICIO
        // ASE_ WHERE ASE_.COD_SERVICIO = ASE.COD_SERVICIO AND ASE_.COD_ABONADO = ASE.COD_ABONADO) AND '01/03/2023' >= ASE.FEC_DESDE AND '01/03/2023'
        // < NVL (ASE.FEC_HASTA, '01/01/4000') AND ASE.COD_ABONADO = A.COD_ABONADO AND ASE.COD_SERVICIO IN (SELECT COD_SERVICIO FROM
        // MK_PAQUETE_SERVICIO PS WHERE PS.COD_SEC = (SELECT MAX (PS_.COD_SEC) FROM MK_PAQUETE_SERVICIO PS_ WHERE PS_.COD_PAQUETE = PS.COD_PAQUETE AND
        // PS_.COD_SERVICIO = PS.COD_SERVICIO) AND PS.COD_PAQUETE = A.COD_PAQUETE AND '01/03/2023' >= PS.FEC_DESDE AND '01/03/2023' < NVL
        // (PS.FEC_HASTA, '01/01/4000')) AND ASE.COD_SERVICIO IN (30157))";

        // try (PreparedStatement ps = conexion.prepareStatement(sql);

        // ResultSet rs = ps.executeQuery()) {

        // while (rs.next()) {
        // abonadosBloqueados.add(rs.getInt("COD_ABONADO"));
        // }
        // }

        System.out.println(String.format("Cargado %d abonadosBloqueados", abonadosBloqueados.size()));
    }

    private void logUpdateBIAbonadoServicio(String rowid, Date fecHasta) throws IOException {

        if (simulacion)
            return;

        String pathLogFile = "/home/gossan/DWH/logs/SUBSCRIBERS_UpdateBIAbonadoServicio_"
                + new SimpleDateFormat(PATTERN_LOG_FILE_YYYY_MM_DD).format(new java.util.Date());

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile, true), StandardCharsets.UTF_8)) {
            writer.write(String.format("%s;%s;", rowid, new SimpleDateFormat(PATTERN_LOG_DATE).format(fecHasta)));
            writer.write(LF);
        }
    }

    private void logUpdateCCAbonadoServicio(String rowid, Date fecHasta) throws IOException {

        if (simulacion)
            return;

        String pathLogFile = "/home/gossan/DWH/logs/SUBSCRIBERS_UpdateCCAbonadoServicio_"
                + new SimpleDateFormat(PATTERN_LOG_FILE_YYYY_MM_DD).format(new java.util.Date());

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile, true), StandardCharsets.UTF_8)) {
            writer.write(String.format("%s;%s;", rowid, new SimpleDateFormat(PATTERN_LOG_DATE).format(fecHasta)));
            writer.write(LF);
        }
    }

    private void logInsertCCAbonadoServicio(int codAbonado, long codServicio, int codSec) throws IOException {

        if (simulacion)
            return;

        String pathLogFile = "/home/gossan/DWH/logs/SUBSCRIBERS_InsertCCAbonadoServicio_"
                + new SimpleDateFormat(PATTERN_LOG_FILE_YYYY_MM_DD).format(new java.util.Date());

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile, true), StandardCharsets.UTF_8)) {
            writer.write(String.format("%d;%d;%d;", codAbonado, codServicio, codSec));
            writer.write(LF);
        }
    }

    private void logInsertBIAbonadoServicio(int codAbonado, long codServicio, int codSec) throws IOException {

        if (simulacion)
            return;

        String pathLogFile = "/home/gossan/DWH/logs/SUBSCRIBERS_InsertBIAbonadoServicio_"
                + new SimpleDateFormat(PATTERN_LOG_FILE_YYYY_MM_DD).format(new java.util.Date());

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile, true), StandardCharsets.UTF_8)) {
            writer.write(String.format("%d;%d;%d;", codAbonado, codServicio, codSec));
            writer.write(LF);
        }
    }

    private void logInsertCCAbonado(int codAbonado, String codPaquete, Date fecDesde) throws IOException {

        if (simulacion)
            return;

        String pathLogFile = "/home/gossan/DWH/logs/SUBSCRIBERS_InsertCCAbonado_"
                + new SimpleDateFormat(PATTERN_LOG_FILE_YYYY_MM_DD).format(new java.util.Date());

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile, true), StandardCharsets.UTF_8)) {
            writer.write(String.format("%d;%s;%s;", codAbonado, codPaquete, new SimpleDateFormat(PATTERN_LOG_DATE).format(fecDesde)));
            writer.write(LF);
        }
    }

    private void logInsertBIAbonado(int codAbonado, String codPaquete, Date fecDesde) throws IOException {

        if (simulacion)
            return;

        String pathLogFile = "/home/gossan/DWH/logs/SUBSCRIBERS_InsertBIAbonado_"
                + new SimpleDateFormat(PATTERN_LOG_FILE_YYYY_MM_DD).format(new java.util.Date());

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile, true), StandardCharsets.UTF_8)) {
            writer.write(String.format("%d;%s;%s;", codAbonado, codPaquete, new SimpleDateFormat(PATTERN_LOG_DATE).format(fecDesde)));
            writer.write(LF);
        }
    }

    private void insertMessageAltaAbonado(Connection connection, int codAbonado) throws SQLException {

        if (simulacion)
            return;

        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO MQ_MESSAGES (ID, QUEUE, MESSAGE, STATUS, DATE_IN, COD_EX) VALUES (MQ_SEQ_MESSAGES.NEXTVAL, 8, '{\"codAbonado\":"
                        + codAbonado + "}', 0, SYSDATE, 0)")) {
            ps.executeUpdate();
        }
    }
}