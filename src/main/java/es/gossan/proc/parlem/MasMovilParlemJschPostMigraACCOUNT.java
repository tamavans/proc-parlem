package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

public class MasMovilParlemJschPostMigraACCOUNT {

    public static void main(String[] args) {

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String insertDWHAccount = "INSERT INTO DWH_ACCOUNT ( ID_ACCOUNT, ID_CUSTOMER, ID_RATOR_ACCOUNT, ACCOUNT_NR, ID_BILLING_TYPE,             BILLING_TYPE_NAME, AUTOMATIC_PREPAID_ID, AUTOMATIC_PREPAID_TYPE, DAY_OF_MONTH, RECHARGE_AMOUNT, SOLDE_LIMIT, SCORING, FORCED_SCORING,             INIT_DATE, END_DATE) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";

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

                                    System.out.println("DADAD " + out.getAbsolutePath());
                                    PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_ACCOUNT");
                                    oPrep.executeUpdate();
                                    oPrep.close();

                                    pstmtIns = connOra.prepareStatement(insertDWHAccount);

                                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                    BufferedReader brStdIn = new BufferedReader(isrStdIn);

                                    String s;
                                    while ((s = brStdIn.readLine()) != null) {
                                        String[] oZalma = null;
                                        oZalma = s.split("\\|");

                                        for (int i = 0; i < 15; i++) {
                                            // System.out.print(i + " " + oZalma[i]);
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