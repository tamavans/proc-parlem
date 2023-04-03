package es.gossan.proc.parlem;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

public class MasMovilParlemJschPostMigraFEES {

    public static void main(String[] args) {

        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            PreparedStatement pstmtIns;
            pstmtIns = connOra.prepareStatement(
                    "INSERT INTO DWH_FEES (   ID_FEE, ID_CREDIT_DEBIT, ID_SUBSCRIPCION,    FEE_TYPE, LIQUID_MONEY, TAX_MONEY,    TAX_TYPE, TOTAL_MONEY, MOVEMENT_DATE,    SEND_DATE, MOVEMENT_TYPE, MOVEMENT_NAME,    MOVEMENT_DESCRIPTION, USER_SYSTEM_ID, USER_LOGIN,    EXTRACTION_DATE, MOBILEOPERATORID) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )");

            // SshParameters params = new SshParameters("62.175.230.3","gossan","54gossan45");
            // SshParameters params = new SshParameters("127.0.0.1","agossan","agossan2012");

            {

                {

                    {

                        {

                            {
                                File out = new File("/home/gossan/DWH/test/" + args[0]);

                                {
                                    DateTimeFormatter formatter = DateTimeFormat.forPattern("yyyy-MM-dd HH:mm:ss");
                                    DateTime oFNow = new DateTime().minusMonths(2);


                                    PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_FEES");
                                    oPrep.executeUpdate();
                                    oPrep.close();

                                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                    BufferedReader brStdIn = new BufferedReader(isrStdIn);

                                    String s;
                                    while ((s = brStdIn.readLine()) != null) {
                                        String[] oZalma = null;
                                        oZalma = s.split("\\|");
                                        //System.out.println(oZalma.length + " " + s);
                                        for (int i = 0; i < oZalma.length; i++) {
                                            pstmtIns.setString(i + 1, oZalma[i]);
                                        }

                                        DateTime oF = formatter.parseDateTime(oZalma[8]);// movement_date

                                        if (oFNow.getMillis() < oF.getMillis()) {
                                            if (oZalma[10].equals("71") || oZalma[10].equals("83") || oZalma[10].equals("70") || oZalma[10].equals("232")
                                                    || oZalma[10].equals("124") || oZalma[10].equals("32") || oZalma[10].equals("206")
                                                    || oZalma[10].equals("273") || oZalma[12].startsWith("SVA"))
                                                pstmtIns.executeUpdate();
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

}