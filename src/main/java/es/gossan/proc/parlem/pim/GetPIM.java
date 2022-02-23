package es.gossan.proc.parlem.pim;

import java.io.IOException;
import java.security.cert.CertificateException;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import okhttp3.logging.HttpLoggingInterceptor.Level;

public class GetPIM {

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

        try {
            Connection conn;
            // OkHttpClient client = new OkHttpClient.Builder().build();
            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());

            conn = DriverManager.getConnection(args[0]);
            conn.setAutoCommit(true);

            OkHttpClient client = generateDefaultOkHttp();

            Request request3a = new Request.Builder().url(
                     //https://dev-api.parlem.com/catalog/api/companies/Parlem/trademarks/Parlem/languages/es/rates?onlyProductive=false&onlyActive=false&inWindow=false
                    "https://dev-api.parlem.com/catalog/api/companies/Parlem/trademarks/Parlem/languages/es/rates?onlyProductive=false&onlyActive=false&inWindow=false")
                    .addHeader("x-ParlemApiKey", "upJJQ/MAYN6xFW/TAwtlKCfhSxSdsjD5CA==").build();
   //         Request request3a = new Request.Builder().url(
    //                        "https://k-api.parlem.com/catalog/api/company/Parlem/trademark/Parlem/languages/es/rates?onlyProductive=false&onlyActive=false&inWindow=false")
     //               .addHeader("x-ParlemApiKey", "iYXPtNMw4CpFI0ofinTWVLsx9ywzEf0fYQ==").build();

            Response response = client.newCall(request3a).execute();

            PreparedStatement psG = conn.prepareStatement(
                    " SELECT  COD_PIM, COD_SERVICIO, COD_SERVICIO_PROMO,  FEC_DESDE, FEC_HASTA, IMP_SERVICIO,  IMP_SERVICIO_PROMO, IND_MONTO_PORCENTAJE, NUM_MESES_PROMO FROM PR_SERVICIO_PARLEM_PIM WHERE COD_PIM=?");

            PreparedStatement psIc = conn.prepareStatement(
                    " Insert into BI_CONCEPTOS (COD_CONCEPTO, TXT_CONCEPTO, COD_CONCEPTO_ORIG, TIP_CONCEPTO, COD_PRODUCTO, IND_DEBE,  COD_CTACONTABLE, COD_MODULO, IND_ACTIVO, IND_ADELANTADO, COD_CONCEPTO_COBROS,  IND_REDONDEO_FINAL, IND_SINPRORRATEO)  Values  (?, ?, ?, ?, 13, ?, 70000001, 3, 1, 0, ?, 2, 0)");
            PreparedStatement psSeqCon = conn.prepareStatement(" select BI_SEQ_CONCEPTO.nextval from dual");
            PreparedStatement psSeqSer = conn.prepareStatement(" select MK_SEQ_SERVICIO.nextval from dual");

            PreparedStatement psConGrs = conn.prepareStatement(
                    "Insert into BI_GRPSERVICIO_CONCEPTO  (COD_CONCEPTO, COD_SEC, FEC_DESDE, COD_GRPSERVICIO) Values (?, 1, TO_DATE('01/01/2016', 'DD/MM/YYYY'), 1)");

            PreparedStatement psServicio = conn.prepareStatement(
                    "Insert into MK_SERVICIOS (COD_CONCEPTO_CARGO, COD_CONCEPTO_DEVOLUCION, COD_CONCEPTO_DESCUENTO, COD_CONCEPTO_DEV_DESCUENTO, IND_FACTURACION,  TXT_SERVICIO, COD_PRODUCTO, IND_PROVISONABLE, IND_ACTIVO, COD_SERVICIO,   FEC_DESDE, IND_VISIBLE_FACTURA)  Values  (?, ?, ?, ?, 1,  ?, 3, 0, 1, ?,  TO_DATE('01/01/2020', 'DD/MM/YYYY'), 1)");

            PreparedStatement psPakServ = conn.prepareStatement(
                    "Insert into MK_PAQUETE_SERVICIO (IMP_PRECIO, IND_OPCIONAL, FEC_DESDE, COD_SERVICIO, COD_PAQUETE,  COD_SEC, NUM_CICLOS_FACT, IND_FACTURABLE, IND_VISIBLE) Values (?, 1, TO_DATE('01/01/2021', 'DD/MM/YYYY'), ?, 1001,  1, 1, 1, 0)");

            PreparedStatement psPR = conn.prepareStatement(
                    "INSERT INTO PR_SERVICIO_PARLEM_PIM ( COD_PIM, COD_SERVICIO, COD_SERVICIO_PROMO,   FEC_DESDE, FEC_HASTA, IMP_SERVICIO,   IMP_SERVICIO_PROMO, IND_MONTO_PORCENTAJE, NUM_MESES_PROMO)   VALUES ( ?, ?, null, ?,?, ?, null, null,null )");

            String sRespuesta = response.body().string();
            System.out.println("RES " + response.toString() + " # " + sRespuesta);

