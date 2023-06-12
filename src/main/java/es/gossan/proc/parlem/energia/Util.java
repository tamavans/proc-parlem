package es.gossan.proc.parlem.energia;

import org.apache.commons.lang3.StringUtils;

public class Util {

    private static final String DIRECTORY_SEPARATOR_CHAR = "/";

    private Util() {

    }

    public static double redondearDecimales(double pValor, int pNumeroDecimales) {
        return Math.round(pValor * Math.pow(10, pNumeroDecimales)) / Math.pow(10, pNumeroDecimales);
    }

    /**
     * Calcula el número de segundos de una hora dada.
     * 
     * @param hora
     *            Hora a pasar a segundos. El formato será HH:MI:SS o HHMISS
     */
    public static int horaToSegundos(String hora) {
        hora = hora.replace(":", "");

        return Integer.parseInt(hora.substring(0, 2)) * 3600 + Integer.parseInt(hora.substring(2, 4)) * 60 + Integer.parseInt(hora.substring(4, 6));
    }

    public static String limpiarPrefijoEspana(String telefono) {
        return StringUtils.removeStart(StringUtils.removeStart(StringUtils.removeStart(telefono, "34"), "+34"), "0034");
    }

    public static String addEndDirectorySeparatorChar(String path) {
        path = path.trim();

        if (path.endsWith(DIRECTORY_SEPARATOR_CHAR))
            return path;
        else
            return path + DIRECTORY_SEPARATOR_CHAR;
    }

    public static String removeEndDirectorySeparatorChar(String path) {
        path = path.trim();

        if (path.endsWith(DIRECTORY_SEPARATOR_CHAR))
            return StringUtils.removeEnd(path, DIRECTORY_SEPARATOR_CHAR);
        else
            return path;
    }
}
