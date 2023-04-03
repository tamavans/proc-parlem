package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

public class MasMovilParlemJschPostMigraSUBSCRIBERS {

    public static void main(String[] args) {

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String insertDWHSubs = "INSERT INTO DWH_SUBSCRIPTION (   ID_SUBSCRIPCION, ID_RATOR_SUBSCRIPTION, ID_ACCOUNT,    ICCID, ID_PRODUCT, PRODUCT_NAME,    MSISDN, DONOR_OPERATOR, ID_ORIGIN,    ORIGIN_NAME, INSTALL_DATE, INIT_DATE,    END_DATE, STATUS_ID, STATUS_NAME,    ID_DEALER, ID_SHOP, USER_ID_CUSTOMER,    EXTRACTION_DATE, SELL_DATE, LEAVING_REASON,    MOBILEOPERATORID, RESELLER) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";

            PreparedStatement pstmtIns;

            // SshParameters params = new SshParameters("62.175.230.3","gossan","54gossan45");
            // SshParameters params = new SshParameters("127.0.0.1","agossan","agossan2012");

            {

                {

                    {

                        {

                            {
                                File out = new File("/home/gossan/DWH/test/" + args[0]);

                                {

                                    PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_SUBSCRIPTION");
                                    oPrep.executeUpdate();
                                    oPrep.close();
                                    pstmtIns = connOra.prepareStatement(insertDWHSubs);

                                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                    BufferedReader brStdIn = new BufferedReader(isrStdIn);

                                    String s;
                                    while ((s = brStdIn.readLine()) != null) {
                                        String[] oZalma = null;
                                        oZalma = s.split("\\|");

                                        for (int i = 0; i < oZalma.length; i++) {
                                            pstmtIns.setString(i + 1, oZalma[i]);
                                        }

                                        pstmtIns.executeUpdate();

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

}