package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

/**
 * FLUJO :
 * 1. MTSA → TranslateToSpectra → /tmp/filename.spectra
 * 2. MTSA → SpectraBDDParserAdapter invoca spectra-bdd-parser.jar
 * 3. spectra-bdd-parser INTERNAMENTE (vía SpectraCliOrchestrator):
 *    - Ejecuta: java -jar spectra-cli.jar -i input.spectra -o output/jit/modelo/
 *    - Genera: fixpoints.bdd, justice.bdd, trans.bdd, vars.doms, sizes
 *    - Lee esos BDDs con JitExplorer
 *    - Genera: controller.lts (o .spectra/.table según formato)
 * 4. MTSA lee el controller generado
 *
 * @author Bruno Gomez
 */
public class SpectraBDDParserAdapter {

    private final String parserJarPath;
    private boolean debug = false;

    /**
     * Constructor con path desde system property.
     */
    public SpectraBDDParserAdapter() {
        this.parserJarPath = System.getProperty("mtsa.spectra.parser.jar.path",
            "spectra-bdd-parser.jar");
    }

    /**
     * Constructor con path explícito.
     */
    public SpectraBDDParserAdapter(String parserJarPath) {
        this.parserJarPath = parserJarPath;
    }

    /**
     * Parsear desde archivo .spectra (con síntesis interna).
     *
     * El parser internamente:
     * 1. Ejecuta spectra-cli para sintetizar
     * 2. Lee los BDDs generados
     * 3. Genera el controller en el formato solicitado
     *
     * @param spectraFilePath Archivo .spectra generado por MTSA
     * @param spectraCliJar Path a spectra-cli.jar
     * @param outputFormat lts, spectra, o table
     * @return ParseResult con el controller generado
     */
    public ParseResult parseFromSpectra(String spectraFilePath,
                                       String spectraCliJar,
                                       String outputFormat)
            throws SpectraParserException {

        validateInputs(spectraFilePath, spectraCliJar, outputFormat);

        String outputDir = createTempDir();
        List<String> command = buildCommand(spectraFilePath, spectraCliJar, outputDir, outputFormat);

        if (debug) {
            System.out.println("[SpectraBDDParser] Command: " + String.join(" ", command));
        }

        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);

            long start = System.currentTimeMillis();
            Process process = pb.start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    if (debug) {
                        System.out.println("[Parser] " + line);
                    }
                }
            }

            int exitCode = process.waitFor();
            long elapsed = System.currentTimeMillis() - start;

            if (exitCode != 0) {
                throw new SpectraParserException(
                    "Parser failed with exit code " + exitCode + "\nOutput:\n" + output);
            }

            String content = findAndReadOutput(outputDir, outputFormat);

            return new ParseResult(content, outputFormat, exitCode, elapsed, output.toString());

        } catch (IOException e) {
            throw new SpectraParserException("Failed to execute parser: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SpectraParserException("Parser interrupted", e);
        }
    }

    /**
     * Construir comando para el parser.
     * Según ParserConfiguration.java:
     * - parser-config.spectra-path: archivo .spectra
     * - parser-config.cli-jar: path a spectra-cli.jar
     * - parser-config.output-path: donde generar todo
     * - parser-config.output-format: lts/spectra/table
     */
    private List<String> buildCommand(String spectraFile, String cliJar,
                                     String outputDir, String format) {
        List<String> cmd = new ArrayList<>();
        cmd.add("java");
        cmd.add("-jar");
        cmd.add(parserJarPath);

        cmd.add("--parser-config.spectra-path=" + spectraFile);
        cmd.add("--parser-config.cli-jar=" + cliJar);
        cmd.add("--parser-config.output-path=" + outputDir);
        cmd.add("--parser-config.output=" + outputDir);
        cmd.add("--parser-config.output-format=" + format);

        if (debug) {
            cmd.add("--parser-config.debug=true");
        }

        return cmd;
    }

    private String createTempDir() {
        try {
            Path temp = Files.createTempDirectory("mtsa-spectra-");
            return temp.toAbsolutePath().toString();
        } catch (IOException e) {
            return "/tmp/mtsa-spectra-" + System.currentTimeMillis();
        }
    }

    private void validateInputs(String spectraFile, String cliJar, String format)
            throws SpectraParserException {
        if (spectraFile == null || spectraFile.isEmpty()) {
            throw new SpectraParserException("Spectra file path cannot be null/empty");
        }

        File file = new File(spectraFile);
        if (!file.exists()) {
            throw new SpectraParserException("Spectra file not found: " + spectraFile);
        }

        if (cliJar == null || cliJar.isEmpty()) {
            throw new SpectraParserException("Spectra CLI JAR path cannot be null/empty");
        }

        File cli = new File(cliJar);
        if (!cli.exists()) {
            throw new SpectraParserException("Spectra CLI JAR not found: " + cliJar);
        }

        if (!Arrays.asList("lts", "spectra", "table").contains(format)) {
            throw new SpectraParserException(
                "Invalid format: " + format + ". Must be: lts, spectra, or table");
        }

        File jar = new File(parserJarPath);
        if (!jar.exists()) {
            throw new SpectraParserException(
                "Parser JAR not found: " + parserJarPath +
                "\nSet: -Dmtsa.spectra.parser.jar.path=/path/to/spectra-bdd-parser.jar");
        }
    }

    /**
     * Buscar y leer el archivo de salida generado por el parser.
     */
    private String findAndReadOutput(String outputDir, String format)
            throws IOException, SpectraParserException {

        String[] possibleNames = {
            "controller." + format,
            "tabla.txt"  // nombre por defecto para table
        };

        Path outputDirPath = Paths.get(outputDir);
        try (Stream<Path> paths = Files.walk(outputDirPath)) {
            Optional<Path> found = paths
                .filter(Files::isRegularFile)
                .filter(p -> {
                    String name = p.getFileName().toString();
                    for (String possible : possibleNames) {
                        if (name.equals(possible) || name.endsWith("." + format)) {
                            return true;
                        }
                    }
                    return false;
                })
                .findFirst();

            if (found.isPresent()) {
                return new String(Files.readAllBytes(found.get()));
            }
        }

        throw new SpectraParserException(
            "Output file not found in " + outputDir);
    }

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    /**
     * Resultado del parsing.
     * TODO: chequear si hay que mover a otro paquete.
     */
    public static class ParseResult {
        private final String content;
        private final String format;
        private final int exitCode;
        private final long executionTimeMs;
        private final String parserOutput;

        public ParseResult(String content, String format, int exitCode,
                          long executionTimeMs, String parserOutput) {
            this.content = content;
            this.format = format;
            this.exitCode = exitCode;
            this.executionTimeMs = executionTimeMs;
            this.parserOutput = parserOutput;
        }

        public String getContent() { return content; }
        public String getFormat() { return format; }
        public int getExitCode() { return exitCode; }
        public long getExecutionTimeMs() { return executionTimeMs; }
        public String getParserOutput() { return parserOutput; }
        public boolean isSuccess() { return exitCode == 0; }

        @Override
        public String toString() {
            return "ParseResult{format='" + format + "', exitCode=" + exitCode +
                   ", time=" + executionTimeMs + "ms, size=" +
                   (content != null ? content.length() : 0) + " chars}";
        }
    }

    /**
     * Excepción del parser.
     * TODO: chequear si hay que mover a otro paquete.
     */
    public static class SpectraParserException extends Exception {
        public SpectraParserException(String message) {
            super(message);
        }

        public SpectraParserException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

