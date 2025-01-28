package es.gossan.proc.parlem.netsuite;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

import es.gossan.proc.parlem.energia.GosException;
import es.gossan.utils.CSVWriter;

public class Netsuite {

    private static final String MESSAGE_PARAMETRO_OBLIGATORIO = "El parámetro %s es obligatorio";

    private static final String PARAM_PROC_PARLEM_NETSUITE_ULTIMA_EJECUCION_CLIENTES = "PROC_PARLEM_NETSUITE_ULTIMA_EJECUCION_CLIENTES";
    private static final String PARAM_PROC_PARLEM_NETSUITE_EMPRESAS = "PROC_PARLEM_NETSUITE_EMPRESAS";
    private static final String PARAM_PROC_PARLEM_NETSUITE_SUBSIDIARIAS = "PROC_PARLEM_NETSUITE_SUBSUDIARIAS";
    private static final String PARAM_PROC_PARLEM_NETSUITE_FORMAS_PAGO = "PROC_PARLEM_NETSUITE_FORMAS_PAGO";
    private static final String PARAM_PROC_PARLEM_NETSUITE_SFTP_HOST = "PROC_PARLEM_NETSUITE_SFTP_HOST";
    private static final String PARAM_PROC_PARLEM_NETSUITE_SFTP_PORT = "PROC_PARLEM_NETSUITE_SFTP_PORT";
    private static final String PARAM_PROC_PARLEM_NETSUITE_SFTP_USER = "PROC_PARLEM_NETSUITE_SFTP_USER";
    private static final String PARAM_PROC_PARLEM_NETSUITE_SFTP_PASS = "PROC_PARLEM_NETSUITE_SFTP_PASS";
    private static final String PARAM_PROC_PARLEM_NETSUITE_SFTP_UPLOAD_FOLDER = "PROC_PARLEM_NETSUITE_SFTP_UPLOAD_FOLDER";

    private static final String DEFAULT_FEC_DESDE_EPOCH = "946684800000";
    private static final int DEFAULT_D_COD_TIPO_DIRECCION = 2;
    private static final String CUSTOMER_TAX_ITEM_VALUE = "6";
    private static final String CUSTOMER_DEFAIULT_RECEIVABLES_ACCOUNT_VALUE = "482";
    private static final String CUSTOMER_TERMS_VALUE = "9";
    private static final String CUSTOMER_BLANK_VALUE = "";
    private static final String CUSTOMER_CURRENCY_VALUE = "\u20AC"; // €

    Map<String, String> mapEmpresas;
    Map<String, String> mapSubsidiarias;
    Map<String, String> mapFormasPago;

    private Connection connection;
    private String fecDesde;
    private String fecHasta;

    private ChannelSftp sftpChannel;
    private Session session;
    private String host;
    private int port;
    private String user;
    private String pass;
    private String uploadFolder;

    private Netsuite(Connection connection) {
        this.connection = connection;
    }

