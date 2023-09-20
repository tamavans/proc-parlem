package es.gossan.proc.parlem;

import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class MasMovilParlemJschBAJAS {

    private static final String LF = "\n";
    private static final String COLUMNA_MSISDN = "MSISDN";
    private static final String COLUMNA_COD_ABONADO = "COD_ABONADO";
    private static final String COLUMNA_COD_CLIENTE = "COD_CLIENTE";

    public static void main(String[] args) {
        DateTime fechaDesdeAplicarBaja;

        try {
            fechaDesdeAplicarBaja = DateTimeFormat.forPattern("yyyy-MM-dd HH:mm:ss").parseDateTime(args[0] + " 00:00:00");
        } catch (UnsupportedOperationException | IllegalArgumentException e) {
            System.out.print("El formato del parámetro [0] fecha-desde-aplicar-baja es yyyy-MM-dd");
            return;
        } catch (Exception e) {
            System.out.print("Falta parámetro [0] fecha-desde-aplicar-baja con formato yyyy-MM-dd");
            return;
        }

        try {
            String strConexion = "jdbc:oracle:thin:PARLEM/PARLEM@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            String pathLogFile = "/home/gossan/DWH/logs/MasMovilParlemJschBAJAS_" + new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss").format(new Date());

            try (Writer writer = new OutputStreamWriter(new FileOutputStream(pathLogFile), StandardCharsets.UTF_8)) {

                DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());

                try (Connection conexion = DriverManager.getConnection(strConexion)) {

                    conexion.setAutoCommit(true);

                    try (PreparedStatement psBajasDWH = conexion.prepareStatement(
                            "SELECT * FROM DWH_SUBSCRIPTION WHERE INIT_DATE IS NOT NULL AND LEAVING_REASON != 'Migracion Massiva De Contrato' AND LEAVING_REASON != 'Migracion De Contrato' AND LEAVING_REASON != 'Cambio Domicilio' AND TO_DATE (END_DATE, 'DD/MM/YYYY HH24:MI:SS') > TO_DATE ('01/03/2021', 'DD/MM/YYYY') AND ID_PRODUCT NOT IN ('5004', '5025', '5040') AND LEAVING_REASON != 'Migracion Tecnologia'");

                            PreparedStatement psControlBajasDWH = conexion.prepareStatement(
                                    "select * from DWH_SUBSCRIPTION where msisdn=? and  status_id in (7,3,10) and id_product not in ('501','502','504','505','506','508','510','513','525','526','530','531','573','574','575','5004','5025','5040')");

                            PreparedStatement psFindAbonadoGossan = conexion.prepareStatement(
                                    "select * from CC_ABONADOS a where COD_PAQUETE NOT IN (10093,10097,50000,50001,50002,50005,50006,50007,50008,70013,70052,70033,60001,70000,70032,70028,70025,50009,70035,70048,70023,70003,70005,70018,70027,70017,70034,70008,70030,70047,70037,70007,70038,70050,60002,70002,60003,60004,70009,70020,60005,70026,70010,70012,70016,70045,70044,70046,70040,70019,70014,60006,70004,70006,70029,70036,70011,70053,70021,70031,50017,50012,50013,50016,50015,50014,50011,50018,70024,70015) AND TXT_TERMiNaL=? and fec_instalacion is not null and fec_hasta is null and cod_sec in (select max(cod_sec) from cc_abonados b where b.cod_abonado=a.cod_abonado)");

                            PreparedStatement psUpdateCcAbonadoServicio = conexion.prepareStatement(
                                    "update CC_ABONADO_servicio set fec_hasta =?,fec_baja=?   where fec_hasta is null and cod_abonado=?");

                            PreparedStatement psUpdateBiAbonadoServicio = conexion
                                    .prepareStatement("update BI_ABONADOservicio set fec_hasta =?   where fec_hasta is null and cod_abonado=?");

                            PreparedStatement psUpdateCcAbonados = conexion.prepareStatement(
                                    "update CC_abonados set txt_OBSERVACIONES=txt_OBSERVACIONES||' :AJARA:' , fec_hasta=?, fec_baja=?  where fec_hasta is null and cod_abonado=?");

                            PreparedStatement psUpdateBiAbonados = conexion.prepareStatement(
                                    "update BI_abonados set  fec_hasta=?,ind_actuacion=2  where fec_hasta is null and cod_abonado=?");) {

                        DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

                        try (ResultSet rsBajasDWH = psBajasDWH.executeQuery();) {

                            while (rsBajasDWH.next()) {

                                psFindAbonadoGossan.setString(1, rsBajasDWH.getString(COLUMNA_MSISDN));

                                try (ResultSet rsFindAbonadoGossan = psFindAbonadoGossan.executeQuery();) {

                                    if (rsFindAbonadoGossan.next()) {

                                        psControlBajasDWH.setString(1, rsBajasDWH.getString(COLUMNA_MSISDN));

                                        boolean realizarBaja = false;

                                        try (ResultSet rsControlBajaDWH = psControlBajasDWH.executeQuery();) {
                                            realizarBaja = !rsControlBajaDWH.next();
                                        }

                                        DateTime fechaBaja = fmt.parseDateTime(rsBajasDWH.getString("END_DATE"));

                                        if (realizarBaja) {
                                            realizarBaja = fechaBaja.getMillis() >= fechaDesdeAplicarBaja.getMillis();
                                        }

                                        if (realizarBaja) {

                                            psUpdateCcAbonadoServicio.setTimestamp(1, new Timestamp(fechaBaja.getMillis()));
                                            psUpdateCcAbonadoServicio.setTimestamp(2, new Timestamp(fechaBaja.getMillis()));
                                            psUpdateCcAbonadoServicio.setLong(3, rsFindAbonadoGossan.getLong(COLUMNA_COD_ABONADO));
                                            psUpdateCcAbonadoServicio.executeUpdate();

                                            psUpdateBiAbonadoServicio.setTimestamp(1, new Timestamp(fechaBaja.getMillis()));
                                            psUpdateBiAbonadoServicio.setLong(2, rsFindAbonadoGossan.getLong(COLUMNA_COD_ABONADO));
                                            psUpdateBiAbonadoServicio.executeUpdate();

                                            psUpdateCcAbonados.setTimestamp(1, new Timestamp(fechaBaja.getMillis()));
                                            psUpdateCcAbonados.setTimestamp(2, new Timestamp(fechaBaja.getMillis()));
                                            psUpdateCcAbonados.setLong(3, rsFindAbonadoGossan.getLong(COLUMNA_COD_ABONADO));
                                            psUpdateCcAbonados.executeUpdate();

                                            psUpdateBiAbonados.setTimestamp(1, new Timestamp(fechaBaja.getMillis()));
                                            psUpdateBiAbonados.setLong(2, rsFindAbonadoGossan.getLong(COLUMNA_COD_ABONADO));
                                            psUpdateBiAbonados.executeUpdate();

                                            String log = String.format("Baja línea %s, cliente %s, abonado %s", rsBajasDWH.getString(COLUMNA_MSISDN),
                                                    rsFindAbonadoGossan.getString(COLUMNA_COD_CLIENTE),
                                                    rsFindAbonadoGossan.getString(COLUMNA_COD_ABONADO));

                                            System.out.println(log);

                                            writer.write(log);
                                            writer.write(LF);

                                            insertMessageBajaAbonado(conexion, rsFindAbonadoGossan.getLong(COLUMNA_COD_ABONADO));
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception op) {
            op.printStackTrace();
        }
    }

    private static void insertMessageBajaAbonado(Connection connection, long codAbonado) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO MQ_MESSAGES (ID, QUEUE, MESSAGE, STATUS, DATE_IN, COD_EX) VALUES (MQ_SEQ_MESSAGES.NEXTVAL, 11, '{\"codAbonado\":"
                        + codAbonado + "}', 0, SYSDATE, 0)")) {
            ps.executeUpdate();
        }
    }
}