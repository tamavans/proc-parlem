package es.gossan.proc.parlem.energia;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.codec.binary.Hex;

public class ReaderCSV implements IReader {

    private Charset charset;
    private char separator;
    private char quoteCharacter;
    private int skipLine;

    public ReaderCSV() {
        charset = StandardCharsets.UTF_8;
        separator = CSVReader.DEFAULT_SEPARATOR;
        quoteCharacter = CSVReader.DEFAULT_QUOTE_CHARACTER;
        skipLine = CSVReader.DEFAULT_SKIP_LINES;
    }

    public ReaderCSV(Charset charset, char csvSeparator, char csvQuoteCharacter, int csvSkipLine) {
        this.charset = charset;
        this.separator = csvSeparator;
        this.quoteCharacter = csvQuoteCharacter;
        this.skipLine = csvSkipLine;
    }

    @Override
    public List<List<String>> readCdr(CdrFile cdrFile) throws GosException {
        try {
            if (cdrFile.getPosition() != null && cdrFile.getPosition() > 0)
                return readIncremental(cdrFile);
            else
                return read(cdrFile);
        } catch (Exception e) {
            throw new GosException(e);
        }
    }

    private List<List<String>> read(CdrFile cdrFile) throws IOException {
        List<List<String>> list = new ArrayList<>();

        if (charset == StandardCharsets.UTF_8) {
            removeBom(Paths.get(cdrFile.getFile().getPath()));
        }

        try (FileInputStream fileImputStream = new FileInputStream(cdrFile.getFile())) {

            CSVReader reader = new CSVReader(new InputStreamReader(fileImputStream, charset), separator, quoteCharacter, skipLine);

            String[] row;
            while ((row = reader.readNext()) != null) {
                list.add(Arrays.asList(row));
            }

            reader.close();
        }

        return list;
    }

    private List<List<String>> readIncremental(CdrFile cdrFile) throws IOException {
        List<List<String>> list = new ArrayList<>();

        if (charset == StandardCharsets.UTF_8) {
            removeBom(Paths.get(cdrFile.getFile().getPath()));
        }

        try (RandomAccessFile randomFile = new RandomAccessFile(cdrFile.getFile(), "r")) {

            if (cdrFile.getPosition() != randomFile.length()) {

                long posicion = cdrFile.getPosition();

                if (cdrFile.getPosition() > randomFile.length())
                    posicion = 0;

                randomFile.seek(posicion);

                long skipLineLocal = 0;
                if (posicion == 0)
                    skipLineLocal = skipLine;

                InputStreamReader inputStreamReader = new InputStreamReader(new FileInputStream(randomFile.getFD()), charset);

                try (BufferedReader buffereReader = new BufferedReader(inputStreamReader)) {
                    String line;
                    String[] row;
                    while ((line = buffereReader.readLine()) != null) {
                        if (skipLineLocal == 0) {
                            if ((row = new CSVReader(new StringReader(line), separator, quoteCharacter, 0).readNext()) != null) {
                                list.add(Arrays.asList(row));
                            }
                        } else {
                            skipLineLocal--;
                        }
                    }
                }
            }
        }

        return list;
    }

    private boolean isContainBOM(Path path) throws IOException {

        if (Files.notExists(path)) {
            throw new IllegalArgumentException("Path: " + path + " does not exists!");
        }

        boolean result = false;

        byte[] bom = new byte[3];
        try (InputStream is = new FileInputStream(path.toFile())) {

            // read 3 bytes of a file.
            is.read(bom);

            // BOM encoded as ef bb bf
            String content = new String(Hex.encodeHex(bom));
            if ("efbbbf".equalsIgnoreCase(content)) {
                result = true;
            }

        }

        return result;
    }

    private void removeBom(Path path) throws IOException {
        if (isContainBOM(path)) {
            byte[] bytes = Files.readAllBytes(path);

            ByteBuffer bb = ByteBuffer.wrap(bytes);

            byte[] bom = new byte[3];
            // get the first 3 bytes
            bb.get(bom, 0, bom.length);

            // remaining
            byte[] contentAfterFirst3Bytes = new byte[bytes.length - 3];
            bb.get(contentAfterFirst3Bytes, 0, contentAfterFirst3Bytes.length);

            // override the same path
            Files.write(path, contentAfterFirst3Bytes);
        }
    }
}
