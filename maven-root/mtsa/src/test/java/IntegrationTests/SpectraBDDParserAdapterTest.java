package IntegrationTests;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS.SpectraBDDParserAdapter;
import org.junit.Before;
import org.junit.Test;
import org.junit.Ignore;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.Assert.*;

/**
 * Requirements:
 * 1. spectra-bdd-parser.jar compilado (mvn package)
 * 2. spectra-cli.jar disponible
 * 3. Archivo .spectra de prueba
 *
 * System properties:
 * - mtsa.spectra.parser.jar.path (path al parser JAR)
 *
 * @author Bruno Gomez
 */
public class SpectraBDDParserAdapterTest {

    private SpectraBDDParserAdapter adapter;
    private String testSpectraFile;
    private String spectraCliJar;

    // Actualizar estos paths según tu sistema
    private static final String PARSER_JAR_PATH =
        "/Users/brunogomez/Documents/tesis/spectra-bdd-parser/target/spectra-bdd-parser-0.0.1-SNAPSHOT.jar";
    private static final String SPECTRA_CLI_JAR_PATH =
        "/Users/brunogomez/Documents/tesis/spectra-cli.jar";

    @Before
    public void setUp() throws IOException {
        // Set system property for parser JAR
        if (System.getProperty("mtsa.spectra.parser.jar.path") == null) {
            System.setProperty("mtsa.spectra.parser.jar.path", PARSER_JAR_PATH);
        }

        adapter = new SpectraBDDParserAdapter();
        spectraCliJar = SPECTRA_CLI_JAR_PATH;

        // Create a minimal test .spectra file
        testSpectraFile = createTestSpectraFile();
    }

    /**
     * Crear archivo .spectra mínimo pero válido para testing.
     */
    private String createTestSpectraFile() throws IOException {
        File tempFile = File.createTempFile("mtsa_test_", ".spectra");
        tempFile.deleteOnExit();

        try (FileWriter writer = new FileWriter(tempFile)) {
            writer.write("spec TestController\n\n");
            writer.write("// Environment variables\n");
            writer.write("env boolean request;\n");
            writer.write("env boolean reset;\n\n");
            writer.write("// System variables\n");
            writer.write("sys boolean grant;\n\n");
            writer.write("// Initial conditions\n");
            writer.write("asm ini !request;\n");
            writer.write("asm ini !reset;\n");
            writer.write("gar ini !grant;\n\n");
            writer.write("// Safety guarantees\n");
            writer.write("gar G(grant -> request);\n");
            writer.write("gar G(reset -> next(!grant));\n\n");
            writer.write("// Liveness guarantees\n");
            writer.write("gar GF(!grant);\n");
            writer.write("gar G(request -> F(grant));\n");
        }

        return tempFile.getAbsolutePath();
    }

    @Test
    public void testAdapterCreation() {
        assertNotNull("Adapter should be created", adapter);
    }

    @Test
    public void testAdapterWithExplicitPath() {
        SpectraBDDParserAdapter customAdapter = new SpectraBDDParserAdapter(PARSER_JAR_PATH);
        assertNotNull("Custom adapter should be created", customAdapter);
    }

    @Test
    @Ignore("Requires spectra-bdd-parser.jar and spectra-cli.jar") // TODO: dejo estos tests en caso de que se quiera hacer un test de integracion
    public void testParseFromSpectraLtsFormat() throws Exception {
        adapter.setDebug(true);

        SpectraBDDParserAdapter.ParseResult result =
            adapter.parseFromSpectra(testSpectraFile, spectraCliJar, "lts");

        assertNotNull("Result should not be null", result);
        assertEquals("Exit code should be 0", 0, result.getExitCode());
        assertTrue("Should be successful", result.isSuccess());
        assertNotNull("Content should not be null", result.getContent());
        assertFalse("Content should not be empty", result.getContent().isEmpty());
        assertEquals("Format should be lts", "lts", result.getFormat());

        System.out.println("\n=== Parse Result ===");
        System.out.println("Execution time: " + result.getExecutionTimeMs() + " ms");
        System.out.println("Content length: " + result.getContent().length() + " chars");
        System.out.println("Content preview (first 300 chars):");
        System.out.println(result.getContent().substring(0, Math.min(300, result.getContent().length())));
    }

    @Test
    @Ignore("Requires spectra-bdd-parser.jar and spectra-cli.jar")// TODO: dejo estos tests en caso de que se quiera hacer un test de integracion
    public void testParseFromSpectraSpectraFormat() throws Exception {
        SpectraBDDParserAdapter.ParseResult result =
            adapter.parseFromSpectra(testSpectraFile, spectraCliJar, "spectra");

        assertNotNull("Result should not be null", result);
        assertEquals("Exit code should be 0", 0, result.getExitCode());
        assertTrue("Should be successful", result.isSuccess());
        assertEquals("Format should be spectra", "spectra", result.getFormat());
    }

    @Test
    @Ignore("Requires spectra-bdd-parser.jar and spectra-cli.jar")// TODO: dejo estos tests en caso de que se quiera hacer un test de integracion
    public void testParseFromSpectraTableFormat() throws Exception {
        SpectraBDDParserAdapter.ParseResult result =
            adapter.parseFromSpectra(testSpectraFile, spectraCliJar, "table");

        assertNotNull("Result should not be null", result);
        assertEquals("Exit code should be 0", 0, result.getExitCode());
        assertTrue("Should be successful", result.isSuccess());
        assertEquals("Format should be table", "table", result.getFormat());
    }

