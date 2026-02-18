package IntegrationTests.TranslationToRS;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import IntegrationTests.LTSTestsUtils;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS.TranslateToSpectra;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class TestTranslationToSpectra {

    private static final String[] RESOURCE_FOLDERS = {"TranslationToRS/TranslationToSpectra"};
    private static final String FSP_NAME = "C";
    private File ltsFile;


    public TestTranslationToSpectra(File getFile) {
        ltsFile = getFile;
    }

    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList();
        for (String resource_folder:RESOURCE_FOLDERS) {
            allFiles.addAll(LTSTestsUtils.getFiles(resource_folder));
        }
        return allFiles;
    }

    @Test
    public void testControllability() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        LTSOutput output = new TestLTSOuput();
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();

        CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);
        TranslateToSpectra translator = new TranslateToSpectra();

        // Controllable labels
        List<MTS<Long, String>> ltss = new ArrayList<>();
        for(CompactState machine : compositeStateC.getMachines()){
            ltss.add(AutomataToMTSConverter.getInstance().convert(machine));
        }

        translator.translate(ltss, compositeStateC.goal.getControllableActions(), compositeStateC.goal.getAssumptions(), compositeStateC.goal.getGuarantees());

        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;

        String parent = ltsFile.getParentFile().getName();
        if (parent.equals("ControllableFSPs")){
            assertTrue("The FSP is controllable", isControllable);
        } else{
            assertFalse("The FSP is not controllable", isControllable);
        }
    }

}
