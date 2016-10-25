package MTSATests.controller;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.WeakSemantics;
import MTSTools.ac.ic.doc.mtstools.utils.GenericLTSToLongStringLTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.ComputerOptions;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import static org.junit.Assert.assertTrue;

public class LTSTestHelper {

    public static LTSTestHelper instance;

    public static LTSTestHelper getInstance() {
        if (instance == null)
            instance = new LTSTestHelper();
        return instance;
    }


    /**
     * @param text   One line of text to be written in the log
     */
    public static void writeLogToFile(String text) throws IOException {
        Logger log = Logger.getLogger("WriteToFile");

        Date date = new Date();
        String formattedDate = new SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(date);
        String path = "/target/tests-output";
        String origin = new File(".").getCanonicalPath();
        FileHandler fileHandler = new FileHandler(origin + path + formattedDate + ".log");

        log.addHandler(fileHandler);

        SimpleFormatter formatter = new SimpleFormatter();
        fileHandler.setFormatter(formatter);

        log.info(text);

    }

    public static File getFile(String testFileName) throws IOException {
        String ltsaPath = new File(".").getCanonicalPath();
        File testFile = new File(ltsaPath + testFileName);
        return testFile;
    }

    public static LTS<Long, String> getExpected(String filename, String expectedName) {
        LTS<Long, String> exp = LTSTestHelper.getInstance().getLTSFromFile(filename, expectedName);
        LTSTestHelper.getInstance().removeUnusedActionsFromLTS(exp);
        return exp;
    }

    public static LTS<Long, String> getMut(String filename, String mutName,
                                           String controllerName, String controllerGoalName) {
        LTS strategyMut = getLTSFromFile(filename, mutName);
        LTS<Long, String> mut = new GenericLTSToLongStringLTSConverter<StrategyState<Long, Integer>, String>().transform(strategyMut);
        LTSTestHelper.getInstance().removeUnusedActionsFromLTS(mut);
        return mut;
    }

