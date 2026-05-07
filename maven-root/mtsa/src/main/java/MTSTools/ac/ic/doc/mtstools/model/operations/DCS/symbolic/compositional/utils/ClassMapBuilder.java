package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;
import net.sf.javabdd.BDDPairing;
import java.util.*;

/**
 * Reconstruye el classMap como BDD en la main factory a partir de una
 * PartitionResult calculada en una factory separada.
 *
 * Las únicas variables que esto agrega a la main factory son los classBits
 * (ceil(log2(numClasses))) — mucho menos que los 4*stateBits de la versión
 * monolítica.
 */
public class ClassMapBuilder {

    public static class BuildOutput {
        public final ClassMapInfo info;
        public final int nextFreeVar;   // primera var libre después de los classBits
        public BuildOutput(ClassMapInfo info, int nextFreeVar) {
            this.info = info; this.nextFreeVar = nextFreeVar;
        }
    }

    /**
     * @param mainFactory             la factory donde vive el realizability fixpoint
     * @param firstFreeVar            primera var libre en mainFactory
     * @param components              LTSs de la subplanta (mismo orden que en compute())
     * @param componentToCurrentVars  mapping LTS → currentVars en main factory
     * @param componentToNextVars     mapping LTS → nextVars en main factory
     * @param partition               resultado de WeakBisimulationCalculator.compute()
     */
    public static BuildOutput build(
            BDDFactory mainFactory,
            int firstFreeVar,
            List<LTS<Long, String>> components,
            Map<LTS<Long, String>, int[]> componentToCurrentVars,
            Map<LTS<Long, String>, int[]> componentToNextVars,
            WeakBisimulationCalculator.PartitionResult partition) {

        // 1. Reservar classBits
        int numClassBits = Math.max(1,
                (int) Math.ceil(Math.log(Math.max(partition.numClasses, 2)) / Math.log(2)));
        int needed = firstFreeVar + numClassBits;
        if (needed > mainFactory.varNum()) mainFactory.setVarNum(needed);

        int[] classBits = new int[numClassBits];
        for (int j = 0; j < numClassBits; j++) classBits[j] = firstFreeVar + j;

        // 2. Recolectar currentVars y nextVars de la subplanta en orden
        List<Integer> curList = new ArrayList<>();
        List<Integer> nxtList = new ArrayList<>();
        for (LTS<Long, String> lts : components) {
            for (int v : componentToCurrentVars.get(lts)) curList.add(v);
            for (int v : componentToNextVars.get(lts))    nxtList.add(v);
        }
        int[] currentVars = curList.stream().mapToInt(Integer::intValue).toArray();
        int[] nextVars    = nxtList.stream().mapToInt(Integer::intValue).toArray();

        // 3. Construir sig(s, classBits) en mainFactory
        BDD sig = mainFactory.zero();
        for (Map.Entry<WeakBisimulationCalculator.CompositeStateId, Integer> e
                : partition.stateToClass.entrySet()) {
            BDD stateEnc = encodeCompositeState(mainFactory, e.getKey(),
                    components, componentToCurrentVars);
            BDD classEnc = encodeClass(mainFactory, e.getValue(), classBits);
            sig.orWith(stateEnc.and(classEnc));
            stateEnc.free();
            classEnc.free();
        }

        // 4. classMap(s, s') = ∃c. sig(s, c) ∧ sig(s', c)
        BDDPairing curToNext = mainFactory.makePair();
        for (int i = 0; i < currentVars.length; i++) curToNext.set(currentVars[i], nextVars[i]);

        BDD sigOnNext = sig.replace(curToNext);

        BDD classBitsCube = mainFactory.one();
        for (int v : classBits) classBitsCube.andWith(mainFactory.ithVar(v));

        BDD classMap = sig.relprod(sigOnNext, classBitsCube);
        sigOnNext.free();
        sig.free();

        // 5. effectiveStates
        BDD effStates = mainFactory.zero();
        for (WeakBisimulationCalculator.CompositeStateId id : partition.effectiveStates) {
            BDD enc = encodeCompositeState(mainFactory, id,
                    components, componentToCurrentVars);
            effStates.orWith(enc);
//            enc.free();
        }

        // 6. Cubos
        BDD currentVarsCube = mainFactory.one();
        for (int v : currentVars) currentVarsCube.andWith(mainFactory.ithVar(v));
        BDD nextVarsCube = mainFactory.one();
        for (int v : nextVars)    nextVarsCube.andWith(mainFactory.ithVar(v));

        ClassMapInfo info = new ClassMapInfo(
                classMap,
                currentVars,
                nextVars,
                currentVarsCube,
                nextVarsCube,
                effStates);

        return new BuildOutput(info, firstFreeVar + numClassBits);
    }

    private static BDD encodeCompositeState(BDDFactory factory,
                                            WeakBisimulationCalculator.CompositeStateId id,
                                            List<LTS<Long, String>> components,
                                            Map<LTS<Long, String>, int[]> componentToVars) {
        BDD enc = factory.one();
        for (int compIdx = 0; compIdx < components.size(); compIdx++) {
            int[] vars = componentToVars.get(components.get(compIdx));
            long localId = id.localIds[compIdx];
            for (int j = 0; j < vars.length; j++) {
                BDD bit = factory.ithVar(vars[j]);
                if (((localId >> j) & 1) != 0) enc.andWith(bit);
                else                            enc.andWith(bit.not());
            }
        }
        return enc;
    }

    private static BDD encodeClass(BDDFactory factory, int classId, int[] classBits) {
        BDD enc = factory.one();
        for (int j = 0; j < classBits.length; j++) {
            BDD bit = factory.ithVar(classBits[j]);
            if ((classId & (1 << j)) != 0) enc.andWith(bit);
            else                            enc.andWith(bit.not());
        }
        return enc;
    }
}