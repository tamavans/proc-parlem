package es.gossan.proc.parlem.cdrs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class TraficoAlerts {
    public static void enviarcorreo(String sCadena) {
        {
            // change below lines accordingly
            String to = "ajara@gossan.es,mullor@parlem.com,aolle@parlem.com,aguinon@parlem.com,jplanells@parlem.com";
            String from = "parlem.alertas@gossan.com";
            String host = "smtp.gossan.com"; // or IP address

            final String username = "parlem.alertas@gossan.com";

            // change accordingly
            final String password = "Frederico012";

            // or IP address

            // Get system properties
            Properties props = new Properties();

            // enable authentication
            props.put("mail.smtp.auth", "true");

            // enable STARTTLS
            // props.put("mail.smtp.starttls.enable", "true");

            // Setup mail server
            props.put("mail.smtp.host", host);

            // TLS Port
            props.put("mail.smtp.port", "25");

            // creating Session instance referenced to
            // Authenticator object to pass in
            // Session.getInstance argument
            Session session = Session.getInstance(props, new Authenticator() {

                // override the getPasswordAuthentication method
                protected PasswordAuthentication getPasswordAuthentication() {

                    return new PasswordAuthentication(username, password);
                }
            });

            try {

                // compose the message
                // javax.mail.internet.MimeMessage class is
                // mostly used for abstraction.
                Message message = new MimeMessage(session);

                // header field of the header.
                message.setFrom(new InternetAddress(from));

                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
                message.setSubject("Alertas de consumo");
                message.setText(sCadena);

                Transport.send(message); // send Message

                System.out.println("Done");

            } catch (MessagingException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public static void main(String[] args) {
        // TODO Auto-generated method stub
        String sBaseDir = "/home/gossan/DWH/test";

        File f = new File(sBaseDir);

        String[] pathnames = f.list();
        // enviarcorreo("kk");
        System.out.println("Correo");
        // For each pathname in the pathnames array
        if (pathnames != null) {
            for (String pathname : pathnames) {
                // Print the names of files and directories
                System.out.println(pathname);
                if (pathname.contains("TRAFICO")) {
                    try {
                        Path path = Paths.get(sBaseDir + "/" + pathname);
                        BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);

                        Calendar cal1 = Calendar.getInstance();
                        cal1.setTimeInMillis(attr.creationTime().toMillis());
                        Date today = new Date();
                        Calendar cal = Calendar.getInstance();
                        cal.setTime(today);

                        if (cal.get(Calendar.DAY_OF_YEAR) == cal1.get(Calendar.DAY_OF_YEAR)) // dejo solo el dia del mes, un cron borra anteriores
                        {
                            System.out.println("Creation date: " + attr.creationTime());
                            InputStreamReader isrStdIn = new InputStreamReader(new FileInputStream(sBaseDir + "/" + pathname));
                            BufferedReader brStdIn = new BufferedReader(isrStdIn);
                            String s;
                            TreeMap<String, Double> mp = new TreeMap<String, Double>();
                            while ((s = brStdIn.readLine()) != null) {
                                String[] oZalma = s.split("\\|");
                                Double dPrecio = new Double(oZalma[8].replaceAll(",", "."));
                                String sOrigen = oZalma[2];

                                Double dImp = mp.get(sOrigen);
                                if (dImp == null)
                                    mp.put(sOrigen, dPrecio);
                                else
                                    mp.put(sOrigen, dPrecio + dImp);
                            }
                            brStdIn.close();
                            isrStdIn.close();
                            TreeMap<String, Double> mpR = new TreeMap<String, Double>();
                            for (Map.Entry<String, Double> entry : mp.entrySet()) {
                                if (entry.getValue() > 300) {
                                    // System.out.println("Key: " + entry.getKey() + ". Value: " + entry.getValue());
                                    mpR.put(entry.getKey(), entry.getValue());
                                }
                            }
                            String sCadena = "";
                            for (Map.Entry<String, Double> entry : mpR.entrySet()) {
                                sCadena = sCadena + entry.getKey() + "Valor: " + entry.getValue() + System.lineSeparator();
                                System.out.println("Key: " + entry.getKey() + ". Value: " + entry.getValue());
                            }
                            if (!sCadena.equals(""))
                                enviarcorreo(sCadena);
                        }
                        // if (f1)
                    } catch (IOException io) {
                        io.printStackTrace();
                    }
                }

            }
        }
    }

}