    @Test
    public void testInvalidOutputFormat() {
        try {
            adapter.parseFromSpectra(testSpectraFile, spectraCliJar, "invalid_format");
            fail("Should throw exception for invalid format");
        } catch (SpectraBDDParserAdapter.SpectraParserException e) {
            assertTrue("Error message should mention invalid format",
                e.getMessage().contains("Invalid format"));
        }
    }

    @Test
    public void testNullSpectraFilePath() {
        try {
            adapter.parseFromSpectra(null, spectraCliJar, "lts");
            fail("Should throw exception for null file path");
        } catch (SpectraBDDParserAdapter.SpectraParserException e) {
            assertTrue("Error message should mention null/empty",
                e.getMessage().contains("null/empty"));
        }
    }

    @Test
    public void testNonExistentSpectraFile() {
        try {
            adapter.parseFromSpectra("/path/to/nonexistent/file.spectra", spectraCliJar, "lts");
            fail("Should throw exception for non-existent file");
        } catch (SpectraBDDParserAdapter.SpectraParserException e) {
            assertTrue("Error message should mention file not found",
                e.getMessage().contains("not found"));
        }
    }

    @Test
    public void testParserJarNotFound() {
        // Create adapter with invalid parser path
        SpectraBDDParserAdapter invalidAdapter = new SpectraBDDParserAdapter(
            "/invalid/path/to/parser.jar"
        );

        try {
            invalidAdapter.parseFromSpectra(testSpectraFile, spectraCliJar, "lts");
            fail("Should throw exception when parser JAR not found");
        } catch (SpectraBDDParserAdapter.SpectraParserException e) {
            assertTrue("Error message should mention parser JAR not found",
                e.getMessage().contains("Parser JAR not found"));
        }
    }

    @Test
    public void testSpectraCliJarNotFound() {
        try {
            adapter.parseFromSpectra(testSpectraFile, "/invalid/path/to/spectra-cli.jar", "lts");
            fail("Should throw exception when Spectra CLI JAR not found");
        } catch (SpectraBDDParserAdapter.SpectraParserException e) {
            assertTrue("Error message should mention Spectra CLI JAR not found",
                e.getMessage().contains("Spectra CLI JAR not found"));
        }
    }

    @Test
    public void testParseResultToString() {
        // Create a mock result
        SpectraBDDParserAdapter.ParseResult result =
            new SpectraBDDParserAdapter.ParseResult(
                "test controller content",
                "lts",
                0,
                1234L,
                "parser output"
            );

        String str = result.toString();
        assertNotNull("toString should not be null", str);
        assertTrue("Should contain format", str.contains("format='lts'"));
        assertTrue("Should contain exitCode", str.contains("exitCode=0"));
        assertTrue("Should contain time", str.contains("time=1234ms"));
        assertTrue("Should contain size", str.contains("size="));
    }

    @Test
    public void testDebugMode() {
        adapter.setDebug(true);
        // Just verify no exception is thrown
        adapter.setDebug(false);
    }

    /**
     * Integration test con archivo .spectra real.
     *
     * Para ejecutar:
     * 1. Actualizar realSpectraFile con path a archivo real de SYNTECH15
     * 2. Remover @Ignore
     * 3. mvn test -Dtest=SpectraBDDParserAdapterTest#testRealSpectraFile
     */
    @Test
    @Ignore("Integration test - requires real Spectra file from SYNTECH15")// TODO: dejo estos tests en caso de que se quiera hacer un test de integracion
    public void testRealSpectraFile() throws Exception {
        String realSpectraFile = "/path/to/SYNTECH15/example.spectra";

        adapter.setDebug(true);

        SpectraBDDParserAdapter.ParseResult result =
            adapter.parseFromSpectra(realSpectraFile, spectraCliJar, "lts");

        assertNotNull("Result should not be null", result);
        assertTrue("Should be successful", result.isSuccess());

        System.out.println("\n=== Parse Result ===");
        System.out.println("Format: " + result.getFormat());
        System.out.println("Execution time: " + result.getExecutionTimeMs() + " ms");
        System.out.println("Controller size: " + result.getContent().length() + " chars");
        System.out.println("\n=== Controller Preview (first 500 chars) ===");
        System.out.println(result.getContent().substring(0, Math.min(500, result.getContent().length())));
    }

    /**
     * Test que verifica que el parser ejecuta SpectraCliOrchestrator internamente.
     */
    @Test
    @Ignore("Requires spectra-bdd-parser.jar and spectra-cli.jar")// TODO: dejo estos tests en caso de que se quiera hacer un test de integracion
    public void testInternalSynthesis() throws Exception {
        // Este test verifica que el parser ejecuta spectra-cli internamente
        adapter.setDebug(true);

        SpectraBDDParserAdapter.ParseResult result =
            adapter.parseFromSpectra(testSpectraFile, spectraCliJar, "lts");

        assertTrue("Parser should succeed", result.isSuccess());

        // El output del parser debería mencionar síntesis si activamos debug
        String parserOutput = result.getParserOutput();
        assertNotNull("Parser output should not be null", parserOutput);

        System.out.println("\n=== Parser Output ===");
        System.out.println(parserOutput);
    }
}

