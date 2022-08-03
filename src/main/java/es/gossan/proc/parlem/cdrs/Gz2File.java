package es.gossan.proc.parlem.cdrs;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;

import org.apache.commons.lang3.StringUtils;

public class Gz2File {

    public static void main(String[] args) {

        String sBaseDir = "/home/gossan/RA/Backups";

        File f = new File(sBaseDir + "/" + args[0]);

        String[] pathnames = f.list();

        // For each pathname in the pathnames array
        if (pathnames != null) {

            for (String pathname : pathnames) {

                if (StringUtils.endsWith(pathname, ".gz")) {

                    System.out.println(pathname);

                    try {
                        byte[] buffer = new byte[1024];

                        try (FileInputStream fileInputStream = new FileInputStream(sBaseDir + "/" + args[0] + "/" + pathname)) {

                            try (GZIPInputStream gzipInputStream = new GZIPInputStream(fileInputStream)) {

                                try (FileOutputStream fileOutputInput = new FileOutputStream(
                                        sBaseDir + "/" + args[0] + "/" + StringUtils.substringBeforeLast(pathname, "."))) {

                                    int bytesRead;

                                    while ((bytesRead = gzipInputStream.read(buffer)) > 0) {
                                        fileOutputInput.write(buffer, 0, bytesRead);
                                    }
                                }
                            }
                        }

                        new File(sBaseDir + "/" + args[0] + "/" + pathname).delete();

                    } catch (IOException ex) {
                        ex.printStackTrace();
                    }
                }
            }
        }
    }
}
