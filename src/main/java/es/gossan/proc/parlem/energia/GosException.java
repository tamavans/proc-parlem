package es.gossan.proc.parlem.energia;

public class GosException extends Exception {

    /**
     * 
     */
    private static final long serialVersionUID = -2043347729451020579L;

    private int value;

    public GosException() {
        super();
    }

    public GosException(Exception ex) {
        super(ex);
    }

    public GosException(String message, Exception ex) {
        super(message, ex);
    }

    public GosException(String message) {
        super(message);
    }

    public GosException(Exception ex, String message, int value) {
        this(message, ex);
        this.value = value;
    }

    public GosException(Exception ex, String message) {
        this(message, ex);
    }

    public GosException(String message, int value) {
        this(message, null);
        this.value = value;
    }

    /**
     * @return the value
     */
    public int getValue() {
        return value;
    }

    /**
     * @param value
     *            the value to set
     */
    public void setValue(int value) {
        this.value = value;
    }

}
