package es.gossan.proc.parlem.cdrs;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class FtpCdrsXtraMasMovilAnoFilePalemDirecto2 {

    public FtpCdrsXtraMasMovilAnoFilePalemDirecto2() {
        // TODO Auto-generated constructor stub
    }

    PreparedStatement pstPeriCli;

    PreparedStatement pstPeri;

    PreparedStatement pstmtAbo;

    PreparedStatement pstmtInsRallamada;

    PreparedStatement pstmtUps;

    PreparedStatement pstmtAcu;

    class cRegistro {

        public String sFecha = null;
        public String sOrigen = null;
        public String sDestino = null;
        public String sDuracion = null;
        public String sNRN = "X";
        public String sHora = null;
        public String sDetalle = null;
        public String sPrecio = "";
        public double dPrecio;
        public String sPeriodo = "88888";
        public double dKb = 0.0;
        public String sDuracion2;
    }

    // A petición de Ferran los destino 010 tendrán importe 0
    private String[] destinosImporte0 = { "010" };

    public void getListing(String s2, String s1, String sCodPeriodo) {
        String sReg = "";
        int jj = 0;

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection conn;
            String strConexionOra = s2;
            conn = DriverManager.getConnection(strConexionOra);
            conn.setAutoCommit(true);

            java.util.Date date = new java.util.Date();

            String sLinea;

            PreparedStatement pstmtIns = conn.prepareStatement(
                    "Insert into RA_ANOMALIA ( NUM_BLOQUE, FEC_INITASA, NUM_INTENTOSTAR, IND_MODOANOMALIA, HOR_INICIO, TIE_DURACION, IND_NUMEROS, NUM_MOVIL1, NUM_MOVIL2, NUM_CALLTYPE, TXT_NRN,dur_llamada,imp_venta,cod_carrier,cod_tarifa,COD_ANOMALIA) Values   "
                            + "( '1', TO_DATE(?, 'DD/MM/YYYY HH24:MI:SS'),  1,     0, TO_CHAR(TO_DATE(?, 'DD/MM/YYYY HH24:MI:SS'),'HH24MISS'), TO_CHAR(TO_DATE(?, 'SSSSS'),'HH24MISS'), 0, ?,?,?,?,?,?,?,?,?)");

            String sTipDocum = "13";
            String sFranHoraDefault = "3";

            pstmtAbo = conn.prepareStatement(
                    "SELECT * FROM BI_ABONADOS WHERE TXT_TERMINAL =? and fec_desde <= to_date(?,'DD/MM/YYYY HH24:MI:SS') and (fec_HASTA >= to_date(?,'DD/MM/YYYY HH24:MI:SS') or fec_HASTA is null ) ");

            pstmtInsRallamada = conn.prepareStatement(
                    "INSERT INTO RA_LLAMADA ( NUM_LLAMANTE, NUM_LLAMADO, FEC_INILLAMADA, TIE_INILLAMADA,         DUR_LLAMADA, COD_PERIODO, COD_PROVINCIAORI, COD_DISTRITORI, FEC_HASTALLAM, COD_ABONADO, COD_CLIENTE, COD_TARIFA, COD_PROVINCIADES, COD_DISTRITODES, DES_DESTINO, IMP_VENTA, IMP_COSTE, IMP_NETO, FEC_TASACION, COD_TIPLLAMADA, NUM_BLOQUE, COD_FRANJAHORARIA, COD_NRN,DUR_LLAMADA2,COD_CARRIER) "
                            + "VALUES ( ?,? ,to_date(?,'DD/MM/YYYY HH24:MI:SS') ,to_char(to_date(?,'HH24:MI:SS'),'HH24MISS') , to_char(to_date(?,'SSSSS'),'HH24MISS'), ?, NULL,NULL,SYSDATE,?, ?, 'CABLEMOVIL', NULL   ,NULL ,? ,?,? ,? , SYSDATE,"
                            + sTipDocum + ",-1," + sFranHoraDefault + ",NULL,? ,?)");

            pstmtUps = conn.prepareStatement(
                    "UPDATE RA_ACUMULADO SET NUM_SEGUNDOS = NUM_SEGUNDOS + ?, IMP_LLAMADA = IMP_LLAMADA + ?, DUR_LLAMADA2 = DUR_LLAMADA2 + ?, NUM_LLAMADAS = NUM_LLAMADAS + ?, NUM_CONEXIONES = NUM_CONEXIONES + ? WHERE COD_ABONADO = ? AND COD_PERIODO = ? AND COD_OPERADOR = ? AND COD_TIPLLAMADA = "
                            + sTipDocum + " AND COD_FRANCONS = 1 AND COD_FRANHORASOC = " + sFranHoraDefault
                            + " AND TIP_MINUTO = 'N' AND NUM_FACTINTERNO = 0 AND COD_CLIENTE=?");

            pstmtAcu = conn.prepareStatement(
                    "INSERT INTO RA_ACUMULADO (COD_ABONADO, COD_PERIODO, COD_TIPLLAMADA, COD_FRANCONS, COD_FRANHORASOC,TIP_MINUTO, NUM_FACTINTERNO, COD_CLIENTE, NUM_LLAMADAS, NUM_SEGUNDOS, IMP_LLAMADA,DUR_LLAMADA2,NUM_CONEXIONES,COD_OPERADOR) VALUES (?,?,"
                            + sTipDocum + ",1," + sFranHoraDefault + ",'N',0,?,?,?,?,?,?,?)");

            // select *
            // from dwh_subscription a, dwh_account b where a.id_account=b.id_account and b.ID_BILLING_TYPE in (2,3)
            // and (a.end_date is null or to_date(a.end_date,'DD/MM/YYYY HH24:MI:SS')>sysdate-31);

            // select msisdn
            // from dwh_subscription a, dwh_customer c where c.id_customer = a.user_id_customer and document_type_name='CIF';

            // File oFile = new File(System.getenv("RA_FIC_CENTRAL"));

            {
                jj = 0;
                int cE = 0;
                int cN = 0;

                // Buscar s1

                // System.out.println("sal2 "+s1);
                if (s1 == null)
                    return;

                {
                    int hh = 0;
                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(s1));
                    BufferedReader brStdIn = new BufferedReader(isrStdIn);
                    String s;
                    while ((s = brStdIn.readLine()) != null) {
                        jj++;
                        hh++;
                        /*
                         * if (hh < 8000000) System.out.println(hh); if (hh < 8000000) continue;
                         */
                        sReg = s;
                        String[] oZalma = null;
                        oZalma = s.split("\\|");
                        if (oZalma.length > 7) {

                            // System.out.println(oZalma[0]);

                            cRegistro oRegistro = new cRegistro();

                            // for (int i=0;i<oZalma.length;i++)
                            // System.out.println(i+" "+oZalma[i]);
                            oRegistro.sPeriodo = sCodPeriodo;

                            oRegistro.sOrigen = oZalma[2];
                            oRegistro.sDestino = oZalma[3];
                            oRegistro.sFecha = oZalma[15];
                            oRegistro.sHora = oZalma[15].substring(11);

                            oRegistro.sDuracion = oZalma[7].replaceAll(",", ".");

                            oRegistro.sDetalle = oZalma[6];
                            // System.out.println(oZalma[8].replaceAll(",", "."));
                            oRegistro.sPrecio = "" + (new Double(oZalma[8].replaceAll(",", ".")).doubleValue()); // el campo 9 es iva
                            oRegistro.dPrecio = new Double(oZalma[8].replaceAll(",", ".")).doubleValue();

                            if (Arrays.binarySearch(destinosImporte0, oRegistro.sDestino) > -1) {
                                oRegistro.dPrecio = 0;
                                oRegistro.sPrecio = "0";
                            }

                            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

                            sdf.parse(oRegistro.sFecha);
                            Date date1 = sdf.parse(oRegistro.sFecha);
                            // Calendar calendar = Calendar.getInstance(); // obtiene la fecha de hoy
                            // calendar.add(Calendar.DATE, -62);
                            // Date date2 = calendar.getTime();
                            // if (date2.getTime() < date1.getTime())
                            {
                                try {
                                    pstmtIns.setString(1, oRegistro.sFecha);
                                    pstmtIns.setString(2, oRegistro.sFecha);
                                    pstmtIns.setString(3, oRegistro.sDuracion);
                                    pstmtIns.setString(4, oRegistro.sOrigen);
                                    pstmtIns.setString(5, oRegistro.sDestino);

                                    pstmtIns.setLong(8, 0);
                                    oRegistro.sDuracion2 = "0";
                                    pstmtIns.setInt(12, 36);

                                    pstmtIns.setDouble(9, new Double(oRegistro.sPrecio).doubleValue());
                                    pstmtIns.setInt(10, 22);

                                    pstmtIns.setInt(6, 0);
                                    if (oZalma[11].equals("DATOS")) {
                                        /*
                                         * Al cargar las llamadas del 10822 había un error en el cdr por el cual no era válido distinguir las llamadas
                                         * de datos por la columna 11 y se utilizó la 3. Lo dejo comentado por si fuese necesario en un futuro.
                                         *
                                         * if (oZalma[3].toLowerCase().contains("internet")) {
                                         */
                                        // pstmtIns.setString(3,"0");
                                        long iDuracion = 0;
                                        try {
                                            iDuracion = (long) Math.ceil((new Double(oRegistro.sDuracion).doubleValue() / 1024));
                                        } catch (NumberFormatException a) {
                                            a.printStackTrace();
                                        }
                                        pstmtIns.setString(3, "0");

                                        pstmtIns.setString(5, "DATOS." + jj);
                                        pstmtIns.setInt(6, 8);
                                        pstmtIns.setLong(8, iDuracion);
                                        oRegistro.sDuracion2 = "" + iDuracion;
                                        oRegistro.sDuracion = "0";
                                    }

                                    pstmtIns.setString(11, oRegistro.sDetalle);

                                    pstmtIns.setString(7, "X");

                                    pstmtIns.setString(7, "X");
                                    pstmtIns.setInt(10, 22);
                                    pstmtIns.setInt(12, 36);
                                    // if (oRegistro.sOrigen.lastIndexOf("0")==8)
                                    // pstmtIns.executeUpdate();

                                    // Consultar BI_ABONADOS

                                    pstmtAbo.setString(1, oRegistro.sOrigen);
                                    pstmtAbo.setString(2, oRegistro.sFecha);
                                    pstmtAbo.setString(3, oRegistro.sFecha);
                                    ResultSet rsAbo = pstmtAbo.executeQuery();
                                    int sw = 0;
                                    while (rsAbo.next()) {

                                        sw = 1;
                                        sw = LlamarLLamadaYacum(oRegistro, rsAbo.getLong("cod_ciclo"), rsAbo.getLong("COD_CLIENTE"),
                                                rsAbo.getLong("COD_ABONADO"), "22");

                                    }
                                    rsAbo.close();

                                    if (sw == 0) // No encontrado en bi_abonados
                                    {
                                        // if (oRegistro.sOrigen.lastIndexOf("0")==8)
                                        pstmtIns.executeUpdate();
                                    }

                                } catch (Exception a) {
                                    System.out.println(oRegistro.sOrigen + ";" + oRegistro.sDestino + ";" + oRegistro.sFecha + ";" + oRegistro.sHora
                                            + ";" + oRegistro.sDuracion + ";" + oRegistro.sDetalle + ";" + oRegistro.sPrecio);
                                    a.printStackTrace();
                                }
                            }
                        }
                    }
                }

                // PreparedStatement pstmtDel = conn.prepareStatement("delete ra_anomalia where num_movil1 in (select msisdn "+
                // " from dwh_subscription a, dwh_account b where a.id_account=b.id_account and b.ID_BILLING_TYPE in (2,3))");
                // pstmtDel.executeUpdate();

                // PreparedStatement pstmtDel2 = conn.prepareStatement("delete ra_anomalia where num_movil1 in (select msisdn "+
                // " from dwh_subscription a, dwh_customer c where c.id_customer = a.user_id_customer and document_type_name='CIF')");
                // pstmtDel2.executeUpdate();

                // pstmtDel.close();
                // pstmtDel2.close();

            }
        } catch (Exception a) {
            System.out.println("i" + jj + " " + sReg);
            a.printStackTrace();
        }
    }

    private int LlamarLLamadaYacum(cRegistro oRegistro, long iCodCiclo, long iCodCliente, long iCodAbonado, String sCodCarrier) {
        // TODO Auto-generated method stub
        try {
            // System.out.println("sssds");

            if (oRegistro.sDestino == null || oRegistro.sDestino.equals(""))
                oRegistro.sDestino = " ";

            //
            //
            //
            DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");
            DateTimeFormatter fmtS = DateTimeFormat.forPattern("yyyy-MM-dd HH:mm:ss");
            DateTimeFormatter fmtSDura = DateTimeFormat.forPattern("HH:mm:ss");
            DateTimeFormatter fmtSHora = DateTimeFormat.forPattern("HHmmss");

            DateTime oD = fmt.parseDateTime(oRegistro.sFecha);
            DateTime oDura = new DateTime(oRegistro.sDuracion + "1000");

            java.util.Date juDate = new Date();
            DateTime dt = new DateTime(juDate);

            try {
                String filename = "/home/gossan/RA/Backups" + "/" + oRegistro.sPeriodo + "/" + iCodAbonado;
                FileWriter fw = new FileWriter(filename, true); // the true will append the new data

                String s = oRegistro.sOrigen + ";" + oRegistro.sDestino + ";" + fmtS.print(oD) + ".0;" + fmtSHora.print(oD) + ";"
                        + formatTime(new Long(oRegistro.sDuracion)) + ";" + oRegistro.sPeriodo + ";" + "null;null" + ";" + fmtS.print(dt) + ".0;"
                        + iCodAbonado + ";" + iCodCliente + ";" + "CABLEMOVIL" + ";" + "null;null" + ";" + oRegistro.sDetalle + ";"
                        + oRegistro.dPrecio + ";" + oRegistro.dPrecio + ";" + oRegistro.dPrecio + ";22" + ";" + fmtS.print(dt) + ".0;13" + ";-1" + ";"
                        + "3;0.0" + ";" + "null;null" + ";0" + ";" + oRegistro.sDuracion2 + ";null" + "\n";
                fw.write(s);// appends the string to the file
                fw.close();
            } catch (IOException ioe) {
                System.err.println("IOException: " + ioe.getMessage());
            }
            //
            // Insertar RA_LLAMADAS
            //
            // pstmtInsRallamada.setString(1, oRegistro.sOrigen);
            // pstmtInsRallamada.setString(2, oRegistro.sDestino);
            // pstmtInsRallamada.setString(3, oRegistro.sFecha);
            // pstmtInsRallamada.setString(4, oRegistro.sHora);
            // pstmtInsRallamada.setString(5, oRegistro.sDuracion);
            // pstmtInsRallamada.setString(6, oRegistro.sPeriodo);
            // pstmtInsRallamada.setInt(7, iCodAbonado);
            // pstmtInsRallamada.setInt(8, iCodCliente);
            // pstmtInsRallamada.setString(9, oRegistro.sDetalle);
            // pstmtInsRallamada.setDouble(10, oRegistro.dPrecio);
            // pstmtInsRallamada.setDouble(11, oRegistro.dPrecio);
            // pstmtInsRallamada.setDouble(12, oRegistro.dPrecio);
            // pstmtInsRallamada.setString(13, oRegistro.sDuracion2);
            // pstmtInsRallamada.setString(14, sCodCarrier);

            // System.out.println("ins ");
            // int ii = pstmtInsRallamada.executeUpdate();
            // System.out.println("ins " + ii);
            //
            // RA_ACUMULADOS
            //
            // Llamada de datos
            if (Double.parseDouble(oRegistro.sDuracion2) > 0 && formatTime(new Long(oRegistro.sDuracion)).equals("000000")) {
                pstmtUps.setInt(1, 0);
            } else {
                pstmtUps.setString(1, oRegistro.sDuracion);
            }

            pstmtUps.setDouble(2, oRegistro.dPrecio);

            // Llamada de datos
            if (Double.parseDouble(oRegistro.sDuracion2) > 0 && formatTime(new Long(oRegistro.sDuracion)).equals("000000")) {
                pstmtUps.setString(3, oRegistro.sDuracion2);
                pstmtUps.setInt(4, 0);
                pstmtUps.setInt(5, 1);
            } else {
                pstmtUps.setInt(3, 0);
                pstmtUps.setInt(4, 1);
                pstmtUps.setInt(5, 0);
            }

            pstmtUps.setString(6, "" + iCodAbonado);
            pstmtUps.setString(7, oRegistro.sPeriodo);
            pstmtUps.setString(8, sCodCarrier);
            pstmtUps.setString(9, "" + iCodCliente);

            int iNum = pstmtUps.executeUpdate();
            // System.out.println("ins11 " + iNum);
            if (iNum == 0) {
                pstmtAcu.setString(1, "" + iCodAbonado);
                pstmtAcu.setString(2, oRegistro.sPeriodo);
                pstmtAcu.setString(3, "" + iCodCliente);

                // Llamada de datos
                if (Double.parseDouble(oRegistro.sDuracion2) > 0 && formatTime(new Long(oRegistro.sDuracion)).equals("000000")) {
                    pstmtAcu.setInt(4, 0);
                    pstmtAcu.setInt(5, 0);
                } else {
                    pstmtAcu.setInt(4, 1);
                    pstmtAcu.setString(5, oRegistro.sDuracion);
                }

                pstmtAcu.setDouble(6, oRegistro.dPrecio);

                // Llamada de datos
                if (Double.parseDouble(oRegistro.sDuracion2) > 0 && formatTime(new Integer(oRegistro.sDuracion)).equals("000000")) {
                    pstmtAcu.setString(7, oRegistro.sDuracion2);
                    pstmtAcu.setInt(8, 1);
                } else {
                    pstmtAcu.setInt(7, 0);
                    pstmtAcu.setInt(8, 0);
                }

                pstmtAcu.setString(9, sCodCarrier);

                pstmtAcu.executeUpdate();
                // System.out.println("ins22 " + ii);

            }
            return 1;

        } catch (SQLException a) {
            // a.printStackTrace();
            if (a.getErrorCode() == 1 && (a.getMessage().contains("RA_LLAMADA") || a.getMessage().contains("PK_LLAMADA"))) {
                return 2;
            }
            a.printStackTrace();
            System.out.println(oRegistro.sOrigen + ";" + oRegistro.sDestino + ";" + oRegistro.sFecha + ";" + oRegistro.sHora + ";"
                    + oRegistro.sDuracion + ";" + oRegistro.sDetalle + ";" + oRegistro.dPrecio + " " + a.getErrorCode());
            return 0; // Error
        }

    }

    public static final String formatTime(long secs) {

        return String.format("%02d%02d%02d", secs / 3600, (secs % 3600) / 60, secs % 60);
    }

    public static void main(String args[]) throws Exception {

        FtpCdrsXtraMasMovilAnoFilePalemDirecto2 oFtpCdrs = new FtpCdrsXtraMasMovilAnoFilePalemDirecto2();
        try {
            oFtpCdrs.getListing(args[0], args[1], args[2]);
        } catch (ArrayIndexOutOfBoundsException a) {
            // oFtpCdrs.getListing(args[0], null);
        }
    }
}