            JSONParser parser = new JSONParser();

            JSONArray msg = (JSONArray) parser.parse(sRespuesta);

            for (int i = 0; i < msg.size(); i++) {

                JSONObject o1 = (JSONObject) parser.parse(msg.get(i).toString());
                JSONObject oDisplay = (JSONObject) o1.get("display");
                System.out.println(oDisplay.get("pimBusinessKey"));

                String sPimCode = (String) oDisplay.get("pimBusinessKey");

                psG.setString(1, sPimCode);
                ResultSet rsG = psG.executeQuery();
                String sPIM = null;

                while (rsG.next())
                    sPIM = rsG.getString("COD_PIM");

                rsG.close();
                // Busco con el codigo en BD
                // si NO esta nada
                if (sPIM == null) {

                    // Damos de alta los conceptos -4
                    // Damos de alta bi_grpservicio_concepto
                    int iCodConceptoIni = 0;
                    JSONObject invoice = (JSONObject) o1.get("invoice");
                    JSONObject timeWindow = (JSONObject) o1.get("timeWindow");
                    JSONObject finalPrice = (JSONObject) o1.get("finalPrice");
                    String sNameProduct = (String) invoice.get("nameProduct");
                    Double oD1 = (Double) finalPrice.get("priceWithoutVATFinal");


                    SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
                    java.util.Date oDesde = null;
                    java.util.Date oHasta = null;
                    try {
                        System.out.println((String) timeWindow.get("startDate"));
                         oDesde = inputFormat.parse((String) timeWindow.get("startDate"));
                        oHasta = inputFormat.parse((String) timeWindow.get("endDate"));
                    }catch (java.text.ParseException o)
                    {

                    }

                    System.out.println(sNameProduct+" "+oD1+" "+oDesde+" "+oHasta);

                    if (sNameProduct != null && oD1 != null && oDesde != null && oHasta != null) {

                        for (int j = 0; j < 4; j++) {
                            ResultSet rsSeq = psSeqCon.executeQuery();
                            int iCodConcepto = 0;
                            while (rsSeq.next())
                                iCodConcepto = rsSeq.getInt(1);
                            rsSeq.close();

                            if (iCodConceptoIni == 0)
                                iCodConceptoIni = iCodConcepto;
                            psIc.setInt(1, iCodConcepto);


                            if (j == 0) {
                                psIc.setString(2, sNameProduct);
                                psIc.setNull(3, Types.INTEGER);
                                psIc.setInt(4, 3);
                                psIc.setInt(5, 1);
                                psIc.setInt(6, 1);
                            } else if (j == 1) {
                                psIc.setString(2, "Devolució " + sNameProduct);
                                psIc.setInt(3, iCodConceptoIni);
                                psIc.setInt(4, 3);
                                psIc.setInt(5, 0);
                                psIc.setInt(6, 3);
                            } else if (j == 2) {
                                psIc.setString(2, "Descompte " + sNameProduct);
                                psIc.setInt(3, iCodConceptoIni);
                                psIc.setInt(4, 2);
                                psIc.setInt(5, 0);
                                psIc.setInt(6, 3);
                            } else {
                                psIc.setString(2, "Dev. Descompte " + sNameProduct);
                                psIc.setInt(3, iCodConceptoIni);
                                psIc.setInt(4, 2);
                                psIc.setInt(5, 1);
                                psIc.setInt(6, 1);
                            }
                            psIc.executeUpdate();
                            psConGrs.setInt(1, iCodConcepto);
                            psConGrs.executeUpdate();
                        }

                        // Damos de alta el servicio
                        ResultSet rsSeq = psSeqSer.executeQuery();
                        int iCodServicio = 0;
                        while (rsSeq.next())
                            iCodServicio = rsSeq.getInt(1);
                        rsSeq.close();

                        // Dar de alta el mk_servicio
                        psServicio.setInt(1, iCodConceptoIni);
                        psServicio.setInt(2, iCodConceptoIni + 1);
                        psServicio.setInt(3, iCodConceptoIni + 2);
                        psServicio.setInt(4, iCodConceptoIni + 3);
                        psServicio.setString(5, sNameProduct);
                        psServicio.setInt(6, iCodServicio);
                        psServicio.executeUpdate();

                        // Damos de alta mk_paquete_Servicio



                        psPakServ.setDouble(1, oD1);
                        psPakServ.setInt(2, iCodServicio);
                        psPakServ.executeUpdate();

                        // Damos de alta el registro PR
                        psPR.setString(1, sPimCode);
                        psPR.setInt(2, iCodServicio);

                         psPR.setDate(3, new java.sql.Date(oDesde.getTime()));
                         psPR.setDate(4, new java.sql.Date(oHasta.getTime()));

                        psPR.setDouble(5, oD1);
                        psPR.executeUpdate();
                    }
                }

            }
        } catch (IOException  | SQLException | ParseException op ) {
            op.printStackTrace();
        }
    }

}