package es.gossan.proc.parlem.energia;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Vector;

import org.apache.commons.lang3.StringUtils;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class DownloadManagerSFTP implements IDownloadManager {

    private ChannelSftp sftpChannel = null;
    private Session session = null;
    private boolean incremental = false;

    private String server;
    private int port;
    private String user;
    private String pass;
    private String dir;
    private String pattern;
    private String localDir;

    public DownloadManagerSFTP(String server, int port, String user, String pass, String dir, String pattern, String localDir) {
        this.server = server;
        this.port = port;
        this.user = user;
        this.pass = pass;
        this.dir = Util.addEndDirectorySeparatorChar(dir);
        this.pattern = pattern;
        this.localDir = Util.addEndDirectorySeparatorChar(localDir);
    }

    @Override
    public void connect() throws GosException {
        try {
            JSch jsch = new JSch();

            session = jsch.getSession(user, server, port);
            session.setPassword(pass);
            session.setConfig("StrictHostKeyChecking", "no");

            System.out.println("Estableciendo conexión ...");
            session.connect();
            System.out.println("Conexión establecida");

            sftpChannel = (ChannelSftp) session.openChannel("sftp");

            sftpChannel.connect();
        } catch (Exception e) {
            throw new GosException(String.format("Error de conexión. Servidor: %s; Puerto: %d; Usuario: %s", server, port, user), e);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public List<RemoteFile> ls() throws GosException {
        try {
            List<RemoteFile> list = new ArrayList<>();

            sftpChannel.cd(dir);

            Vector<ChannelSftp.LsEntry> vector;

            if (StringUtils.isBlank(pattern)) {
                vector = sftpChannel.ls("*");
            } else {
                vector = sftpChannel.ls(pattern);
            }

            Calendar calendar = Calendar.getInstance();

            for (ChannelSftp.LsEntry entry : vector) {
                RemoteFile remoteFile = new RemoteFile(entry.getFilename());

                remoteFile.setSize(entry.getAttrs().getSize());

                calendar.setTimeInMillis(entry.getAttrs().getATime() * 1000l);
                remoteFile.setAccessTime(calendar.getTime());

                calendar.setTimeInMillis(entry.getAttrs().getMTime() * 1000l);
                remoteFile.setModificationTime(calendar.getTime());

                list.add(remoteFile);
            }

            return list;
        } catch (SftpException e) {
            throw new GosException(e);
        }
    }

    @Override
    public CdrFile download(RemoteFile file) throws GosException {
        try {
            if (incremental)
                return downloadIncremental(file);
            else
                return downloadNoIncremental(file);
        } catch (Exception e) {
            throw new GosException(e);
        }
    }

    private CdrFile downloadNoIncremental(RemoteFile file) throws SftpException {
        File localFile = new File(localDir + file.getFilename());

        if (!localFile.exists()) {
            sftpChannel.lcd(localDir);
            sftpChannel.get(file.getFilename(), file.getFilename());

            return new CdrFile(localFile);
        } else {
            System.out.println("Existe el fichero " + file.getFilename());
            return null;
        }
    }

    private CdrFile downloadIncremental(RemoteFile file) throws SftpException {
        CdrFile localFile = new CdrFile(new File(localDir + file.getFilename()));

        sftpChannel.lcd(localDir);

        if (localFile.getFile().exists()) {
            System.out.println("Descarga incremental");
            System.out.println("Existe el fichero " + file.getFilename());

            if (localFile.getFile().length() > file.getSize()) {
                System.out.println("El fichero local es MAYOR que el fichero remoto");
                sftpChannel.get(file.getFilename(), file.getFilename());
            } else if (localFile.getFile().length() < file.getSize()) {
                System.out.println("El fichero local es MENOR que el fichero remoto");
                localFile.setPosition(localFile.getFile().length());
                sftpChannel.get(file.getFilename(), file.getFilename(), null, ChannelSftp.RESUME);
            } else {
                System.out.println("El fichero local es IGUAL que el fichero remoto");
                localFile.setPosition(localFile.getFile().length());
            }
        } else {
            sftpChannel.get(file.getFilename(), file.getFilename());
        }

        return localFile;
    }

    @Override
    public void disconnect() {
        if (sftpChannel != null) {
            try {
                sftpChannel.disconnect();
            } catch (Exception e) {
                // No hacemos nada
            }
        }

        if (session != null) {
            try {
                session.disconnect();
            } catch (Exception e) {
                // No hacemos nada
            }
        }
    }

    public boolean isIncremental() {
        return incremental;
    }

    public void setIncremental(boolean incremental) {
        this.incremental = incremental;
    }
}
