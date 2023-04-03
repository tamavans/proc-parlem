package es.gossan.proc.parlem;

import java.io.IOException;
import java.security.cert.CertificateException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.TreeSet;
import java.util.Vector;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;
import org.json.simple.JSONObject;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Request.Builder;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import okhttp3.logging.HttpLoggingInterceptor.Level;

public class CambioClientesDWH {

    /*
     * This is very bad practice and should NOT be used in production.
     */

    private static OkHttpClient generateDefaultOkHttp() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder();
        try {
            // Create a trust manager that does not validate certificate chains
            final TrustManager[] trustAllCerts = new TrustManager[] { new X509TrustManager() {
                // @SuppressLint("TrustAllX509TrustManager")
                @Override
                public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
                }

                // @SuppressLint("TrustAllX509TrustManager")
                @Override
                public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
                }

                @Override
                public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                    return new java.security.cert.X509Certificate[] {};
                }
            } };

            // Install the all-trusting trust manager
            final SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            // Create an ssl socket factory with our all-trusting manager
            final SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();

            builder.sslSocketFactory(sslSocketFactory, (X509TrustManager) trustAllCerts[0]);
            builder.hostnameVerifier(new HostnameVerifier() {
                // @SuppressLint("BadHostnameVerifier")
                @Override
                public boolean verify(String hostname, SSLSession session) {
                    return true;
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(Level.BODY);

        builder.connectTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true);
        // return builder.addInterceptor(logging).build();
        return builder.build();

    }

    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pstmtSubscription = connOra.prepareStatement(
                    "select * from DWH_SUBSCRIPTION where   status_id in (3,7,10,2) and id_product not in ('501','502','504','505','506','508','510','513','525','526','530','531','573','574','575','5004','5025','5040')");
            PreparedStatement pstmtcustomer = connOra.prepareStatement("select * from DWH_CUSTOMER where id_customer=?");
            PreparedStatement pstmtAccount = connOra.prepareStatement("select * from DWH_ACCOUNT where id_account =? and id_billing_type=1");

            PreparedStatement pstmtAbos = connOra.prepareStatement(
                    "select * from CC_ABONADOS a where TXT_TERMiNaL=? and  fec_hasta is null and cod_sec in (select max(cod_sec) from cc_abonados b where b.cod_abonado=a.cod_abonado)");
            PreparedStatement psmtClis = connOra.prepareStatement(
                    "select * from CC_CLIENTES a where TXT_INDFISCAL=? and fec_baja is null and cod_sec in (select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");

            PreparedStatement psmtClisID = connOra.prepareStatement(
                    "select * from CC_CLIENTES a where COD_CLIENTE=? and fec_baja is null and cod_sec in (select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");

            PreparedStatement psmtCliEmp = connOra.prepareStatement(
                    "select * from CC_CLIENTES a where TXT_INDFISCAL=? and cod_cliente>=20000 and cod_cliente<30000 and fec_baja is null and cod_sec in (select max(cod_sec) from cc_clientes b where b.cod_cliente=a.cod_cliente)");

            PreparedStatement pstmtDir = connOra.prepareStatement(
                    "select * from cc_direccion_cliente a, cc_direccion b where cod_cliente=? and a.cod_direccion=b.cod_direccion and cod_tipo_direccion=4");

            PreparedStatement pstUpCC = connOra.prepareStatement("update cc_abonados set txt_terminal=TXT_TERMINAL||'migra1' where TXT_TERMiNAL=?");

            TreeSet<String> oC = new TreeSet<String>();
            DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

            // OkHttpClient client = new OkHttpClient.Builder().build();
            OkHttpClient client = generateDefaultOkHttp();
            Vector<String> oV = new Vector<String>();

            ResultSet rs = pstmtSubscription.executeQuery();
            while (rs.next()) {

                String msisdn = rs.getString("msisdn");
                pstmtAccount.setString(1, rs.getString("ID_ACCOUNT"));
                ResultSet rsAc = pstmtAccount.executeQuery();
                if (rsAc.next()) {

                    pstmtcustomer.setString(1, rsAc.getString("ID_CUSTOMER"));
                    ResultSet rsCus = pstmtcustomer.executeQuery();
                    if (rsCus.next()) {

                        String sNIFCIF = rsCus.getString("DOCUMENT_NUMBER");
                        // Busco la linea
                        pstmtAbos.setString(1, msisdn);
                        ResultSet rsAbos = pstmtAbos.executeQuery();
                        if (rsAbos.next()) {

                            int iCodClienteBD = rsAbos.getInt("cod_cliente");

                            psmtClisID.setInt(1, iCodClienteBD);
                            ResultSet rsCliID = psmtClisID.executeQuery();
                            if (rsCliID.next()) {

                                String sNIFCIFbd = rsCliID.getString("TXT_INDFISCAL");

                                int iCodCliente = 0;
                                psmtCliEmp.setString(1, sNIFCIF);
                                ResultSet rsClEmp = psmtCliEmp.executeQuery();
                                if (rsClEmp.next()) {
                                    iCodCliente = rsClEmp.getInt("COD_CLIENTE");
                                }
                                rsClEmp.close();

                                if (iCodCliente == 0 && !sNIFCIFbd.equals(sNIFCIF)) {
                                    psmtClis.setString(1, sNIFCIF);
                                    ResultSet rsClis = psmtClis.executeQuery();
                                    if (rsClis.next())
                                        iCodCliente = rsClis.getInt("COD_CLIENTE");

                                    rsClis.close();
                                }

                                if (iCodCliente > 0 && iCodCliente != iCodClienteBD) {
                                    System.out.println(rsAbos.getInt("cod_abonado") + ";" + "1;" + iCodCliente + ";" + sNIFCIF + ";" + iCodClienteBD
                                            + ";" + msisdn);

                                    // creamos la linea
                                    JSONObject oPrincipal = new JSONObject();

                                    JSONObject oCliente = new JSONObject();
                                    oCliente.put("id", iCodCliente);
                                    oPrincipal.put("cliente", oCliente);

                                    JSONObject oCiclo = new JSONObject();
                                    oCiclo.put("id", 1);
                                    oPrincipal.put("ciclo", oCiclo);

                                    oPrincipal.put("id", rsAbos.getInt("cod_abonado"));

                                    System.out.println(oPrincipal.toJSONString());
                                    Builder request3a = new Request.Builder().addHeader("Content-Type", "application/json; charset=UTF-8")
                                            .addHeader("Authorization", args[0]);
                                    RequestBody body1 = RequestBody.create(MediaType.parse("application/json"), oPrincipal.toJSONString());
                                    Request okRequesta = request3a.post(body1)
                                            .url("https://localhost:8083/be-gossan/api/app/cc/abonado/cambiarAbonoCliente").build();

                                    Call call = client.newCall(okRequesta);
                                    System.out.println("CALL " + call);
                                    Response response = call.execute();
                                    String sRespuesta = response.body().string();
                                    System.out.println("RES " + response.toString() + " # " + sRespuesta);
                                    if (response.code() != 200)
                                        oV.add(rs.getString("MSISDN") + ";" + sRespuesta);

                                }

                            }
                            rsCliID.close();

                        }
                    }
                    rsCus.close();
                }
                rsAc.close();
                // System.out.println(rs.getString("MSISDN") + ";" + rs.getString("PRODUCT_NAME") + ";" + sNIFCIF);

            }
            rs.close();

            for (int i = 0; i < oV.size(); i++) {
                String sResP = oV.get(i);
                String[] oZ = sResP.split(";");
                System.out.println(sResP);
                pstUpCC.setString(1, oZ[0]);
                pstUpCC.executeUpdate();

            }

        } catch (SQLException | IOException op) {
            op.printStackTrace();
        }
    }

}