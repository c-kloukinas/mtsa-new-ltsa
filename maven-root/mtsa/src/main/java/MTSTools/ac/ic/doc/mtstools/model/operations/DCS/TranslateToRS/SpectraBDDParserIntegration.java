package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.*;

import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Clase de integración para el workflow MTSA → Spectra → Parser.
 * Soporta dos modos:
 * 1. Modo simplificado: parseFromSpectra (síntesis interna con SpectraCliOrchestrator)
 * 2. Modo CLI completo: executeWithFullCLIParams (parámetros explícitos para JIT controller)
 *
 * @author Bruno Gomez
 */
public class SpectraBDDParserIntegration {

    private static final String FSP_NAME = "C";
    private final LTSOutput output;

    private boolean debugMode = true;


    public SpectraBDDParserIntegration(LTSOutput output) {
        this.output = output;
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
     * @param enableMtsaGuide Si activar MTSA guide
     * @return LTS format Controller
     */
    public void synthesizeWithFullCLIParams(CompositeState compositeState, List<MTS<Long, String>> ltss, boolean enableMtsaGuide) throws Exception {

        long startTime = System.currentTimeMillis();

        // Resolve paths internally to avoid leaking config to callers
        String inputBasePath = resolveInputBasePath();
        String outputPath = resolveOutputPath();
        String logPath = resolveLogPath(outputPath);
        String spectraCliJar = resolveSpectraCliJar(inputBasePath);
        String parserJar = resolveParserJarPath(inputBasePath);
        String actionVar = resolveActionVar();

        // Paso 1: El .spectra ya fue generado por el caller (para evitar doble traducción).
        validateIfSpectraWasTranslated(inputBasePath);
        output.outln("=== Step 1/3: MTSA to Spectra translated ===");

        // Paso 2 y 3: Ejecutar parser con parámetros CLI completos
        output.outln("\n=== Step 2/3: Preparing Spectra synthesis ===");
        List<String> command = buildFullCLICommand(spectraCliJar, parserJar,
                                                   inputBasePath, outputPath, logPath,
                                                   enableMtsaGuide, actionVar, resolveNativeLibPath());

        if (debugMode) {
            output.outln("\nExecuting command:");
            output.outln(String.join(" \\\n  ", command));
        }

        writeMtsAutomatonFile(inputBasePath, ltss);

        StringBuilder parserOutput = new StringBuilder();
        int exitCode = executeParser(command, parserOutput);
        output.outln("=== Step 3/3: Parsing BDD to LTS ===");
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
            output.outln("File: " + ltsFile.getName());
            output.outln("Size: " + ltsFile.length() + " bytes");

            FileInput lts = new FileInput(ltsFile);
            LTSOutput output = new LTSOuputImpl();
            LTSCompiler compiled = new LTSCompiler(lts, output, ".");
            compiled.compile();

            Vector<CompactState> vector = new Vector<>();
            CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);
            compositeStateC.compose(output);
            vector.add(compositeStateC.getComposition());
            compositeState.setMachines(vector);
            compositeState.compose(output);
            readFileContent(ltsFile);
            //removeJitFilesGenerated(inputBasePath);

        } else {
            output.outln("\n=== WARNING: Controller file not found ===");
            output.outln("Expected in: " + outputPath);
            output.outln("\nParser output:\n" + parserOutput);
            throw new Exception("Controller LTS file not generated");
        }
    }

    private void writeMtsAutomatonFile(String inputBasePath, List<MTS<Long, String>> ltss) throws IOException {
        File dest = Paths.get(inputBasePath, "mtsa-automaton-trans.txt").toFile();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(dest))) {
            writer.write(ltss.toString());
        }
        output.outln("Written MTS oracle: " + dest.getAbsolutePath());
    }

    private int executeParser(List<String> command, StringBuilder parserOutput) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        // Capturar output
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
        return exitCode;
    }

    private void removeJitFilesGenerated(String inputBasePath) {
        // Cleanup synthesized artifacts after adapter initialization
        Path synthFiles = Paths.get(inputBasePath, "synth","jit","filename");
        try (var walk = java.nio.file.Files.walk(synthFiles)) {
            walk.sorted(java.util.Comparator.reverseOrder())
                    .filter(p -> !p.equals(synthFiles)) // keep the root directory
                    .forEach(p -> {
                        try { java.nio.file.Files.deleteIfExists(p); }
                        catch (Exception ex) { output.outln(String.format("Failed to delete %s: %s", p, ex.getMessage())); }
                    });
        } catch (Exception ex) {
            output.outln(String.format("Failed to clean synthesized files under %s: %s", synthFiles, ex.getMessage()));
        }
    }

    private String resolveActionVar() {
        return System.getProperty("mtsa.spectra.action.var", "l_e");
    }

    private static void validateIfSpectraWasTranslated(String inputBasePath) throws Exception {
        String spectraFile = Paths.get(inputBasePath, "filename.spectra").toString();
        File spectraFileObj = new File(spectraFile);
        if (!spectraFileObj.exists()) {
            throw new Exception("Spectra file not generated: " + spectraFile);
        }
    }

    /**
     * Construye el comando CLI completo con todos los parámetros.
     */
    private List<String> buildFullCLICommand(String spectraCliJar,
                                             String parserJar, String inputBasePath,
                                             String outputPath, String logPath,
                                             boolean enableMtsaGuide, String actionVar, String nativeLibPath) {
        List<String> command = new ArrayList<>();

        // Prefer system java; caller can override JAVA_HOME if needed
        command.add("java");
        command.add("--enable-native-access=ALL-UNNAMED");
        command.add("-Djava.library.path=" + nativeLibPath);
        command.add("-jar");
        command.add(parserJar);

        // Parser config con nuevos parámetros
        command.add("--parser-config.output-format=lts");
        command.add("--parser-config.output=" + outputPath);
        command.add("--parser-config.log=" + logPath);
        command.add("--parser-config.input-base=" + inputBasePath);
        command.add("--parser-config.cli-jar=" + spectraCliJar);
        if (enableMtsaGuide) {
            command.add("--parser-config.mtsa-guide-enabled=true");
        }
        if (actionVar != null && !actionVar.isEmpty()) {
            command.add("--parser-config.action-var=" + actionVar);
        }

        return command;
    }

    private String resolveInputBasePath() throws FileNotFoundException {
        return resolvePathWithCandidate(
                "mtsa.spectra.input.base.path",
                 "input"
        );
    }

    private String resolveOutputPath() throws FileNotFoundException {
        return resolvePathWithCandidate(
                "mtsa.spectra.output.path",
                 "out"
        );
    }

    private String resolveNativeLibPath() throws FileNotFoundException {
        return resolvePathWithCandidate(
                "mtsa.spectra.native.path",
                "native"
        );
    }

    private String resolveLogPath(String outputPath) {
        return System.getProperty("mtsa.spectra.log.path", outputPath + File.separator + "log.txt");
    }

    private String resolveJarPath(String inputBasePath, String propertyName, String jarName) throws FileNotFoundException {
        String prop = System.getProperty(propertyName);
        if (prop != null && !prop.isEmpty()) {
            return prop;
        }
        File resourcesDir = new File(inputBasePath).getParentFile();
        if (resourcesDir != null) {
            File cand = new File(resourcesDir, jarName);
            if (cand.exists()) {
                return cand.getAbsolutePath();
            }
        }
        String cliPathCandidate = new File("maven-root", "mtsa" + File.separator + "SpectraEngineResources" + File.separator + jarName).toString();
        if (new File(cliPathCandidate).exists()) {
            return new File(cliPathCandidate).getAbsolutePath();
        }

        throw new FileNotFoundException(jarName+" not found. Please set '"+propertyName+"' system property.");
    }

    private String resolveSpectraCliJar(String inputBasePath) throws FileNotFoundException {
        return resolveJarPath(inputBasePath, "mtsa.spectra.cli.jar.path", "spectra-cli.jar");
    }

    private String resolveParserJarPath(String inputBasePath) throws FileNotFoundException {
        return resolveJarPath(inputBasePath, "mtsa.spectra.parser.jar.path", "spectra-bdd-parser.jar");
   }

    private String resolvePathWithCandidate(String systemPropertyKey, String candidate) throws FileNotFoundException {
        if (systemPropertyKey != null) {
            String prop = System.getProperty(systemPropertyKey);
            if (prop != null && !prop.isEmpty()) {
                return prop;
            }
        }
        File f = new File(java.nio.file.Paths.get("maven-root", "mtsa", "SpectraEngineResources",candidate).toString());
        if (f.exists()) {
            return f.getAbsolutePath();
        }

        throw new FileNotFoundException("Path not found: " + candidate +
                (systemPropertyKey != null ? " (also check system property '" + systemPropertyKey + "')" : ""));
    }

    private File findGeneratedLTSFile(File dirOrFile) {
        if (dirOrFile.exists()) {
            if (dirOrFile.isFile() && dirOrFile.getName().endsWith("automata.lts")) {
                return dirOrFile;
            }
            // if a file named <output>.lts exists
            if (!dirOrFile.isDirectory()) {
                File maybeLts = new File(dirOrFile.getPath() + (dirOrFile.getPath().endsWith(".lts") ? "" : ".lts"));
                if (maybeLts.exists()) {
                    return maybeLts;
                }
            }
        }

        // Treat as directory search (recursive)
        File dir = dirOrFile;
        if (!dir.exists() || !dir.isDirectory()) {
            return null;
        }

        File[] ltsFiles = dir.listFiles((d, name) -> name.endsWith("automata.lts"));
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

    public class LTSOuputImpl implements LTSOutput {
        private StringBuffer output = new StringBuffer();

        public void clearOutput() {}

        public void out(String str) {
            output.append(str);
            System.out.print(str);
        }

        public void outln(String str) {
            output.append(str).append("\r");
            System.out.println(str);
        }

        @Override
        public String toString() {
            return output.toString();
        }

        public boolean empty() {
            return (output.length() == 0);
        }
    }

}