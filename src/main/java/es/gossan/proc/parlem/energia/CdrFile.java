package es.gossan.proc.parlem.energia;

import java.io.File;

public class CdrFile {
    private File file;
    private Long position; // Posición desde la que se leera el fichero, si es nulo se lee el fichero al completo

    public CdrFile(File file) {
        this.file = file;
    }

    public CdrFile(File file, long position) {
        this.file = file;
        this.position = position;
    }

    public File getFile() {
        return file;
    }

    public void setFile(File file) {
        this.file = file;
    }

    public Long getPosition() {
        return position;
    }

    public void setPosition(Long position) {
        this.position = position;
    }
}
