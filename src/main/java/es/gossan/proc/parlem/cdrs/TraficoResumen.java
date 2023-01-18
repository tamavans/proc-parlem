package es.gossan.proc.parlem.cdrs;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.TreeMap;

public class TraficoResumen {

    public class cRegistro {
        public cRegistro(Long cantidad, String paquete, String s) {
            m_cantidad = cantidad;
            m_paquete = paquete;
            m_s = s;
        }

        public Long m_cantidad = 0l;
        public String m_paquete = "";
        public String m_s = "";

        public String toString() {
            return m_paquete + " " + (m_cantidad) + " ";
        }
    }

    public static void main(String[] args) throws InterruptedException {

        TraficoResumen oFtpCdrs = new TraficoResumen();
        try {
            oFtpCdrs.getListing(args);
        } catch (ArrayIndexOutOfBoundsException a) {
            // oFtpCdrs.getListing(p, null);

            // a.printStackTrace();
        }
    }

    public void getListing(String[] args) {
        // TODO Auto-generated method stub

        // enviarcorreo("kk");
        try {
            InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream("DWH_SUBSCRIPTION_03_mensual.txt"));
            BufferedReader brStdIn = new BufferedReader(isrStdIn);
            String s;
            TreeMap<String, TreeMap<String, cRegistro>> mpSubs = new TreeMap<String, TreeMap<String, cRegistro>>();
            TreeMap<String, String> MSISDN = new TreeMap<String, String>();
            TreeMap<String, String> SUBS = new TreeMap<String, String>();

            while ((s = brStdIn.readLine()) != null) {

                String[] oZalma = s.split("\\|");

                if (oZalma[4].equals("5040") || oZalma[4].equals("5004") || oZalma[4].equals("5025") || s.contains("TERMINADO"))
                    continue;

                SUBS.put(oZalma[2], oZalma[17]);
                TreeMap<String, cRegistro> sId = mpSubs.get(oZalma[2]);
                String sIdSubs = MSISDN.get(oZalma[6]);
                if (sIdSubs == null) {
                    MSISDN.put(oZalma[6], oZalma[2]);
                }
    
                if (sId == null) {
                    TreeMap<String, cRegistro> sId2 = new TreeMap<String, cRegistro>();
                    sId2.put(oZalma[6], new cRegistro(0l, oZalma[5], s));
                    mpSubs.put(oZalma[2], sId2);
                } else {
                    sId.put(oZalma[6], new cRegistro(0l, oZalma[5], s));
                    mpSubs.put(oZalma[2], sId);
                }
            }
            brStdIn.close();
            isrStdIn.close();

            InputStreamReader isrStdIn2 = new InputStreamReader(new FileInputStream("DWH_TRAFICO_03_mensual.txt"));
            BufferedReader brStdIn2 = new BufferedReader(isrStdIn2);

            int i = 0;

            while ((s = brStdIn2.readLine()) != null) {
                String[] oZalma = s.split("\\|");
                i++;
                if (!oZalma[11].equals("DATOS"))
                    continue;
                if (i % 1000000 == 0)
                    System.err.println(i);

                String sOrigen = oZalma[2];

                String sSubs = MSISDN.get(sOrigen);
                if (sSubs != null) {

                    TreeMap<String, cRegistro> mO = mpSubs.get(sSubs);
                    if (mO != null) {

                        cRegistro oR = mO.get(sOrigen);

                        oR.m_cantidad += new Long(oZalma[7]);
                        mO.put(sOrigen, oR);
                        mpSubs.put(sSubs, mO);
                    }
                }
            }
            brStdIn2.close();
            isrStdIn2.close();

            isrStdIn2 = new InputStreamReader(new FileInputStream("DWH_CUSTOMER_03_mensual.txt"));
            brStdIn2 = new BufferedReader(isrStdIn2);

            TreeMap<String, String> mpC = new TreeMap<String, String>();
            while ((s = brStdIn2.readLine()) != null) {
                String[] oZalma = s.split("\\|");
                mpC.put(oZalma[0], oZalma[19]);
            }
            brStdIn2.close();
            isrStdIn2.close();

            isrStdIn2 = new InputStreamReader(new FileInputStream("DWH_ACCOUNT_03_mensual.txt"));
            brStdIn2 = new BufferedReader(isrStdIn2);

            TreeMap<String, String> mpA = new TreeMap<String, String>();
            while ((s = brStdIn2.readLine()) != null) {
                String[] oZalma = s.split("\\|");
                mpA.put(oZalma[0], oZalma[1]);

            }
            brStdIn2.close();
            isrStdIn2.close();

            /*
             * for (Map.Entry<String, String> entry : SUBS.entrySet()) {
             * 
             * System.out.println("Key: " + entry.getKey() + ". Value: " + entry.getValue()); }
             */

            for (Map.Entry<String, TreeMap<String, cRegistro>> entry : mpSubs.entrySet()) {
                String sSalida;

                if (mpA.containsKey(entry.getKey())) {
                    String oCod = mpA.get(entry.getKey());
                    String sCif = mpC.get(oCod);
                    // System.out.print("cif: " + sCif );
                    sSalida = sCif;
                } else {
                    sSalida = "Customer no encontrado para " + entry.getKey();
                }
                TreeMap<String, cRegistro> oM = entry.getValue();
                boolean bF = false;
                for (Map.Entry<String, cRegistro> entry2 : oM.entrySet()) {
                    cRegistro oR = entry2.getValue();
                    if (entry2.getKey().startsWith("7") || entry2.getKey().startsWith("6")) {
                        Double oG = new Double(oR.m_cantidad);
                        oG = ((oG / 1024) / 1024) / 1024;
                        // String sSalida2 = sSalida + ";" + entry2.getKey()+";"+oG+";"+oR.m_paquete ;
                        // bF = true;
                        System.out.println(sSalida + ";" + entry2.getKey() + ";" + oG + ";" + oR.m_paquete);
                    }

                }
                // if (bF)
                // System.out.println(sSalida);
            }
            /*
             * for (Map.Entry<String, String> entry : MSISDN.entrySet()) {
             * 
             * System.out.println("Key: " + entry.getKey() + ". Value: " + entry.getValue()); }
             */

        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

    }
}
