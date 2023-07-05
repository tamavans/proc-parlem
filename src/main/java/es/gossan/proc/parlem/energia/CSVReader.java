package es.gossan.proc.parlem.energia;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

public class CSVReader implements Closeable {

    public CSVReader() {
        // TODO Auto-generated constructor stub
    }

    private BufferedReader br;

    private boolean hasNext = true;

    private char separatorChar;

    private char quoteChar;

    private int skipLines;

    private boolean linesSkiped;

    private char escapeCharacter;

    /** The default separator to use if none is supplied to the constructor. */
    public static final char DEFAULT_SEPARATOR_CHAR = ',';

    /**
     * The default quote character to use if none is supplied to the constructor.
     */
    public static final char DEFAULT_QUOTE_CHAR = '"';

    /**
     * The default line to start reading.
     */
    public static final int DEFAULT_SKIP_LINES = 0;

    /**
     * The default escape character to use if none is supplied to the constructor.
     */
    public static final char DEFAULT_ESCAPE_QUOTE_CHAR = '\\';

    /**
     * Constructs CSVReader using a comma for the separator.
     * 
     * @param reader
     *            the reader to an underlying CSV source.
     */
    public CSVReader(Reader reader) {
        this(reader, DEFAULT_SEPARATOR_CHAR, DEFAULT_QUOTE_CHAR, DEFAULT_SKIP_LINES);
    }

    public CSVReader(Reader reader, char separatorChar) {
        this(reader, separatorChar, DEFAULT_QUOTE_CHAR, DEFAULT_SKIP_LINES);
    }

    public CSVReader(Reader reader, char separatorChar, char quoteChar, int skipLines) {
        this(reader, separatorChar, quoteChar, skipLines, DEFAULT_ESCAPE_QUOTE_CHAR);
    }

    /**
     * Constructs CSVReader with supplied separator and quote char.
     * 
     * @param reader
     *            the reader to an underlying CSV source.
     * @param separatorChar
     *            the delimiter to use for separating entries
     * @param quoteChar
     *            the character to use for quoted elements
     * @param skipLines
     *            the line number to skip for start reading
     * @param escapeQuoteChar
     *            escape character to use
     */
    public CSVReader(Reader reader, char separatorChar, char quoteChar, int skipLines, char escapeQuoteChar) {
        this.br = new BufferedReader(reader);
        this.separatorChar = separatorChar;
        this.quoteChar = quoteChar;
        this.skipLines = skipLines;
        this.escapeCharacter = escapeQuoteChar;
    }

    /**
     * Reads the next line from the buffer and converts to a string array.
     * 
     * @return a string array with each comma-separated element as a separate entry.
     * 
     * @throws IOException
     *             if bad things happen during the read
     */
    public String[] readNext() throws IOException {

        String nextLine = getNextLine();
        return hasNext ? parseLine(nextLine) : null;
    }

    /**
     * Reads the next line from the file.
     * 
     * @return the next line from the file without trailing newline
     * @throws IOException
     *             if bad things happen during the read
     */
    private String getNextLine() throws IOException {
        if (!this.linesSkiped) {
            for (int i = 0; i < skipLines; i++) {
                br.readLine();
            }
            this.linesSkiped = true;
        }
        String nextLine = br.readLine();
        if (nextLine == null) {
            hasNext = false;
        }
        return hasNext ? nextLine : null;
    }

    /**
     * Parses an incoming String and returns an array of elements.
     * 
     * @param nextLine
     *            the string to parse
     * @return the comma-tokenized list of elements, or null if nextLine is null
     * @throws IOException
     *             if bad things happen during the read
     */
    private String[] parseLine(String nextLine) throws IOException {

        if (nextLine == null) {
            return null;
        }

        List<String> tokensOnThisLine = new ArrayList<>();
        StringBuffer sb = new StringBuffer();
        boolean inQuotes = false;
        do {
            if (inQuotes) {
                // continuing a quoted section, reappend newline
                sb.append("\n");
                nextLine = getNextLine();
                if (nextLine == null)
                    break;
            }
            for (int i = 0; i < nextLine.length(); i++) {

                char c = nextLine.charAt(i);
                if ((c == quoteChar && (i == 0 || nextLine.charAt(i - 1) != escapeCharacter))) {
                    // this gets complex... the quote may end a quoted block, or escape another quote.
                    // do a 1-char lookahead:
                    if (inQuotes // we are in quotes, therefore there can be escaped quotes in here.
                            && nextLine.length() > (i + 1) // there is indeed another character to check.
                            && nextLine.charAt(i + 1) == quoteChar) { // ..and that char. is a quote also.
                        // we have two quote chars in a row == one quote char, so consume them both and
                        // put one on the token. we do *not* exit the quoted text.
                        sb.append(nextLine.charAt(i + 1));
                        i++;
                    } else {
                        inQuotes = !inQuotes;
                        // the tricky case of an embedded quote in the middle: a,bc"d"ef,g
                        if (i > 2 // not on the begining of the line
                                && nextLine.charAt(i - 1) != separatorChar // not at the begining of an escape sequence
                                && nextLine.length() > (i + 1) && nextLine.charAt(i + 1) != separatorChar // not at the end of an escape sequence
                        ) {
                            sb.append(c);
                        }
                    }
                } else if (c == separatorChar && !inQuotes) {
                    tokensOnThisLine.add(sb.toString());
                    sb = new StringBuffer(); // start work on next token
                } else if (c == escapeCharacter && nextLine.charAt(i + 1) == quoteChar) {
                    // Nos saltamos el carácter
                } else {
                    sb.append(c);
                }
            }
        } while (inQuotes);
        tokensOnThisLine.add(sb.toString());
        return (String[]) tokensOnThisLine.toArray(new String[0]);

    }

    /**
     * Closes the underlying reader.
     * 
     * @throws IOException
     *             if the close fails
     */
    public void close() throws IOException {
        br.close();
    }
}
