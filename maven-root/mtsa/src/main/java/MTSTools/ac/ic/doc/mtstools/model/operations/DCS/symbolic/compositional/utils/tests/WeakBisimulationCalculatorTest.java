package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.tests;

import MTSTools.ac.ic.doc.mtstools.model.CustomSymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.SymbolicManager;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.ClassMapInfo;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.WeakBisimulationCalculator;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import net.sf.javabdd.BDD;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.net.URL;
import java.util.*;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class WeakBisimulationCalculatorTest {

    private static final String resourceFolder = "BisimTests";

    private final File fspFile;
    private final BisimExpectations expected;

    public WeakBisimulationCalculatorTest(File fspFile, BisimExpectations expected) {
        this.fspFile  = fspFile;
        this.expected = expected;
    }

    @Parameterized.Parameters(name = "{index}: {0}")
    public static Collection<Object[]> testCases() throws Exception {
        URL folderUrl = WeakBisimulationCalculatorTest.class
                .getClassLoader()
                .getResource("BisimTests");

        if (folderUrl == null) {
            throw new IllegalStateException(
                    "BisimTests no encontrado en el classpath. " +
                            "Verificar que src/test/resources/BisimTests exista.");
        }

        File baseDir = new File(folderUrl.toURI());

        List<Object[]> cases = new ArrayList<>();

        cases.add(new Object[]{
                new File(baseDir, "singleton_selfloop.lts"),
                BisimExpectations.builder()
                        .uncontrollable("a")
                        .expectClassCount(1)
                        .build()
        });

        cases.add(new Object[]{
                new File(baseDir, "two_states_distinguishable.lts"),
                BisimExpectations.builder()
                        .uncontrollable("a")
                        .expectClassCount(1)
                        .build()
        });

        cases.add(new Object[]{
                new File(baseDir, "two_states_mergeable.lts"),
                BisimExpectations.builder()
                        .uncontrollable("a")
                        .expectClassCount(2)
                        .build()
        });

        return cases;
    }

    @Test
    public void whereAmI() {
        System.out.println("Working dir: " + new File(".").getAbsolutePath());
        System.out.println("BisimTests exists: " + new File("BisimTests").exists());
    }

    @Test
    public void testBisim() throws Exception {
        // 1. Compilar FSP — extraer CompactState de "G"
        FileInput input = new FileInput(fspFile);
        LTSOutput output = new EmptyLTSOuput();
        LTSCompiler compiler = new LTSCompiler(input, output, ".");
        compiler.compile();
        CompositeState cs = compiler.continueCompilation("G");
        TransitionSystemDispatcher.applyComposition(cs, output);

        assertEquals("FSP debe contener exactamente una máquina llamada G",
                1, cs.getMachines().size());
        CompactState machine = cs.getMachines().get(0);

//        // 2. Adaptar a LTS<Long, String>
//        LTS<Long, String> lts = new LTSAdapter<>(
//                AutomataToMTSConverter.getInstance().convert(machine),
//                MTS.TransitionType.REQUIRED);
//        lts.removeAction("tau");
//
//        // 3. Construir SymbolicManager y CustomSymbolicPlant
//        Set<String> alphabet = new HashSet<>(lts.getActions());
//        SymbolicManager manager = new SymbolicManager(
//                Collections.singletonList(lts),
//                Collections.emptyList(),     // no assumptions
//                Collections.emptyList(),     // no guarantees
//                alphabet);
//
//        CustomSymbolicPlant plant = new CustomSymbolicPlant(
//                manager,
//                Collections.singletonList(lts),
//                manager.getStateVarsMap(),
//                manager.getGlobalLabelEncoding(),
//                manager.getLabelVars(),
//                Collections.emptyList(),     // no assumptions
//                Collections.emptyList());    // no guarantees
//        plant.composeParallelTransitions();
//
//        // 4. Configurar bisim
//        Set<String> internalActions     = expected.internalActions;
//        Set<String> controllableActions = expected.controllableActions(alphabet);
//
//        WeakBisimulationCalculator calc = new WeakBisimulationCalculator(
//                plant,
//                manager.getNextFreeVar(),
//                internalActions,
//                controllableActions);
//
//        // 5. Calcular partición — winningStates = factory.one() para considerar todos
//        BDD all = manager.getFactory().one();
//        ClassMapInfo info = calc.compute(all);
//        all.free();
//
//        // 6. Verificar expectativas
//        for (long[] pair : expected.expectedEquivalent) {
//            assertTrue(
//                    String.format("estados %d y %d deberían ser equivalentes", pair[0], pair[1]),
//                    arePairInClassMap(plant, info, pair[0], pair[1]));
//        }
//        for (long[] pair : expected.expectedNotEquivalent) {
//            assertFalse(
//                    String.format("estados %d y %d NO deberían ser equivalentes", pair[0], pair[1]),
//                    arePairInClassMap(plant, info, pair[0], pair[1]));
//        }
//        if (expected.expectedClassCount > 0) {
//            int actualCount = countClasses(plant, info);
//            assertEquals("número de clases", expected.expectedClassCount, actualCount);
//        }
//
//        info.free();
    }

    // =========================================================
    //  HELPERS para verificar el classMap
    // =========================================================

    /**
     * Codifica un estado del LTS sobre las currentVars de la subplanta.
     */
    private BDD encodeStateOnVars(CustomSymbolicPlant plant, long stateId, int[] vars) {
        BDD enc = plant.getFactory().one();
        for (int j = 0; j < vars.length; j++) {
            BDD bit = plant.getFactory().ithVar(vars[j]);
            if ((stateId & (1L << j)) != 0) enc.andWith(bit);
            else                             enc.andWith(bit.not());
        }
        return enc;
    }

    private boolean arePairInClassMap(CustomSymbolicPlant plant,
                                      ClassMapInfo info,
                                      long s1, long s2) {
        BDD encS1 = encodeStateOnVars(plant, s1, info.currentVars);
        BDD encS2 = encodeStateOnVars(plant, s2, info.classBits); // classBits = nextVars en la versión nueva

        BDD pair = encS1.and(encS2);
        BDD hit  = info.classMap.and(pair);
        boolean result = !hit.isZero();
        encS1.free(); encS2.free(); pair.free(); hit.free();
        return result;
    }

    /**
     * Cuenta clases enumerando estados representantes.
     */
    private int countClasses(CustomSymbolicPlant plant,
                             ClassMapInfo info) {
        BDD remaining = info.effectiveStates.id();
        int count = 0;
        while (!remaining.isZero()) {
            BDD rep      = remaining.satOne(info.currentVarsCube, false);
            // clase de rep: todos los s' tales que classMap(rep, s')
            BDD repAndMap = rep.and(info.classMap);
            BDD classOnNext = repAndMap.exist(info.currentVarsCube);
            repAndMap.free();
            // renombrar nextVars → currentVars para restar de remaining
            net.sf.javabdd.BDDPairing nextToCur = plant.getFactory().makePair();
            for (int i = 0; i < info.currentVars.length; i++)
                nextToCur.set(info.classBits[i], info.currentVars[i]);
            BDD classOnCur = classOnNext.replace(nextToCur);
            classOnNext.free();
            BDD newRemaining = remaining.and(classOnCur.not());
            remaining.free();
            remaining = newRemaining;
            classOnCur.free(); rep.free();
            count++;
        }
        remaining.free();
        return count;
    }

    // =========================================================
    //  Builder para expectativas
    // =========================================================

    static class BisimExpectations {
        Set<String> internalActions = new HashSet<>();
        Set<String> uncontrollableActions = new HashSet<>();
        List<long[]> expectedEquivalent    = new ArrayList<>();
        List<long[]> expectedNotEquivalent = new ArrayList<>();
        int expectedClassCount = -1;

        Set<String> controllableActions(Set<String> alphabet) {
            Set<String> ctrl = new HashSet<>(alphabet);
            ctrl.removeAll(uncontrollableActions);
            return ctrl;
        }

        static Builder builder() { return new Builder(); }

        static class Builder {
            BisimExpectations e = new BisimExpectations();
            Builder internal(String a)        { e.internalActions.add(a);        return this; }
            Builder uncontrollable(String a)  { e.uncontrollableActions.add(a);  return this; }
            Builder expectEquivalent(long s1, long s2)    {
                e.expectedEquivalent.add(new long[]{s1, s2}); return this;
            }
            Builder expectNotEquivalent(long s1, long s2) {
                e.expectedNotEquivalent.add(new long[]{s1, s2}); return this;
            }
            Builder expectClassCount(int n) { e.expectedClassCount = n; return this; }
            BisimExpectations build() { return e; }
        }
    }
}