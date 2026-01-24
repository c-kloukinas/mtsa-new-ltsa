package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import ltsa.lts.LTSOutput;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Clase de integración para el workflow MTSA → Spectra → Parser.
 * Soporta dos modos:
 * 1. Modo simplificado: parseFromSpectra (síntesis interna con SpectraCliOrchestrator)
 * 2. Modo CLI completo: executeWithFullCLIParams (parámetros explícitos para JIT controller)
 *
 * @author Bruno Gomez
 */
public class SpectraBDDParserIntegration {

    private final LTSOutput output;
    private final TranslateToSpectra<Long, String> translator;
    private final String parserJarPath;

    private boolean debugMode = false;

    public SpectraBDDParserIntegration(LTSOutput output) {
        this.output = output;
        this.translator = new TranslateToSpectra<>();
        this.parserJarPath = System.getProperty("mtsa.spectra.parser.jar.path",
            "spectra-bdd-parser.jar");
    }

    public SpectraBDDParserIntegration(LTSOutput output, String parserJarPath) {
        this.output = output;
        this.translator = new TranslateToSpectra<>();
        this.parserJarPath = parserJarPath;
    }

    /**
     * Workflow con parámetros CLI completos (modo JIT controller).
     * Ejecuta el comando equivalente a:
     * java -jar spectra-bdd-parser.jar \
     *   --path=<basePath> \
     *   --parser-config.from-jit-controller.enabled=true \
     *   --parser-config.output-format=lts \
     *   --parser-config.output=<outputPath> \
     *   --parser-config.log=<outputPath>/log.txt \
     *   --parser-config.action-var=l_e \
     *   --jit-config.spectra-path=<spectraFile> \
     *   --jit-config.cli-jar=<spectraCliJar> \
     *   --jit-config.output-path=<synthesisPath> \
     *   --parser-config.mtsa-guide-enabled=<true/false>
     *
     * @param ltss Modelos MTS
     * @param controllableActions Acciones controlables
     * @param assumptions Assumptions GR(1)
     * @param guarantees Guarantees GR(1)
     * @param spectraCliJar Path a spectra-cli.jar
     * @param basePath Path base para archivos (equivalente a --path)
     * @param synthesisPath Path donde generar archivos de síntesis
     * @param outputPath Path donde generar el controlador LTS
     * @param enableMtsaGuide Si activar MTSA guide
     * @return Controller en formato LTS
     */
    public String synthesizeWithFullCLIParams(List<MTS<Long, String>> ltss,
                                             Set controllableActions,
                                             List<Formula> assumptions,
                                             List<Formula> guarantees,
                                             String spectraCliJar,
                                             String basePath,
                                             String synthesisPath,
                                             String outputPath,
                                             boolean enableMtsaGuide) throws Exception {

        long startTime = System.currentTimeMillis();

        // Paso 1: Traducir a Spectra
        output.outln("=== Step 1/3: Translating MTSA to Spectra ===");
        translator.translate(ltss, controllableActions, assumptions, guarantees);
        // TranslateToSpectra genera el archivo en /tmp/filename.spectra
        String spectraFile = "/tmp/filename.spectra";
        output.outln("Generated: " + spectraFile);

        // Verificar que el archivo existe
        File spectraFileObj = new File(spectraFile);
        if (!spectraFileObj.exists()) {
            throw new Exception("Spectra file not generated: " + spectraFile);
        }
        output.outln("Spectra file size: " + spectraFileObj.length() + " bytes");

        // Crear directorios si no existen
        Files.createDirectories(Paths.get(basePath));
        Files.createDirectories(Paths.get(synthesisPath));
        Files.createDirectories(Paths.get(outputPath));

        // Paso 2 y 3: Ejecutar parser con parámetros CLI completos
        output.outln("\n=== Step 2/3: Running Spectra synthesis ===");
        output.outln("=== Step 3/3: Parsing BDD to LTS ===");

        List<String> command = buildFullCLICommand(spectraFile, spectraCliJar, basePath,
                                                   synthesisPath, outputPath, enableMtsaGuide);

        if (debugMode) {
            output.outln("\nExecuting command:");
            output.outln(String.join(" \\\n  ", command));
        }

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        // Capturar output
        StringBuilder parserOutput = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                parserOutput.append(line).append("\n");
                if (debugMode) {
                    output.outln("[Parser] " + line);
                }
            }
        }

        int exitCode = process.waitFor();
        long elapsed = System.currentTimeMillis() - startTime;

        output.outln("\n=== Results ===");
        output.outln("Total time: " + elapsed + " ms");
        output.outln("Exit code: " + exitCode);

        if (exitCode != 0) {
            output.outln("\n=== ERROR: Synthesis Failed ===");
            output.outln(parserOutput.toString());
            throw new Exception("Spectra-BDD-Parser failed with exit code " + exitCode);
        }

        // Buscar y leer el archivo LTS generado
        File ltsFile = findGeneratedLTSFile(new File(outputPath));

        if (ltsFile != null && ltsFile.exists()) {
            output.outln("\n=== Controller Generated ===");
            output.outln("File: " + ltsFile.getAbsolutePath());
            output.outln("Size: " + ltsFile.length() + " bytes");

            String controllerContent = readFileContent(ltsFile);

            output.outln("\n=== Controller Preview (first 500 chars) ===");
            output.outln(controllerContent.substring(0, Math.min(500, controllerContent.length())));

            return controllerContent;
        } else {
            output.outln("\n=== WARNING: Controller file not found ===");
            output.outln("Expected in: " + outputPath);
            output.outln("\nParser output:\n" + parserOutput);
            throw new Exception("Controller LTS file not generated");
        }
    }

    /**
     * Workflow simplificado usando parseFromSpectra (síntesis interna).
     */
    public String synthesizeAndParse(List<MTS<Long, String>> ltss,
                                     Set controllableActions,
                                     List<Formula> assumptions,
                                     List<Formula> guarantees,
                                     String spectraCliJar) throws Exception {

        long startTime = System.currentTimeMillis();

        // Paso 1: Traducir a Spectra
        output.outln("=== Step 1/2: Translating MTSA to Spectra ===");
        translator.translate(ltss, controllableActions, assumptions, guarantees);
        String spectraFile = "/tmp/filename.spectra";
        output.outln("Generated: " + spectraFile);

        // Paso 2: Invocar parser (que internamente ejecuta spectra-cli)
        output.outln("\n=== Step 2/2: Synthesizing and Parsing ===");

        SpectraBDDParserAdapter parser = new SpectraBDDParserAdapter(parserJarPath);
        parser.setDebug(debugMode);

        SpectraBDDParserAdapter.ParseResult result =
            parser.parseFromSpectra(spectraFile, spectraCliJar, "lts");

        long elapsed = System.currentTimeMillis() - startTime;

        output.outln("\n=== Results ===");
        output.outln("Total time: " + elapsed + " ms");
        output.outln("Parser time: " + result.getExecutionTimeMs() + " ms");
        output.outln("Controller size: " + result.getContent().length() + " chars");

        if (!result.isSuccess()) {
            throw new Exception("Parsing failed:\n" + result.getParserOutput());
        }

        return result.getContent();
    }

    /**
     * Construye el comando CLI completo con todos los parámetros.
     */
    private List<String> buildFullCLICommand(String spectraFile, String spectraCliJar,
                                             String basePath, String synthesisPath,
                                             String outputPath, boolean enableMtsaGuide) {
        List<String> command = new ArrayList<>();

        // Usar Java del sistema actual
        command.add( "/Library/Java/JavaVirtualMachines/openjdk-24.0.1/Contents/Home/bin/java");
        command.add("-jar");
        command.add(parserJarPath);

        // Path base (directorio de trabajo)
        command.add("--path=" + basePath);

        // Parser config
        command.add("--parser-config.from-jit-controller.enabled=true");
        command.add("--parser-config.output-format=lts");
        command.add("--parser-config.output=" + outputPath);
        command.add("--parser-config.log=" + outputPath + "/log.txt");
        command.add("--parser-config.action-var=l_e");

        if (debugMode) {
            command.add("--parser-config.debug=true");
        }

        // JIT config (configuración de síntesis)
        // IMPORTANTE: spectra-path debe ser el archivo .spectra completo
        command.add("--jit-config.spectra-path=" + spectraFile);
        command.add("--jit-config.cli-jar=" + spectraCliJar);
        command.add("--jit-config.output-path=" + synthesisPath);

        // MTSA guide
        if (enableMtsaGuide) {
            command.add("--parser-config.mtsa-guide-enabled=true");
        }

        return command;
    }

    /**
     * Busca el archivo LTS generado recursivamente.
     */
    private File findGeneratedLTSFile(File dir) {
        if (!dir.exists() || !dir.isDirectory()) {
            return null;
        }

        File[] ltsFiles = dir.listFiles((d, name) -> name.endsWith(".lts"));
        if (ltsFiles != null && ltsFiles.length > 0) {
            return ltsFiles[0];
        }

        File[] subdirs = dir.listFiles(File::isDirectory);
        if (subdirs != null) {
            for (File subdir : subdirs) {
                File found = findGeneratedLTSFile(subdir);
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    /**
     * Lee el contenido de un archivo.
     */
    private String readFileContent(File file) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }

    public void setDebugMode(boolean debug) {
        this.debugMode = debug;
    }
}

