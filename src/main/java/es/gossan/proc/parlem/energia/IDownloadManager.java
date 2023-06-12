package es.gossan.proc.parlem.energia;

import java.util.List;

public interface IDownloadManager {
    void connect() throws GosException;

    List<RemoteFile> ls() throws GosException;

    /**
     * Realiza la descarga del fichero y devuelve el fichero local si este ha podido ser descargado
     */
    CdrFile download(RemoteFile file) throws GosException;

    void disconnect();
}