    public static CompositeState getCompositeFromFile(String ltsFilename,
                                                      String controllerName) {
        File ltsFile = new File(ltsFilename);
        try {
            LTSInput input = new FileInput(ltsFile);
            StandardOutput output = new StandardOutput();
            String currentDirectory = (new File(".")).getCanonicalPath();
            LTSCompiler compiler = new LTSCompiler(input, output,
                    currentDirectory);
            compiler.compile();

            // get model name
            CompositeState c = compiler.continueCompilation(controllerName);
            TransitionSystemDispatcher.applyComposition(c, output);
            return c;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static LTS<Long, String> getLTSFromFile(String ltsFilename,
                                                   String modelName) {
        // parse input file
        File ltsFile = new File(ltsFilename);
        try {
            LTSInput input = new FileInput(ltsFile);

            StandardOutput output = new StandardOutput();
            String currentDirectory = (new File(".")).getCanonicalPath();
            LTSCompiler compiler = new LTSCompiler(input, output,
                    currentDirectory);
            compiler.compile();
            // get model name
            CompactState c = compiler.getProcessCompactStateByName(modelName);
            if (c == null) {
                CompositeState compo = compiler.continueCompilation(modelName);
                compo.compose(output);
                if (compo != null)
                    c = compo.composition;
            }
            // get model lts
            LTSAdapter<Long, String> env = new LTSAdapter<Long, String>(
                    AutomataToMTSConverter.getInstance().convert(c),
                    TransitionType.POSSIBLE);
            return env;
        } catch (Exception e) {
            return null;
        }
    }

    public static Set<LTS<Long, String>> getSafetyProcessesFromFile(
            String ltsFilename, String controllerName, String controllerGoalName) {
        // parse input file
        File ltsFile = new File(ltsFilename);
        try {
            LTSInput input = new FileInput(ltsFile);

            StandardOutput output = new StandardOutput();
            String currentDirectory = (new File(".")).getCanonicalPath();
            LTSCompiler compiler = new LTSCompiler(input, output,
                    currentDirectory);
            compiler.compile();
            compiler.continueCompilation(controllerName);
            // CompositeState c = compiler.continueCompilation(controllerName);
            // TransitionSystemDispatcher.applyComposition(c, output);
            // get model name
            Symbol controllerSymbol = new Symbol();
            controllerSymbol.setString(controllerGoalName);
            ControllerGoalDefinition goalDefinition = ControllerGoalDefinition
                    .getDefinition(controllerSymbol);

            Set<LTS<Long, String>> safetyReqs = new HashSet<LTS<Long, String>>();
            for (Symbol safetyDef : goalDefinition.getSafetyDefinitions()) {
                CompactState c = compiler
                        .getProcessCompactStateByName(safetyDef.getName());
                // TODO:what happens with assertions? they are not automata
                if (c == null)
                    c = AssertDefinition.compileConstraint(output,
                            safetyDef.getName());

                LTSAdapter<Long, String> safe = new LTSAdapter<Long, String>(
                        AutomataToMTSConverter.getInstance().convert(c),
                        TransitionType.POSSIBLE);
                safetyReqs.add(safe);
            }

            return safetyReqs;
        } catch (Exception e) {
            return null;
        }
    }

    public static Set<String> getControllableActionsFromFile(String ltsFilename,
                                                             String controllerName) {
        // parse input file
        File ltsFile = new File(ltsFilename);
        try {
            LTSInput input = new FileInput(ltsFile);
            StandardOutput output = new StandardOutput();
            String currentDirectory = (new File(".")).getCanonicalPath();
            LTSCompiler compiler = new LTSCompiler(input, output,
                    currentDirectory);
            compiler.compile();

            // get model name
            CompositeState c = compiler.continueCompilation(controllerName);
            TransitionSystemDispatcher.applyComposition(c, output);
            return c.goal.getControllableActions();
        } catch (Exception e) {
            return null;
        }

    }

    public static GRGoal<Long> getGRGoalFromFile(String ltsFilename,
                                                 String controllerName) {
        // parse input file
        File ltsFile = new File(ltsFilename);
        try {
            LTSInput input = new FileInput(ltsFile);
            StandardOutput output = new StandardOutput();
            String currentDirectory = (new File(".")).getCanonicalPath();
            LTSCompiler compiler = new LTSCompiler(input, output,
                    currentDirectory);
            compiler.compile();

            // get model name
            CompositeState c = compiler.continueCompilation(controllerName);
            TransitionSystemDispatcher.applyComposition(c, output);
            GRGameBuilder<Long, String> grGameBuilder = new GRGameBuilder<Long, String>();
            GRGame<Long> grGame = grGameBuilder
                    .buildGRGameFrom(AutomataToMTSConverter.getInstance()
                            .convert(c.composition), c.goal);
            return grGame.getGoal();
        } catch (Exception e) {
            return null;
        }

    }

    public static GRControllerGoal<String> getGRControllerGoalFromFile(
            String ltsFilename, String controllerName) {
        // parse input file
        File ltsFile = new File(ltsFilename);
        try {
            LTSInput input = new FileInput(ltsFile);
            StandardOutput output = new StandardOutput();
            String currentDirectory = (new File(".")).getCanonicalPath();
            LTSCompiler compiler = new LTSCompiler(input, output,
                    currentDirectory);
            compiler.compile();

            // get model name
            CompositeState c = compiler.continueCompilation(controllerName);
            TransitionSystemDispatcher.applyComposition(c, output);
            return c.goal;
        } catch (Exception e) {
            return null;
        }
    }

    public static void removeUnusedActionsFromLTS(LTS<Long, String> machine) {
        Set<String> actionsToRemove = new HashSet<String>();
        // remove unused actions in order to pass equivalence check for the
        // result
        for (String action : machine.getActions()) {
            boolean hasAction = false;
            for (Long s : machine.getStates()) {
                Set<Long> image = machine.getTransitions(s).getImage(action);
                if (image != null && image != Collections.EMPTY_SET) {
                    if (image.size() > 0) {
                        hasAction = true;
                        break;
                    }
                }
            }
            if (!hasAction)
                actionsToRemove.add(action);
        }
        for (String actionToRemove : actionsToRemove)
            machine.removeAction(actionToRemove);
    }

    public static GRGoal getGRControllerGoalFromFile(File inputLTS, String controllerName) {

        String ltsFilename = inputLTS.toString();
        return getGRGoalFromFile(ltsFilename, controllerName);

    }

    //added by vir
    public static <State, Action> void areLTSEquivalent(MTS<State, Action> originalMTS, MTS<State, Action> finalMTS, Set<Action> invisibleActions) {
        WeakSemantics strong = new WeakSemantics(Collections.EMPTY_SET);
        assertTrue("StrongSemantics: The LTSs are NOT equivalent.Threads used: " + ComputerOptions.getInstance().getAllowedThreads(), strong.isARefinement(finalMTS, originalMTS));
    }

// Todo: agregar el test de assert un goal aca.

}
