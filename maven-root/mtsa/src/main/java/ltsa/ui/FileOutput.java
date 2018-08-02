package ltsa.ui;

import ltsa.lts.LTSOutput;

import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;

/**
 * An implementation of LTSOutput which is convenient for command-line
 * execution.
 */
public class FileOutput implements LTSOutput {

    private PrintWriter writer;

    public FileOutput(String filename) throws FileNotFoundException, UnsupportedEncodingException {
        writer = new PrintWriter(filename, "UTF-8");
    }

    public void out(String s) {
        writer.append(s);
    }
    public void outln(String s) {
        writer.println(s);
    }
    public void clearOutput() { }

    public void close () {
        writer.close();
    }
}

