package MTSSynthesis.ar.dc.uba.output;

import ltsa.lts.LTSOutput;

import java.io.*;

/**
 * Created by ezecastellano on 7/6/17.
 */
public class TextFile implements LTSOutput, Closeable{
    private BufferedWriter writer;
    private File file;
    private FileWriter fileWriter;
    private PrintWriter printWriter;
    public TextFile(String name) throws IOException{
        file = new File(name);
        fileWriter = new FileWriter(file, true);
        writer = new BufferedWriter(fileWriter);
        printWriter = new PrintWriter(writer, true);

    }

    @Override
    public void close() throws IOException {
        printWriter.close();
        writer.close();
        fileWriter.close();
    }

    @Override
    public void out(String str) {
        printWriter.append(str);

    }

    @Override
    public void outln(String str) {
        printWriter.append(str);
        printWriter.println();
    }

    @Override
    public void clearOutput() {
        file.delete();
    }
}