    public static void main(String[] args) {
        try {
            String connectionString = null;
            try {
                System.out.println("Obteniendo parámetro connectionString para la cadena de conexión"); // NOSONAR
                connectionString = args[0];
            } catch (ArrayIndexOutOfBoundsException a) {
                System.out.println("Falta parámetro [0] connectionString para la cadena de conexión"); // NOSONAR
            }

            if (StringUtils.isNotBlank(connectionString)) {

                try (Connection connection = DriverManager.getConnection(connectionString)) {
                    System.out.println("Realizando conexión con la base de datos"); // NOSONAR
                    connection.setAutoCommit(true);
                    new Netsuite(connection).ejecucion();
                } catch (SQLException e) {
                    System.out.println("Error al conectar con la base de datos"); // NOSONAR
                    e.printStackTrace();
                }

            } else {
                System.out.println("El parámetro connectionString está en blanco"); // NOSONAR
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void ejecucion() throws GosException, IOException {

        System.out.println("Inicio del proceso NETSUITE"); // NOSONAR
        System.out.println("Recuperando parámetros de configuración"); // NOSONAR

        setParamMapEmpresas();
        setParamMapSubsidiarias();
        setParamMapFormasPago();
        setParamSftpHost();
        setParamSftpPort();
        setParamSftpUser();
        setParamSftpPass();
        setParamSftpUploadFolder();

        customers();
    }

    private void customers() throws GosException, IOException {
        System.out.println("Inicio del proceso de exportación de CUSTOMERS"); // NOSONAR

        StringWriter stringWriter = new StringWriter(); //

        setFecDesde();
        setFecHasta();

        System.out.println("Obteniendo clientes"); // NOSONAR

        String sql = "SELECT C.COD_CLIENTE, C.COD_PASS_TOKEN, C.COD_TIPINDFISCAL, C.TXT_NOMBRE, C.TXT_APELLIDO || ' ' || C.TXT_LAST_APELLIDO AS LAST_NAME, ";
        sql += "C.TXT_INDFISCAL, C.FEC_BAJA, C.TXT_EMAIL, NS.COD_EMPRESA, P.TXT_PAIS, L.TXT_LOCALIDAD, PR.TXT_PROVINCIA, D.COD_POSTAL, D.TXT_CALLE, ";
        sql += "E.TXT_RAZON_SOCIAL, C.TXT_NUMFORMATOPAGO, C.TXT_NUMTELF1, C.TXT_NUMTELF2, C.IND_FORMAPAGO ";
        sql += "FROM CC_CLIENTES C ";
        sql += "INNER JOIN BI_NUM_SERIE NS ON C.COD_NUM_SERIE = NS.ID ";
        sql += "INNER JOIN CC_DIRECCION_CLIENTE DC ON C.COD_CLIENTE = DC.COD_CLIENTE ";
        sql += "INNER JOIN CC_DIRECCION D ON DC.COD_DIRECCION = D.COD_DIRECCION ";
        sql += "INNER JOIN BI_EMPRESA E ON NS.COD_EMPRESA = E.COD_EMPRESA ";
        sql += "INNER JOIN GE_PAIS P ON D.COD_PAIS = P.COD_PAIS ";
        sql += "INNER JOIN GE_LOCALIDAD L ON D.COD_LOCALIDAD = L.COD_LOCALIDAD ";
        sql += "INNER JOIN GE_PROVINCIA PR ON D.COD_PROVINCIA = PR.COD_PROVINCIA ";
        sql += "WHERE C.COD_SEC = (SELECT MAX (C_.COD_SEC) FROM CC_CLIENTES C_ WHERE C_.COD_CLIENTE = C.COD_CLIENTE FETCH FIRST 1 ROW ONLY) ";
        sql += "AND (C.COD_PASS_TOKEN IS NULL OR (C.COD_PASS_TOKEN > ? AND C.COD_PASS_TOKEN <= ?)) ";
        sql += "AND D.COD_TIPO_DIRECCION = ? ";
        sql += "ORDER BY C.COD_CLIENTE ASC ";

        try ( //
                PreparedStatement ps = connection.prepareStatement(sql); //
                CSVWriter csvWriter = new CSVWriter(stringWriter, ';', CSVWriter.NO_QUOTE_CHARACTER, CSVWriter.DEFAULT_ESCAPE_CHARACTER, "\r\n") //
        ) {
            ps.setString(1, fecDesde);
            ps.setString(2, fecHasta);
            ps.setInt(3, DEFAULT_D_COD_TIPO_DIRECCION);

            ResultSet rs = ps.executeQuery();

            System.out.println("Escribiendo CSV clientes"); // NOSONAR
            String[] cabecera = writeCSVHedaerCliente();
            csvWriter.writeNext(cabecera);

            System.out.println("Escribiendo filas"); // NOSONAR

            while (rs.next()) {
                String[] fila = writeCSVRowCliente(rs);
                csvWriter.writeNext(fila);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        String contenido = stringWriter.toString();
        String fileName = formatFileName("Customers");
        upload(contenido, fileName, uploadFolder);
        updateFecDesde();
    }

    private void setFecDesde() {
        fecDesde = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_ULTIMA_EJECUCION_CLIENTES);
        if (fecDesde.isEmpty()) {
            fecDesde = DEFAULT_FEC_DESDE_EPOCH;
        }
        System.out.println("Set Fec Desde: " + fecDesde); // NOSONAR
    }

    private void setFecHasta() {
        long epochTime = Instant.now().toEpochMilli();
        fecHasta = Long.toString(epochTime);
        System.out.println("Set Fec Hasta: " + fecHasta); // NOSONAR
    }

    private String[] writeCSVHedaerCliente() {
        System.out.println("Escribiendo cabecera"); // NOSONAR
        String[] cabecera = new String[24];
        cabecera[0] = "COMPANY";
        cabecera[1] = "Customer External ID / gosan id";
        cabecera[2] = "Customer : Primary Subsidiary (Req)";
        cabecera[3] = "Customer : Individual (Req)";
        cabecera[4] = "Customer : Category";
        cabecera[5] = "Customer : First Name";
        cabecera[6] = "Customer : Last Name";
        cabecera[7] = "Customer : Company name";
        cabecera[8] = "Customer : Tax Reg. Number";
        cabecera[9] = "Customer : Tax Item";
        cabecera[10] = "Customer : Default Receivables Account";
        cabecera[11] = "Customer : Status (Req)";
        cabecera[12] = "Customer : Payment method (Default)";
        cabecera[13] = "Terms";
        cabecera[14] = "Customer : Currency";
        cabecera[15] = "Bank name (ara mateix es calcula automàtic i la dada no està a gossan)";
        cabecera[16] = "IBAN";
        cabecera[17] = "Phone";
        cabecera[18] = "Email";
        cabecera[19] = "Customer : Address 1 Country (Req)";
        cabecera[20] = "Customer : Address 1 City";
        cabecera[21] = "Customer : Address 1 State";
        cabecera[22] = "Customer : Address 1 Zip";
        cabecera[23] = "Customer : Address";
        return cabecera;
    }

    private String[] writeCSVRowCliente(ResultSet rs) throws SQLException {
        String[] fila = new String[24];
        fila[0] = mapEmpresas.get(rs.getString("COD_EMPRESA"));
        fila[1] = rs.getString("COD_CLIENTE");
        fila[2] = mapSubsidiarias.get(rs.getString("COD_EMPRESA"));
        fila[3] = rs.getInt("COD_TIPINDFISCAL") == 2 ? "F" : "T";
        fila[4] = rs.getInt("COD_TIPINDFISCAL") == 2 ? "Empresa" : "Residencial";
        fila[5] = cleanCSVCell(rs.getString("TXT_NOMBRE"));
        fila[6] = rs.getString("LAST_NAME");
        fila[7] = rs.getString("TXT_RAZON_SOCIAL");
        fila[8] = rs.getString("TXT_INDFISCAL");
        fila[9] = CUSTOMER_TAX_ITEM_VALUE;
        fila[10] = CUSTOMER_DEFAIULT_RECEIVABLES_ACCOUNT_VALUE;
        fila[11] = rs.getDate("FEC_BAJA") != null ? "CUSTOMER-Lost Customer" : "CUSTOMER-Closed Won";
        fila[12] = mapFormasPago.get(rs.getString("IND_FORMAPAGO"));
        fila[13] = CUSTOMER_TERMS_VALUE;
        fila[14] = CUSTOMER_CURRENCY_VALUE;
        fila[15] = CUSTOMER_BLANK_VALUE;
        fila[16] = rs.getString("TXT_NUMFORMATOPAGO");
        fila[17] = !StringUtils.isEmpty(rs.getString("TXT_NUMTELF1")) ? rs.getString("TXT_NUMTELF1") : rs.getString("TXT_NUMTELF2");
        fila[18] = rs.getString("TXT_EMAIL");
        fila[19] = rs.getString("TXT_PAIS");
        fila[20] = rs.getString("TXT_LOCALIDAD");
        fila[21] = rs.getString("TXT_PROVINCIA");
        fila[22] = rs.getString("COD_POSTAL");
        fila[23] = cleanCSVCell(rs.getString("TXT_CALLE"));
        return fila;
    }

    private String cleanCSVCell(String celda) {
        return celda.replaceAll("[\\n\\r]+", " ").trim();
    }

    public void upload(String content, String fileName, String uploadFolder) throws GosException {
        try {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(content.getBytes());
            connect();
            System.out.println("Subiendo archivo " + fileName); // NOSONAR
            sftpChannel.cd(uploadFolder);
            sftpChannel.put(inputStream, fileName);
            disconnect();
        } catch (Exception e) {
            throw new GosException("Error al cargar el contenido en el servidor SFTP", e);
        }
    }

    public void connect() throws GosException {
        try {
            JSch jsch = new JSch();

            session = jsch.getSession(user, host, port);
            session.setPassword(pass);
            session.setConfig("StrictHostKeyChecking", "no");
            session.setConfig("PreferredAuthentications", "publickey,keyboard-interactive,password,gssapi-with-mic");

            System.out.println("Estableciendo conexión"); // NOSONAR
            session.connect();
            System.out.println("Conexión establecida"); // NOSONAR

            sftpChannel = (ChannelSftp) session.openChannel("sftp");

            sftpChannel.connect();
        } catch (Exception e) {
            throw new GosException(String.format("Error de conexión. Servidor: %s; Puerto: %d; Usuario: %s", host, port, user), e);
        }
    }

    public void disconnect() {
        System.out.println("Desconexión FTP"); // NOSONAR
        if (sftpChannel != null) {
            sftpChannel.disconnect();
        }

        if (session != null) {
            session.disconnect();
        }
    }

    public static String formatFileName(String fileName) {
        return fileName + "_" + Instant.now().toEpochMilli() + ".csv";
    }

    private void updateFecDesde() {
        System.out.println("Update Fec Desde: " + fecHasta); // NOSONAR

        String sql = "MERGE INTO GS_PARAM dest ";
        sql += "USING (SELECT 'PROC_PARLEM_NETSUITE_ULTIMA_EJECUCION_CLIENTES' AS ID, ? AS VALUE FROM DUAL) src ";
        sql += "ON (dest.ID = src.ID) ";
        sql += "WHEN MATCHED THEN ";
        sql += "   UPDATE SET dest.VALUE = src.VALUE ";
        sql += "WHEN NOT MATCHED THEN ";
        sql += "   INSERT (ID, VALUE) VALUES (src.ID, src.VALUE)";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fecHasta);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static Map<String, String> parseStringToMap(String inputString) {
        Map<String, String> resultMap = new HashMap<>();
        String[] keyValuePairs = inputString.split(",");
        for (String pair : keyValuePairs) {
            String[] parts = pair.split("=");
            resultMap.put(parts[0], parts[1]);
        }
        return resultMap;
    }

    private String buscarParametro(String paramName) {
        String param = "";
        String sql = "SELECT VALUE FROM GS_PARAM WHERE ID = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, paramName);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                param = rs.getString("VALUE");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return param;
    }

    private void setParamMapEmpresas() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_EMPRESAS);

        if (StringUtils.isBlank(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_EMPRESAS));
        }

        mapEmpresas = parseStringToMap(param);
    }

    private void setParamMapSubsidiarias() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_SUBSIDIARIAS);

