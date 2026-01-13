package MTSTools.ac.ic.doc.mtstools.utils;

// Despues ver donde meter estas cosas

public class Valen {
    public static Integer log2(Long n) {
        return Math.max(1, (int) Math.ceil(Math.log(n) / Math.log(2)));
    }
    public static Integer log2(Integer n) {
        return Math.max(1, (int) Math.ceil(Math.log(n) / Math.log(2)));
    }
}
