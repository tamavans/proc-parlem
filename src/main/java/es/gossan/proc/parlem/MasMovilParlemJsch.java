package es.gossan.proc.parlem;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.TreeSet;
import java.util.Vector;

import com.github.junrar.Archive;
import com.github.junrar.impl.FileVolumeManager;
import com.github.junrar.rarfile.FileHeader;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class MasMovilParlemJsch {

    static PreparedStatement pstmtAno;
    static PreparedStatement pstmtSql;

    public static void main(String[] args) throws JSchException, SftpException {

        Channel channel = null;
        Session session = null;
        try {

            DriverManager.registerDriver(new oracle.jdbc.driver.OracleDriver());
            Connection connOra;
            String strConexionOra = "jdbc:oracle:thin:BILLING/BILLING@GOSSAN?TNS_ADMIN=/home/gossan/resources/config";

            connOra = DriverManager.getConnection(strConexionOra);
            connOra.setAutoCommit(true);

            String sQlsInt = "SELECT * FROM BI_ABONADOS WHERE txt_TERMINAL=? ";// and fec_desde<TO_DATE(?,'YYYY-MM-DD HH24:MI:SS') and
                                                                               // (fec_hasta>TO_DATE(?,'YYYY-MM-DD HH24:MI:SS') or fec_hasta is
                                                                               // null)";
            pstmtSql = connOra.prepareStatement(sQlsInt);

            String insertDWHSubs = "INSERT INTO DWH_SUBSCRIPTION (   ID_SUBSCRIPCION, ID_RATOR_SUBSCRIPTION, ID_ACCOUNT,    ICCID, ID_PRODUCT, PRODUCT_NAME,    MSISDN, DONOR_OPERATOR, ID_ORIGIN,    ORIGIN_NAME, INSTALL_DATE, INIT_DATE,    END_DATE, STATUS_ID, STATUS_NAME,    ID_DEALER, ID_SHOP, USER_ID_CUSTOMER,    EXTRACTION_DATE, SELL_DATE, LEAVING_REASON,    MOBILEOPERATORID, RESELLER) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";
            String insertDWHFees = "INSERT INTO DWH_FEES (   ID_FEE, ID_CREDIT_DEBIT, ID_SUBSCRIPCION,    FEE_TYPE, LIQUID_MONEY, TAX_MONEY,    TAX_TYPE, TOTAL_MONEY, MOVEMENT_DATE,    SEND_DATE, MOVEMENT_TYPE, MOVEMENT_NAME,    MOVEMENT_DESCRIPTION, USER_SYSTEM_ID, USER_LOGIN,    EXTRACTION_DATE, MOBILEOPERATORID) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";
            String insertDWHCust = "INSERT INTO DWH_CUSTOMER (   ID_CUSTOMER, ID_RATOR_CUSTOMER, INIT_DATE,    END_DATE, FIRST_NAME, MIDDLE_NAME,    LAST_NAME, E_MAIL, ADDRESS,    COUNTRY_NAME, ID_STATE, STATE_NAME,    POST_CODE, LOCALITY, BIRTH_DATE,    GENDER, ID_NATIONALITY, NATIONALITY,    DOCUMENT_TYPE_NAME, DOCUMENT_NUMBER, SMS_INFORMATION,    E_MAIL_INFORMATION, THIRD_PART_INFORMATION, THIRD_PART_CAMPAIGN,    NO_COMMUNICATION, EXTRACTION_DATE, MOBILEOPERATORID) VALUES ( ?, ?, ?,?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";
            String insertDWHAccount = "INSERT INTO DWH_ACCOUNT ( ID_ACCOUNT, ID_CUSTOMER, ID_RATOR_ACCOUNT, ACCOUNT_NR, ID_BILLING_TYPE,             BILLING_TYPE_NAME, AUTOMATIC_PREPAID_ID, AUTOMATIC_PREPAID_TYPE, DAY_OF_MONTH, RECHARGE_AMOUNT, SOLDE_LIMIT, SCORING, FORCED_SCORING,             INIT_DATE, END_DATE) VALUES ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? )";
            String selSUBS = "select a.id_account,msisdn,billing_type_name from DWH_SUBSCRIPTION a, DWH_ACCOUNT b where ID_SUBSCRIPCION = ? and a.id_account=b.id_account and rownum=1";
            String selAbos = "select cod_abonado,cod_cliente from cc_abonados where txt_terminal = ? and rownum=1 and fec_hasta is null";
            String intCargo = "Insert into BI_CARGOS   (NUM_EJECUCION, NUM_CARGO, COD_CLIENTE, COD_ABONADO,     COD_MODULO, NUM_UNIDADES, IMP_CARGO, FEC_CARGOS, NUM_FACTINTERNO, NOM_USUARORA, IND_FACTURABLE, IND_DEBE, TXT_CONCEPTO,COD_PERIODO,COD_CONCEPTO,DWH_ID_CREDIT_DEBIT) "
                    + " Values    (BI_SEQ_NUM_EJECUCION.nextval, 1, ?, ?,     6, 1, ?, SYSDATE, 0, 'GOSSAN', 1, ?, ?, ?, ?,?)";
            PreparedStatement pstPeriCli = connOra
                    .prepareStatement("SELECT COD_PERIODO,to_char(fec_desde,'J') FROM BI_CLIENTES where cod_cliente=? and ind_facturado=0 "
                            + "and fec_desde<to_date(?,'DD/MM/YYHH24MISS') and to_date(?,'DD/MM/YYHH24MISS')<fec_hasta order by fec_desde asc");

            PreparedStatement pstDeleteFEES = connOra.prepareStatement("DELETE DWH_FEES WHERE ID_CREDIT_DEBIT = ?");
            PreparedStatement pstInsFEES2 = connOra.prepareStatement("insert into DWH_FEES2 select * from DWH_FEES where ID_CREDIT_DEBIT = ?");

            PreparedStatement st = connOra.prepareStatement(selSUBS);
            PreparedStatement stA = connOra.prepareStatement(selAbos);
            PreparedStatement stI = connOra.prepareStatement(intCargo);

            PreparedStatement pstmtIns;

            PreparedStatement pstQyFee = connOra.prepareStatement(" SELECT  ID_FEE, ID_CREDIT_DEBIT, ID_SUBSCRIPCION, "
                    + " FEE_TYPE, LIQUID_MONEY, TAX_MONEY, TAX_TYPE, TOTAL_MONEY, MOVEMENT_DATE, "
                    + " SEND_DATE, MOVEMENT_TYPE, MOVEMENT_NAME, MOVEMENT_DESCRIPTION, USER_SYSTEM_ID, USER_LOGIN, "
                    + " EXTRACTION_DATE, MOBILEOPERATORID, FECHA_CREA " + " FROM DWH_FEES " + " WHERE  ID_CREDIT_DEBIT      = ? "
                    + " AND    FEE_TYPE  = ? AND FECHA_CREA>SYSDATE-40");
            PreparedStatement pstUpFee = connOra.prepareStatement(
                    "UPDATE DWH_FEES SET LIQUID_MONEY = ?, MOVEMENT_DESCRIPTION = ?, USER_LOGIN='ajara' WHERE ID_CREDIT_DEBIT = ? AND FEE_TYPE = ?");
            PreparedStatement pstUpCargo = connOra
                    .prepareStatement("UPDATE BI_CARGOS SET IMP_CARGO=?, TXT_CONCEPTO=?,NOM_USUARORA='GOSSAN1' WHERE DWH_ID_CREDIT_DEBIT=?");

            String hostname = "212.166.71.71";
            String login = "MB_03";
            String password = "$3wB16p";
            String directory = "/DWH";

            // SshParameters params = new SshParameters("62.175.230.3","gossan","54gossan45");
            // SshParameters params = new SshParameters("127.0.0.1","agossan","agossan2012");

            java.util.Properties config = new java.util.Properties();
            config.put("StrictHostKeyChecking", "no");

            JSch ssh = new JSch();
            session = ssh.getSession(login, hostname, 22);
            session.setConfig(config);
            session.setPassword(password);
            session.connect();
            channel = session.openChannel("sftp");
            channel.connect();

            ChannelSftp sftp = (ChannelSftp) channel;
            sftp.cd(directory);
            sftp.lcd("/home/gossan/DWH");
            Vector<ChannelSftp.LsEntry> files = sftp.ls("*");
            System.out.printf("Found %d files in dir %s%n", files.size(), directory);

            TreeSet<String> oM = new TreeSet<String>();

            for (ChannelSftp.LsEntry file : files) {
                System.out.printf("DIrectory file : %s%n", file.getFilename());

                if (file.getFilename().startsWith("Portas"))
                    continue;

                File oFExis = new File(sftp.lpwd() + "/" + file.getFilename());

                if (!oFExis.exists()) {
                    sftp.get(file.getFilename(), file.getFilename());
                    // oFExis.createNewFile();
                    File f = new File(sftp.lpwd() + "/" + file.getFilename());
                    Archive a = null;
                    a = new Archive(new FileVolumeManager(f));
                    if (a != null) {
                        a.getMainHeader().print();
                        FileHeader fh = a.nextFileHeader();
                        while (fh != null) {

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

                                    // String sNumero = oZalma[6];

                                    // pstmtSql.setString(1, sNumero);
                                    // ResultSet rs = pstmtSql.executeQuery();
                                    //
                                    // if (rs.next()) {
                                    // // if (oZalma[20].isEmpty() && !s.contains("BLOQUEO TEMPORAL"))
                                    // System.out.println(s);
                                    // }
                                    // rs.close();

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
                            if (fh.getFileNameString().trim().contains("DWH_FEES")) {

                                // PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_FEES");
                                // oPrep.executeUpdate();
                                pstmtIns = connOra.prepareStatement(insertDWHFees);

                                InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                BufferedReader brStdIn = new BufferedReader(isrStdIn);
                                DateFormat format = new SimpleDateFormat("dd/MM/yy");
                                Date dateL = format.parse("01/01/19");
                                String s;
                                while ((s = brStdIn.readLine()) != null) {
                                    String[] oZalma = null;
                                    oZalma = s.split("\\|");

                                    for (int i = 0; i < oZalma.length; i++) {
                                        pstmtIns.setString(i + 1, oZalma[i]);
                                    }
                                    try {
                                        // System.out.println(oZalma[1]); // 16955518998 16968927989
                                        if ((oZalma[8] != null && oZalma[8].length() == 8)) {
                                            Date dateR = null;

                                            dateR = format.parse(oZalma[8]);
                                            if ((oZalma[9] != null && oZalma[9].length() == 8))
                                                dateR = format.parse(oZalma[9]);

                                            boolean bFijo = false;

                                            if (dateL.getTime() <= dateR.getTime()) {

                                                pstmtIns.executeUpdate();
                                                int iSwMetido = 0;
                                                // System.out.println(oZalma[9]);

                                                st.setString(1, oZalma[2]);
                                                ResultSet rsS = st.executeQuery();
                                                while (rsS.next()) {

                                                    String ida = rsS.getString(1);
                                                    String msisdn = rsS.getString(2);
                                                    String tipo = rsS.getString(3);

                                                    if ((msisdn.startsWith("8") || msisdn.startsWith("9")) && oZalma[9] == null) {
                                                        bFijo = true;
                                                    }

                                                    if (tipo.equals("POSPAGO")) {
                                                        stA.setString(1, msisdn);
                                                        ResultSet rsD = stA.executeQuery();
                                                        int sw = 0;
                                                        // System.out.println("SI " + msisdn);
                                                        while (rsD.next()) {
                                                            // System.out.println("SI2 " + msisdn);

                                                            sw = 1;
                                                            stI.setString(1, rsD.getString("COD_cliente"));
                                                            stI.setString(2, rsD.getString("COD_ABONADO"));

                                                            pstPeriCli.setInt(1, rsD.getInt("COD_CLIENTE"));
                                                            pstPeriCli.setString(2, oZalma[8] + "000001");
                                                            pstPeriCli.setString(3, oZalma[8] + "000001");

                                                            ResultSet rsPeriCli = pstPeriCli.executeQuery();
                                                            String sCodPeriodo = "0";
                                                            if (rsPeriCli.next()) {
                                                                sCodPeriodo = rsPeriCli.getString(1);
                                                            }
                                                            rsPeriCli.close();

                                                            // System.out.print(oZalma[4]);
                                                            stI.setDouble(3, new Double(oZalma[4].replaceAll(",", ".")).doubleValue());
                                                            if (s.contains("DEBITO"))
                                                                stI.setInt(4, 0);
                                                            else
                                                                stI.setInt(4, 1);

                                                            stI.setString(5, oZalma[12]);
                                                            stI.setString(6, sCodPeriodo);
                                                            stI.setInt(7, 1000);
                                                            if (oZalma[3].contains("ABONO"))
                                                                stI.setInt(7, 1001);
                                                            if (bFijo == true)
                                                                stI.setInt(7, 999);
                                                            stI.setString(8, oZalma[1]);
                                                            stI.executeUpdate();
                                                            iSwMetido = 1;
                                                        }
                                                        rsD.close();
                                                        if (sw == 0) {
                                                            // System.out.println(msisdn + " " + oZalma[1]);
                                                            pstDeleteFEES.setString(1, oZalma[1]);
                                                            pstDeleteFEES.executeUpdate();
                                                        }
                                                    } else
                                                        iSwMetido = 1;
                                                }
                                                rsS.close();
                                                if (iSwMetido == 0) {
                                                    // System.out.println(msisdn + " " + oZalma[1]);
                                                    pstDeleteFEES.setString(1, oZalma[1]);
                                                    pstDeleteFEES.executeUpdate();
                                                }
                                            }
                                        }
                                    } catch (SQLException o) {
                                        if (o.getErrorCode() != 1)
                                            o.printStackTrace();
                                        else {
                                            pstQyFee.setString(1, oZalma[1]);
                                            pstQyFee.setString(2, oZalma[3]);

                                            ResultSet rsQFee = pstQyFee.executeQuery();
                                            while (rsQFee.next()) {
                                                String sCadena = rsQFee.getString("MOVEMENT_DESCRIPTION");
                                                String sImporte = rsQFee.getString("LIQUID_MONEY");
                                                if (!oZalma[4].equals(sImporte) || !oZalma[12].equals(sCadena)) {
                                                    // String sUpdaFee = "UPDATE DWH_FEES SET LIQUID_MONEY = ?, MOVEMENT_DESCRIPTION = ? WHERE
                                                    // ID_CREDIT_DEBIT = ? AND FEE_TYPE = ?"
                                                    pstUpFee.setString(1, oZalma[4]);
                                                    pstUpFee.setString(2, oZalma[12]);
                                                    pstUpFee.setString(3, oZalma[1]);
                                                    pstUpFee.setString(4, oZalma[3]);
                                                    pstUpFee.executeUpdate();
                                                    pstUpCargo.setDouble(1, new Double(oZalma[4].replaceAll(",", ".")).doubleValue());
                                                    pstUpCargo.setString(2, oZalma[12]);
                                                    pstUpCargo.setString(3, oZalma[1]);
                                                    pstUpCargo.executeUpdate();
                                                }
                                            }
                                            rsQFee.close();

                                        }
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
                            fh = a.nextFileHeader();
                        }
                    }
                }
                // Repetir solo con FEEESSSS

                PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_FEES2");
                System.out.println("FEEES2 ");
                oPrep.executeUpdate();
                oPrep.close();

                if (!oFExis.exists()) {
                    sftp.get(file.getFilename(), file.getFilename());
                    // oFExis.createNewFile();
                    File f = new File(sftp.lpwd() + "/" + file.getFilename());
                    Archive a = null;
                    a = new Archive(new FileVolumeManager(f));
                    if (a != null) {
                        a.getMainHeader().print();
                        FileHeader fh = a.nextFileHeader();
                        while (fh != null) {

                            File out = new File("/home/gossan/DWH/test/" + fh.getFileNameString().trim());
                            System.out.println(out.getAbsolutePath());
                            FileOutputStream os = new FileOutputStream(out);
                            a.extractFile(fh, os);
                            os.close();

                            if (fh.getFileNameString().trim().contains("DWH_FEES")) {

                                // PreparedStatement oPrep = connOra.prepareStatement("TRUNCATE TABLE DWH_FEES");
                                // oPrep.executeUpdate();
                                pstmtIns = connOra.prepareStatement(insertDWHFees);

                                InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(out));
                                BufferedReader brStdIn = new BufferedReader(isrStdIn);
                                DateFormat format = new SimpleDateFormat("dd/MM/yy");
                                Date dateL = format.parse("01/01/19");
                                String s;
                                while ((s = brStdIn.readLine()) != null) {
                                    String[] oZalma = null;
                                    oZalma = s.split("\\|");

                                    for (int i = 0; i < oZalma.length; i++) {
                                        pstmtIns.setString(i + 1, oZalma[i]);
                                    }
                                    try {
                                        // System.out.println(oZalma[1]); // 16955518998 16968927989

                                        if ((oZalma[8] != null && oZalma[8].length() == 8)) {
                                            Date dateR = null;

                                            dateR = format.parse(oZalma[8]);
                                            if ((oZalma[9] != null && oZalma[9].length() == 8))
                                                dateR = format.parse(oZalma[9]);

                                            boolean bFijo = false;

                                            if (dateL.getTime() <= dateR.getTime()) {

                                                pstmtIns.executeUpdate();
                                                int iSwMetido = 0;
                                                // System.out.println(oZalma[9]);

                                                st.setString(1, oZalma[2]);
                                                ResultSet rsS = st.executeQuery();
                                                while (rsS.next()) {

                                                    String ida = rsS.getString(1);
                                                    String msisdn = rsS.getString(2);
                                                    String tipo = rsS.getString(3);

                                                    if ((msisdn.startsWith("8") || msisdn.startsWith("9")) && oZalma[9] == null) {
                                                        bFijo = true;
                                                    }

                                                    if (tipo.equals("POSPAGO")) {
                                                        stA.setString(1, msisdn);
                                                        ResultSet rsD = stA.executeQuery();
                                                        int sw = 0;
                                                        // System.out.println("SI " + msisdn);
                                                        while (rsD.next()) {
                                                            // System.out.println("SI2 " + msisdn);

                                                            sw = 1;
                                                            stI.setString(1, rsD.getString("COD_cliente"));
                                                            stI.setString(2, rsD.getString("COD_ABONADO"));

                                                            pstPeriCli.setInt(1, rsD.getInt("COD_CLIENTE"));
                                                            pstPeriCli.setString(2, oZalma[8] + "000001");
                                                            pstPeriCli.setString(3, oZalma[8] + "000001");

                                                            ResultSet rsPeriCli = pstPeriCli.executeQuery();
                                                            String sCodPeriodo = "0";
                                                            if (rsPeriCli.next()) {
                                                                sCodPeriodo = rsPeriCli.getString(1);
                                                            }
                                                            rsPeriCli.close();

                                                            // System.out.print(oZalma[4]);
                                                            stI.setDouble(3, new Double(oZalma[4].replaceAll(",", ".")).doubleValue());
                                                            if (s.contains("DEBITO"))
                                                                stI.setInt(4, 0);
                                                            else
                                                                stI.setInt(4, 1);

                                                            stI.setString(5, oZalma[12]);
                                                            stI.setString(6, sCodPeriodo);
                                                            stI.setInt(7, 1000);
                                                            if (oZalma[3].contains("ABONO"))
                                                                stI.setInt(7, 1001);

                                                            if (bFijo == true)
                                                                stI.setInt(7, 999);
                                                            stI.setString(8, oZalma[1]);
                                                            stI.executeUpdate();
                                                            iSwMetido = 1;
                                                        }
                                                        rsD.close();
                                                        if (sw == 0) {
                                                            System.out.println("SI3 " + msisdn);
                                                            pstInsFEES2.setString(1, oZalma[1]);
                                                            pstInsFEES2.executeUpdate();

                                                            // System.out.println(msisdn + " " + oZalma[1]);
                                                            pstDeleteFEES.setString(1, oZalma[1]);
                                                            pstDeleteFEES.executeUpdate();
                                                        }
                                                    } else
                                                        iSwMetido = 1;
                                                }
                                                rsS.close();
                                                if (iSwMetido == 0) {
                                                    // System.out.println(msisdn + " " + oZalma[1]);
                                                    pstDeleteFEES.setString(1, oZalma[1]);
                                                    pstDeleteFEES.executeUpdate();
                                                }
                                            }
                                        }
                                    } catch (SQLException o) {
                                        if (o.getErrorCode() != 1)
                                            o.printStackTrace();
                                    }
                                }
                            }

                            fh = a.nextFileHeader();
                        }
                    }
                }

            }

            Iterator<String> it = oM.iterator();
            while (it.hasNext()) {
                System.out.println(it.next());

            }

            channel.disconnect();
            session.disconnect();
        } catch (Exception op) {
            op.printStackTrace();
        }
        channel.disconnect();
        session.disconnect();
    }

}