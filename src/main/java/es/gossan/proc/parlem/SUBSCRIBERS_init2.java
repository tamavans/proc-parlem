package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

public class SUBSCRIBERS_init2 {

    public static void main(String[] args) {

        String sss = "";
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String insertDWHSubs = "INSERT INTO DWH_SUBS_jara2 (   ID_SUBSCRIPCION, ID_RATOR_SUBSCRIPTION, ID_ACCOUNT,    ICCID, ID_PRODUCT, PRODUCT_NAME,    MSISDN, DONOR_OPERATOR, ID_ORIGIN,    ORIGIN_NAME, INSTALL_DATE, INIT_DATE,    END_DATE, STATUS_ID, STATUS_NAME, USER_ID_CUSTOMER, LEAVING_REASON) VALUES ( ?, ?, ?, ?, ?,   ?, ?, ?, ?, ?,   ?, ?, ?, ?, ?,   ?, ? )";

            PreparedStatement pstmtIns = connOra.prepareStatement(insertDWHSubs);
            ;

            PreparedStatement pstmtSelct = connOra.prepareStatement("SELECT * FROM DWH_SUBS_jara2 where MSISDN=?");
            PreparedStatement pstmtdel = connOra.prepareStatement("delete  DWH_SUBS_jara2 where MSISDN=?");

            // SshParameters params = new SshParameters("62.175.230.3","gossan","54gossan45");
            // SshParameters params = new SshParameters("127.0.0.1","agossan","agossan2012");

            {

                {

                    {

                        {

                            {
                                File out = new File(args[0]);

                                {
                                    PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_SUBS_jara2");
                                    oPrep.executeUpdate();
                                    oPrep.close();

                                    pstmtIns = connOra.prepareStatement(insertDWHSubs);

                                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                    BufferedReader brStdIn = new BufferedReader(isrStdIn);

                                    DateTimeFormatter fmt = DateTimeFormat.forPattern("dd/MM/yyyy HH:mm:ss");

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

                                        // Estas
                                        pstmtSelct.setString(1, oZalma[6]);
                                        ResultSet rs = pstmtSelct.executeQuery();

                                        if (rs.next()) {
                                            // Comparo
                                            DateTime dtAnt = fmt.parseDateTime(oZalma[10]);
                                            if (s.contains("722522569")) {
                                                System.out.println(rs.getDate("INSTALL_DATE").getTime() + " " + dtAnt.getMillis());
                                            }

                                            if (rs.getDate("INSTALL_DATE").getTime() > dtAnt.getMillis()) {
                                                continue;
                                            } else {
                                                pstmtdel.setString(1, oZalma[6]);
                                                pstmtdel.executeUpdate();

                                            }
                                        }
                                        rs.close();
                                        // } else {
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
                                        DateTime dt = fmt.parseDateTime(oZalma[10]);

                                        pstmtIns.setDate(11, new Date(dt.getMillis()));

                                        if (oZalma[11] != null && oZalma[11].length() == 19)
                                            pstmtIns.setDate(12, new Date(fmt.parseDateTime(oZalma[11]).getMillis()));
                                        else
                                            pstmtIns.setNull(12, java.sql.Types.DATE);

                                        if (oZalma[12] != null && oZalma[12].length() == 19)
                                            pstmtIns.setDate(13, new Date(fmt.parseDateTime(oZalma[12]).getMillis()));
                                        else
                                            pstmtIns.setNull(13, java.sql.Types.DATE);

                                        pstmtIns.setInt(14, new Integer(oZalma[13]).intValue());
                                        pstmtIns.setString(15, oZalma[14]);
                                        pstmtIns.setString(16, oZalma[15]);
                                        pstmtIns.setString(17, oZalma[16]);

                                        sss = s;
                                        pstmtIns.executeUpdate();
                                        // }
                                        // rs.close();

                                    }
                                }
                            }

                        }
                    }
                }
            }

        } catch (Exception op) {
            System.out.println(sss);
            op.printStackTrace();
        }

    }

}