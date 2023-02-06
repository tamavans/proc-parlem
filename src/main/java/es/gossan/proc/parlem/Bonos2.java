package es.gossan.proc.parlem;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;

public class Bonos2 {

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

    public static void main(String[] args) {
        try {
            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());

            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";
            int codPeriodo = Integer.parseInt(args[0]);

            try (Connection connection = DriverManager.getConnection(strConexionOra)) {

                connection.setAutoCommit(true);

                Periodo periodo = findPeriodo(codPeriodo, connection);

                if (periodo != null) {
                    try (PreparedStatement psAbonados = connection.prepareStatement(
                            "SELECT * FROM BI_ABONADOS a WHERE txt_TERMINAL=? and cod_sec=(select max(cod_sec) from bi_Abonados b where b.cod_Abonado=a.cod_Abonado) and (fec_hasta is null or FEC_HASTA >= ? and FEC_HASTA < ?)")) {

                        try (PreparedStatement psInsertCargos = connection.prepareStatement(
                                "Insert into BI_CARGOS   (NUM_EJECUCION, NUM_CARGO, COD_CLIENTE, COD_ABONADO,     COD_MODULO, NUM_UNIDADES, IMP_CARGO, FEC_CARGOS, NUM_FACTINTERNO, NOM_USUARORA, IND_FACTURABLE, IND_DEBE, TXT_CONCEPTO,COD_PERIODO,COD_CONCEPTO,DWH_ID_CREDIT_DEBIT)  Values    (BI_SEQ_NUM_EJECUCION.nextval, 1, ?, ?,     6, 1, ?, SYSDATE, 0, 'GOSSANBOLSAS2', 1, ?, ?, ?, ?,?)")) {

                            try (PreparedStatement psFees = connection.prepareStatement(
                                    "select * from DWH_FEES where  (movement_type in (71,83,70,232,206,273,32,124) or movement_description like 'SVA%') and to_Date(movement_date,'YYYY-MM-DD HH24:MI:SS')>=? and  to_Date(movement_date,'YYYY-MM-DD HH24:MI:SS')<?")) {

                                psFees.setDate(1, new java.sql.Date(periodo.getFecDesde().getTime()));
                                psFees.setDate(2, new java.sql.Date(periodo.getFecHasta().getTime()));

                                try (ResultSet rsFees = psFees.executeQuery()) {

                                    while (rsFees.next()) {
                                        System.out.println(rsFees.getString("id_subscripcion"));

                                        String sTerminal = findMsisdn(rsFees.getString("id_subscripcion"), connection);

                                        System.out.println(sTerminal);

                                        psAbonados.setString(1, sTerminal);
                                        psAbonados.setDate(2, new java.sql.Date(periodo.getFecDesde().getTime()));
                                        psAbonados.setDate(3, new java.sql.Date(periodo.getFecHasta().getTime()));

                                        try (ResultSet rsAbonado = psAbonados.executeQuery()) {

                                            if (rsAbonado.next()) {
                                                System.out.println("ABO ENC");
                                                psInsertCargos.setString(1, rsAbonado.getString("COD_cliente"));
                                                psInsertCargos.setString(2, rsAbonado.getString("COD_ABONADO"));
                                                Double oD = new Double(rsFees.getString("LIQUID_MONEY").replace(",", "."));

                                                psInsertCargos.setDouble(3, oD.doubleValue());
                                                String sMov = "";
                                                if (rsFees.getString("movement_type").equals("234")
                                                        || (rsFees.getString("movement_type").equals("240")
                                                                && rsFees.getString("movement_description").equals("SVA IP FIJA"))) {

                                                    double oFactor = ((oD.doubleValue() * 100) / 12);

                                                    // Cliente con CIF o con NIF, hay 14,049586776859504 para residenciales
                                                    double precio = ((oFactor * 14.049586) / 100);

                                                    if (findCodTipIndFiscal(rsAbonado.getLong("COD_cliente"), connection) == 2) {
                                                        precio = ((oFactor * 21.4876) / 100);
                                                    }

                                                    psInsertCargos.setDouble(3, precio);

                                                    sMov = rsFees.getString("movement_description").replace("SVA IP FIJA", "Servei IP Fixa");
                                                } else if (rsFees.getString("movement_type").equals("206")
                                                        || rsFees.getString("movement_type").equals("232")
                                                        || rsFees.getString("movement_type").equals("70")
                                                        || rsFees.getString("movement_type").equals("83")
                                                        || rsFees.getString("movement_type").equals("71")) {
                                                    sMov = "Duplicat de SIM";
                                                } else if (rsFees.getString("movement_type").equals("124")
                                                        || rsFees.getString("movement_type").equals("32")) {
                                                    sMov = rsFees.getString("movement_description");
                                                } else {
                                                    sMov = "BONO EXTRA TRUCADES FIX A MÒBIL";
                                                }

                                                psInsertCargos.setInt(4, 1);
                                                psInsertCargos.setString(5, sMov);
                                                psInsertCargos.setInt(6, codPeriodo);
                                                psInsertCargos.setInt(7, 1000);

                                                if (rsFees.getInt("movement_type") == 32 || rsFees.getInt("movement_type") == 124)
                                                    psInsertCargos.setInt(7, 1001);

                                                psInsertCargos.setString(8, rsFees.getString("id_FEE"));

                                                System.out.println("Insert");

                                                psInsertCargos.executeUpdate();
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
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String findMsisdn(String idSubscripcion, Connection connection) throws SQLException {
        String msisdn = null;

        try (PreparedStatement ps = connection
                .prepareStatement("select * from dwh_subscription where id_subscripcion=?  and end_date is null and init_date is not null ")) {

            ps.setString(1, idSubscripcion);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    msisdn = rs.getString("msisdn");
                }
            }
        }

        if (msisdn == null) {
            try (PreparedStatement ps = connection
                    .prepareStatement("select * from dwh_subscription where id_subscripcion=?  and end_date is not null ")) {

                ps.setString(1, idSubscripcion);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        msisdn = rs.getString("msisdn");
                    }
                }
            }
        }

        return msisdn;
    }

    private static int findCodTipIndFiscal(long codCliente, Connection connection) throws SQLException {
        int codTipIndFiscal = 0;

        try (PreparedStatement ps = connection.prepareStatement(
                "select * from cc_clientes a where cod_cliente=?  and cod_sec=(select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)")) {

            ps.setLong(1, codCliente);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    codTipIndFiscal = rs.getInt("COD_TIPINDFISCAL");
                }
            }
        }

        return codTipIndFiscal;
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
}