        if (StringUtils.isBlank(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_SUBSIDIARIAS));
        }

        mapSubsidiarias = parseStringToMap(param);
    }

    private void setParamMapFormasPago() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_FORMAS_PAGO);

        if (StringUtils.isBlank(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_FORMAS_PAGO));
        }

        mapFormasPago = parseStringToMap(param);
    }

    private void setParamSftpHost() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_SFTP_HOST);

        if (StringUtils.isEmpty(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_SFTP_HOST));
        }

        host = param;
    }

    private void setParamSftpPort() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_SFTP_PORT);

        if (StringUtils.isEmpty(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_SFTP_PORT));
        }

        port = Integer.parseInt(param);
    }

    private void setParamSftpUser() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_SFTP_USER);

        if (StringUtils.isEmpty(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_SFTP_USER));
        }

        user = param;
    }

    private void setParamSftpPass() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_SFTP_PASS);

        if (StringUtils.isEmpty(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_SFTP_PASS));
        }

        pass = param;
    }

    private void setParamSftpUploadFolder() throws GosException {
        String param = buscarParametro(PARAM_PROC_PARLEM_NETSUITE_SFTP_UPLOAD_FOLDER);

        if (StringUtils.isEmpty(param)) {
            throw new GosException(String.format(MESSAGE_PARAMETRO_OBLIGATORIO, PARAM_PROC_PARLEM_NETSUITE_SFTP_UPLOAD_FOLDER));
        }

        uploadFolder = param;
    }
}
