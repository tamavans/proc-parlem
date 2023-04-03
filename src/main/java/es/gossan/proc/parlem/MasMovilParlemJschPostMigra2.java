package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.TreeSet;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

import com.github.junrar.Archive;
import com.github.junrar.impl.FileVolumeManager;
import com.github.junrar.rarfile.FileHeader;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class MasMovilParlemJschPostMigra2 {

    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String insertDWHSubs = "INSERT INTO DWH_SUBSCRIPTION (   ID_SUBSCRIPCION, ID_RATOR_SUBSCRIPTION, ID_ACCOUNT,    ICCID, ID_PRODUCT, PRODUCT_NAME,    MSISDN, DONOR_OPERATOR, ID_ORIGIN,    ORIGIN_NAME, INSTALL_DATE, INIT_DATE,    END_DATE, STATUS_ID, STATUS_NAME,    ID_DEALER, ID_SHOP, USER_ID_CUSTOMER,    EXTRACTION_DATE, SELL_DATE, LEAVING_REASON,    MOBILEOPERATORID, RESELLER) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";
            String insertDWHCust = "INSERT INTO DWH_CUSTOMER (   ID_CUSTOMER, ID_RATOR_CUSTOMER, INIT_DATE,    END_DATE, FIRST_NAME, MIDDLE_NAME,    LAST_NAME, E_MAIL, ADDRESS,    COUNTRY_NAME, ID_STATE, STATE_NAME,    POST_CODE, LOCALITY, BIRTH_DATE,    GENDER, ID_NATIONALITY, NATIONALITY,    DOCUMENT_TYPE_NAME, DOCUMENT_NUMBER, SMS_INFORMATION,    E_MAIL_INFORMATION, THIRD_PART_INFORMATION, THIRD_PART_CAMPAIGN,    NO_COMMUNICATION, EXTRACTION_DATE, MOBILEOPERATORID) VALUES ( ?, ?, ?,?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";
            String insertDWHAccount = "INSERT INTO DWH_ACCOUNT ( ID_ACCOUNT, ID_CUSTOMER, ID_RATOR_ACCOUNT, ACCOUNT_NR, ID_BILLING_TYPE,             BILLING_TYPE_NAME, AUTOMATIC_PREPAID_ID, AUTOMATIC_PREPAID_TYPE, DAY_OF_MONTH, RECHARGE_AMOUNT, SOLDE_LIMIT, SCORING, FORCED_SCORING,             INIT_DATE, END_DATE) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";

            PreparedStatement pstmtIns;

            // SshParameters params = new SshParameters("62.175.230.3","gossan","54gossan45");
            // SshParameters params = new SshParameters("127.0.0.1","agossan","agossan2012");

            TreeSet<String> oM = new TreeSet<String>();

            {

                {

                    // oFExis.createNewFile();
                    File f = new File("/home/gossan/DWH/" + args[0]);
                    Archive a = null;
                    a = new Archive(new FileVolumeManager(f));
                    if (a != null) {
                        a.getMainHeader().print();
                        FileHeader fh = a.nextFileHeader();
                        while (fh != null) {

                            System.out.println(fh.getFileNameString().trim());
                            if (fh.getFileNameString().trim().contains("DWH")) {
                                File out = new File("/home/gossan/DWH/test/" + fh.getFileNameString().trim());
                                System.out.println(out.getAbsolutePath());
                                FileOutputStream os = new FileOutputStream(out);
                                a.extractFile(fh, os);
                                os.close();

                                if (fh.getFileNameString().trim().contains("DWH_SUBSCRIPTION")) {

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

                                        oM.add(oZalma[14]);

                                    }
                                }
                                if (fh.getFileNameString().trim().contains("DWH_CUSTOMER")) {

                                    PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_CUSTOMER");
                                    oPrep.executeUpdate();
                                    oPrep.close();
                                    pstmtIns = connOra.prepareStatement(insertDWHCust);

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
                                DateTimeFormatter formatter = DateTimeFormat.forPattern("dd/MM/yy");
                                DateTime oFNow = new DateTime().minusMonths(2);

                                if (fh.getFileNameString().trim().contains("DWH_FEES")) {

                                    PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_FEES");
                                    oPrep.executeUpdate();
                                    oPrep.close();
                                    pstmtIns = connOra.prepareStatement(
                                            "INSERT INTO DWH_FEES (   ID_FEE, ID_CREDIT_DEBIT, ID_SUBSCRIPCION,    FEE_TYPE, LIQUID_MONEY, TAX_MONEY,    TAX_TYPE, TOTAL_MONEY, MOVEMENT_DATE,    SEND_DATE, MOVEMENT_TYPE, MOVEMENT_NAME,    MOVEMENT_DESCRIPTION, USER_SYSTEM_ID, USER_LOGIN,    EXTRACTION_DATE, MOBILEOPERATORID) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )");

                                    InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                    BufferedReader brStdIn = new BufferedReader(isrStdIn);

                                    String s;
                                    while ((s = brStdIn.readLine()) != null) {
                                        String[] oZalma = null;
                                        oZalma = s.split("\\|");

                                        for (int i = 0; i < oZalma.length; i++) {
                                            pstmtIns.setString(i + 1, oZalma[i]);
                                        }

                                        DateTime oF = formatter.parseDateTime(oZalma[8]);// movement_date

                                        if (oFNow.getMillis() < oF.getMillis()) {
                                            if (oZalma[10].equals("71") || oZalma[10].equals("83") || oZalma[10].equals("70")
                                                    || oZalma[10].equals("32") || oZalma[10].equals("124") || oZalma[10].equals("232")
                                                    || oZalma[10].equals("206") || oZalma[10].equals("273") || oZalma[12].startsWith("SVA"))
                                                pstmtIns.executeUpdate();
                                        }

                                    }
                                }

                                if (fh.getFileNameString().trim().contains("DWH_ACCOUNT_03.txt")) {
                                    FileOutputStream os1 = new FileOutputStream(out);
                                    a.extractFile(fh, os1);
                                    os1.close();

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
                            fh = a.nextFileHeader();
                        }
                    }
                }
            }

        } catch (Exception op) {
            op.printStackTrace();
        }

    }

}