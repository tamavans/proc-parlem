package es.gossan.proc.parlem.cdrs;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPOutputStream;

public class File2Gz {

    public static void main(String[] args) {
        // TODO Auto-generated method stub
        String sBaseDir = "/home/gossan/RA/Backups";

        File f = new File(sBaseDir + "/" + args[0]);

        String[] pathnames = f.list();

        // For each pathname in the pathnames array
        if (pathnames != null) {
            for (String pathname : pathnames) {
                // Print the names of files and directories
                System.out.println(pathname);

                try {
                    byte[] buffer = new byte[1024];

                    FileOutputStream fileOutputStream = new FileOutputStream(sBaseDir + "/" + args[0] + "/" + pathname + ".gz");

                    GZIPOutputStream gzipOuputStream = new GZIPOutputStream(fileOutputStream);

                    FileInputStream fileInput = new FileInputStream(sBaseDir + "/" + args[0] + "/" + pathname);

                    int bytes_read;

                    while ((bytes_read = fileInput.read(buffer)) > 0) {
                        gzipOuputStream.write(buffer, 0, bytes_read);
                    }
                    fileInput.close();

                    gzipOuputStream.finish();
                    gzipOuputStream.close();

                    new File(sBaseDir + "/" + args[0] + "/" + pathname).delete();

                } catch (IOException ex) {
                    ex.printStackTrace();
                }

            }
        }
    }

}
