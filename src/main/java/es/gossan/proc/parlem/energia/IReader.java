package es.gossan.proc.parlem.energia;

import java.util.List;

public interface IReader {
    List<List<String>> readCdr(CdrFile cdrsLoaderFile) throws GosException;
}
