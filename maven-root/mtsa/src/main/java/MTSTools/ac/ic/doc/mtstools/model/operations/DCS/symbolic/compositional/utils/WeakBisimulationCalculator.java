package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import net.sf.javabdd.*;
import java.util.*;

/**
 * Calcula Weak Synthesis Observation Equivalence (~Υ) sobre un conjunto de
 * LTSs componentes que representan una subplanta. Usa una BDD factory
 * INTERNA, separada de cualquier factory externa.
 *
 * El resultado es una PartitionResult que mapea cada state ID al class ID,
 * sin BDDs. El caller (típicamente ClassMapBuilder) reconstruye el classMap
 * como BDD en su propia factory.
 *
 * Diseño:
 *   - factory propia, vida = una llamada a compute()
 *   - construye state IDs compuestos como tuplas (id_comp1, id_comp2, ...)
 *     codificadas como longs concatenando bits
 *   - usa partition refinement con sig(s, classBits) — mismo algoritmo
 *     que la versión anterior, pero en un mundo aislado
 *
 * Equivalencia (Mohajerani et al. 2012, Def. 15) — full WSOE.
 */
public class WeakBisimulationCalculator {

    private final int factoryNodes;
    private final int factoryCacheSize;

    public WeakBisimulationCalculator() {
        this(1_000_000, 100_000);
    }

    public WeakBisimulationCalculator(int factoryNodes, int factoryCacheSize) {
        this.factoryNodes     = factoryNodes;
        this.factoryCacheSize = factoryCacheSize;
    }

    // =========================================================
    //  API PÚBLICA
    // =========================================================

    /**
     * @param components          LTSs de la subplanta (parallel composition)
     * @param subplantAlphabet    alfabeto unión de la subplanta
     * @param winningStateIds     subset de estados ganadores; null = todos
     * @param internalActions     Υ
     * @param controllableActions Σc
     */
    public PartitionResult compute(
            List<LTS<Long, String>> components,
            Set<String> subplantAlphabet,
            Set<CompositeStateId> winningStateIds,
            Set<String> internalActions,
            Set<String> controllableActions) {

        // Toda la corrida vive en este scope — al final se libera la factory
        Session session = new Session(components, subplantAlphabet,
                internalActions, controllableActions,
                winningStateIds);
        try {
            return session.run();
        } finally {
            session.dispose();
        }
    }

    // =========================================================
    //  CompositeStateId — id global de un estado producto
    // =========================================================

    /**
     * Identifica un estado del producto paralelo de los componentes.
     * Tupla de IDs de estado de cada LTS, en el orden de la lista components.
     */
    public static final class CompositeStateId {
        public final long[] localIds;

        public CompositeStateId(long[] localIds) {
            this.localIds = localIds.clone();
        }

        @Override public boolean equals(Object o) {
            return o instanceof CompositeStateId
                    && Arrays.equals(this.localIds, ((CompositeStateId) o).localIds);
        }
        @Override public int hashCode() { return Arrays.hashCode(localIds); }
        @Override public String toString() { return Arrays.toString(localIds); }
    }

    // =========================================================
    //  PartitionResult — output
    // =========================================================

    public static final class PartitionResult {
        public final Map<CompositeStateId, Integer> stateToClass;
        public final int numClasses;
        public final Set<CompositeStateId> effectiveStates;

        public PartitionResult(Map<CompositeStateId, Integer> stateToClass,
                               int numClasses,
                               Set<CompositeStateId> effectiveStates) {
            this.stateToClass    = stateToClass;
            this.numClasses      = numClasses;
            this.effectiveStates = effectiveStates;
        }
    }

    // =========================================================
    //  Session — encapsula la corrida en su propia factory
    // =========================================================

    private final class Session {

        final List<LTS<Long, String>> components;
        final Set<String> subplantAlphabet;
        final Set<String> internalActions;
        final Set<String> controllableActions;
        final Set<CompositeStateId> explicitWinning;   // null = todos

        // Numeración de estados — asignamos un int contiguo a cada CompositeStateId.
        // Necesario porque el espacio producto puede ser disperso y no querés
        // codificar todos los 2^k estados posibles, solo los reales.
        final Map<CompositeStateId, Integer> idToInt = new HashMap<>();
        final List<CompositeStateId> intToId = new ArrayList<>();
        int numStates = 0;
        int stateBits = 0;

        // Variables BDD locales
        BDDFactory factory;
        int[] currentVars;
        int[] nextVars;
        int[] middleVars;
        int[] classBits;
        int   numClassBits;

        BDDPairing currentToNext, nextToCurrent;
        BDDPairing currentToMiddle, nextToMiddle;
        BDD currentVarsCube, nextVarsCube, middleVarsCube, classBitsCube;

        // Codificaciones cacheadas
        BDD[] stateBDDs;       // index por int state id
        BDD[] nextStateBDDs;

        // Encoding de etiquetas (no necesitamos labelVars si construimos T_a directo)
        // Decisión: en lugar de un T_win unificado con labelVars, mantenemos un
        // mapa action → BDD T_a, que es más simple sin labelVars.
        Map<String, BDD> actionTransitions;

        Session(List<LTS<Long, String>> components,
                Set<String> subplantAlphabet,
                Set<String> internalActions,
                Set<String> controllableActions,
                Set<CompositeStateId> explicitWinning) {
            this.components          = components;
            this.subplantAlphabet    = subplantAlphabet;
            this.internalActions     = internalActions;
            this.controllableActions = controllableActions;
            this.explicitWinning     = explicitWinning;
        }

        // -------- Setup --------

        PartitionResult run() {
            enumerateStates();
            allocateFactoryAndVars();
            buildStateEncodings();
            buildActionTransitions();

            // effectiveStates: filtro inicial por explicitWinning (si hay)
            //                  + reachability desde estados iniciales
            BDD effStates = computeEffectiveStates();
            int effectiveCount = (int) effStates.satCount(currentVarsCube);

            // Refinamiento
            BDD sig = effStates.and(encodeClass(0));
            int classCount = 1;

            BDD T_Yu = unionInternalTransitions(false);
            BDD T_Yc = unionInternalTransitions(true);
            BDD tauStar_Yu = computeTauStar(T_Yu).orWith(buildIdentity(effStates));

            BDD effNext = effStates.replace(currentToNext);

            Map<String, BDD> wpUncontrollable = new HashMap<>();
            for (String a : visibleUncontrollable()) {
                BDD ta = actionTransitions.get(a);
                if (ta == null) continue;
                BDD wp = computeWeakPost(tauStar_Yu, ta);
                BDD wpClean = wp.and(effStates).andWith(effNext.id());
                wp.free();
                wpUncontrollable.put(a, wpClean);
            }

            Map<String, BDD> tVisibleControllable = new HashMap<>();
            for (String a : visibleControllable()) {
                BDD ta = actionTransitions.get(a);
                if (ta != null) tVisibleControllable.put(a, ta.id());
            }

            boolean changed = true;
            int iter = 0;
            while (changed) {
                changed = false;
                iter++;

                BDD tauStar_Yc = computeRestrictedTauStar(T_Yu, T_Yc, sig)
                        .orWith(buildIdentity(effStates));

                for (Map.Entry<String, BDD> e : wpUncontrollable.entrySet()) {
                    RefineResult r = refineBy(sig, e.getValue(), classCount);
                    if (r.newCount != classCount) {
                        sig.free(); sig = r.newSig;
                        classCount = r.newCount; changed = true;
                    } else r.newSig.free();
                }

                for (Map.Entry<String, BDD> e : tVisibleControllable.entrySet()) {
                    BDD wp = computeWeakPost(tauStar_Yc, e.getValue());
                    BDD wpClean = wp.and(effStates).andWith(effNext.id());
                    wp.free();
                    RefineResult r = refineBy(sig, wpClean, classCount);
                    wpClean.free();
                    if (r.newCount != classCount) {
                        sig.free(); sig = r.newSig;
                        classCount = r.newCount; changed = true;
                    } else r.newSig.free();
                }

                tauStar_Yc.free();
            }

            // Extraer partición — iterar sobre estados efectivos, evaluar sig
            Map<CompositeStateId, Integer> stateToClass = new HashMap<>();
            Set<CompositeStateId> effectiveSet = new HashSet<>();
            for (int i = 0; i < numStates; i++) {
                BDD stEnc = stateBDDs[i];
                BDD inEff = stEnc.and(effStates);
                if (inEff.isZero()) { inEff.free(); continue; }
                inEff.free();

                effectiveSet.add(intToId.get(i));

                // sig(stEnc, c) — encontrar c
                BDD restricted = sig.and(stEnc);
                BDD onClassBits = restricted.exist(currentVarsCube);
                restricted.free();
                int c = decodeClassFromBDD(onClassBits);
                onClassBits.free();
                stateToClass.put(intToId.get(i), c);
            }

            // Cleanup
            sig.free();
            T_Yu.free(); T_Yc.free();
            tauStar_Yu.free();
            effStates.free(); effNext.free();
            wpUncontrollable.values().forEach(BDD::free);
            tVisibleControllable.values().forEach(BDD::free);

            return new PartitionResult(stateToClass, classCount, effectiveSet);
        }

        // -------- Enumeración de estados producto --------

        void enumerateStates() {
            // BFS desde los iniciales en el producto sincrónico.
            // Asignamos int id contiguo en orden de descubrimiento.
            long[] init = new long[components.size()];
            for (int i = 0; i < components.size(); i++)
                init[i] = components.get(i).getInitialState();
            CompositeStateId initId = new CompositeStateId(init);

            register(initId);
            Deque<CompositeStateId> frontier = new ArrayDeque<>();
            frontier.add(initId);

            while (!frontier.isEmpty()) {
                CompositeStateId cur = frontier.poll();
                for (String action : subplantAlphabet) {
                    Set<CompositeStateId> succs = stepProduct(cur, action);
                    for (CompositeStateId s : succs) {
                        if (!idToInt.containsKey(s)) {
                            register(s);
                            frontier.add(s);
                        }
                    }
                }
            }

            stateBits = Math.max(1, (int) Math.ceil(Math.log(Math.max(numStates, 2)) / Math.log(2)));
        }

        void register(CompositeStateId id) {
            idToInt.put(id, numStates);
            intToId.add(id);
            numStates++;
        }

        Set<CompositeStateId> stepProduct(CompositeStateId src, String action) {
            // Producto sincrónico: si todos los componentes que conocen `action`
            // pueden hacer la transición, fabricamos los sucesores.
            // Componentes que no conocen la acción se quedan stuttering.
            List<List<Long>> perCompTargets = new ArrayList<>();
            for (int i = 0; i < components.size(); i++) {
                LTS<Long, String> lts = components.get(i);
                long curId = src.localIds[i];
                if (lts.getActions().contains(action)) {
                    BinaryRelation<String, Long> trans = lts.getTransitions(curId);
                    List<Long> targets = new ArrayList<>();
                    if (trans != null) {
                        for (Pair<String, Long> e : trans) {
                            if (e.getFirst().equals(action)) targets.add(e.getSecond());
                        }
                    }
                    if (targets.isEmpty()) return Collections.emptySet(); // bloqueo
                    perCompTargets.add(targets);
                } else {
                    perCompTargets.add(Collections.singletonList(curId)); // stutter
                }
            }
            // Producto cartesiano de targets
            return cartesianProduct(perCompTargets);
        }

        Set<CompositeStateId> cartesianProduct(List<List<Long>> lists) {
            Set<CompositeStateId> result = new HashSet<>();
            int n = lists.size();
            int[] idx = new int[n];
            outer:
            while (true) {
                long[] tuple = new long[n];
                for (int i = 0; i < n; i++) tuple[i] = lists.get(i).get(idx[i]);
                result.add(new CompositeStateId(tuple));
                // increment
                for (int i = n - 1; i >= 0; i--) {
                    idx[i]++;
                    if (idx[i] < lists.get(i).size()) continue outer;
                    idx[i] = 0;
                }
                break;
            }
            return result;
        }

        // -------- BDD setup --------

        void allocateFactoryAndVars() {
            // Layout: currentVars y nextVars interleaved (mejor ordering),
            // luego middleVars contiguos, luego classBits contiguos.
            numClassBits = stateBits;   // suficiente; podemos achicar después si hace falta

            int totalVars = stateBits * 2 + stateBits + numClassBits;
            factory = JFactory.init(factoryNodes, factoryCacheSize);
            factory.setVarNum(totalVars);

            currentVars = new int[stateBits];
            nextVars    = new int[stateBits];
            middleVars  = new int[stateBits];
            classBits   = new int[numClassBits];

            for (int i = 0; i < stateBits; i++) {
                currentVars[i] = i * 2;
                nextVars[i]    = i * 2 + 1;
            }
            int off = stateBits * 2;
            for (int i = 0; i < stateBits; i++) middleVars[i] = off + i;
            off += stateBits;
            for (int j = 0; j < numClassBits; j++) classBits[j] = off + j;

            currentToNext   = factory.makePair();
            nextToCurrent   = factory.makePair();
            currentToMiddle = factory.makePair();
            nextToMiddle    = factory.makePair();
            for (int i = 0; i < stateBits; i++) {
                currentToNext  .set(currentVars[i], nextVars[i]);
                nextToCurrent  .set(nextVars[i], currentVars[i]);
                currentToMiddle.set(currentVars[i], middleVars[i]);
                nextToMiddle   .set(nextVars[i], middleVars[i]);
            }

            currentVarsCube = buildCube(currentVars);
            nextVarsCube    = buildCube(nextVars);
            middleVarsCube  = buildCube(middleVars);
            classBitsCube   = buildCube(classBits);
        }

        void buildStateEncodings() {
            stateBDDs = new BDD[numStates];
            nextStateBDDs = new BDD[numStates];
            for (int i = 0; i < numStates; i++) {
                stateBDDs[i] = encodeInt(i, currentVars);
                nextStateBDDs[i] = encodeInt(i, nextVars);
            }
        }

        void buildActionTransitions() {
            actionTransitions = new HashMap<>();
            for (String action : subplantAlphabet) {
                actionTransitions.put(action, factory.zero());
            }
            for (int i = 0; i < numStates; i++) {
                CompositeStateId src = intToId.get(i);
                for (String action : subplantAlphabet) {
                    Set<CompositeStateId> succs = stepProduct(src, action);
                    for (CompositeStateId dst : succs) {
                        Integer dstInt = idToInt.get(dst);
                        if (dstInt == null) continue;
                        BDD edge = stateBDDs[i].id().andWith(nextStateBDDs[dstInt].id());
                        actionTransitions.get(action).orWith(edge);
                    }
                }
            }
        }

        BDD computeEffectiveStates() {
            BDD all;
            if (explicitWinning == null) {
                all = factory.zero();
                for (int i = 0; i < numStates; i++) all.orWith(stateBDDs[i].id());
            } else {
                all = factory.zero();
                for (CompositeStateId id : explicitWinning) {
                    Integer ix = idToInt.get(id);
                    if (ix != null) all.orWith(stateBDDs[ix].id());
                }
            }
            // Reachability desde inicial, restringida a `all`
            CompositeStateId initId = intToId.get(0);
            BDD reached = stateBDDs[idToInt.get(initId)].id();
            BDD prev = factory.zero();
            BDD allTrans = factory.zero();
            for (BDD t : actionTransitions.values()) allTrans.orWith(t.id());

            while (!reached.equals(prev)) {
                prev.free(); prev = reached.id();
                BDD frontier = reached.and(allTrans).and(all.replace(currentToNext));
                BDD imageNext = frontier.exist(currentVarsCube);
                frontier.free();
                BDD imgCur = imageNext.replace(nextToCurrent);
                imageNext.free();
                reached.orWith(imgCur);
            }
            prev.free();
            allTrans.free();

            BDD result = reached.and(all);
            reached.free(); all.free();
            return result;
        }

        // -------- Algoritmo (igual que tu versión, pero local a esta sesión) --------

        BDD unionInternalTransitions(boolean controllable) {
            BDD result = factory.zero();
            for (String a : internalActions) {
                if (controllableActions.contains(a) == controllable) {
                    BDD ta = actionTransitions.get(a);
                    if (ta != null) result.orWith(ta.id());
                }
            }
            return result;
        }

        Set<String> visibleUncontrollable() {
            Set<String> r = new HashSet<>(subplantAlphabet);
            r.removeAll(internalActions);
            r.removeAll(controllableActions);
            return r;
        }

        Set<String> visibleControllable() {
            Set<String> r = new HashSet<>(subplantAlphabet);
            r.removeAll(internalActions);
            r.retainAll(controllableActions);
            return r;
        }

        BDD computeTauStar(BDD T) {
            BDD R = T.id();
            BDD prev = factory.zero();
            while (!R.equals(prev)) {
                prev.free(); prev = R.id();
                BDD R_sm  = R.replace(nextToMiddle);
                BDD R_msp = R.replace(currentToMiddle);
                BDD step  = R_sm.relprod(R_msp, middleVarsCube);
                R_sm.free(); R_msp.free();
                R.orWith(step);
            }
            prev.free();
            return R;
        }

        BDD computeWeakPost(BDD tauStar, BDD T_a) {
            BDD ts_sm  = tauStar.replace(nextToMiddle);
            BDD Ta_msp = T_a.replace(currentToMiddle);
            BDD step1  = ts_sm.relprod(Ta_msp, middleVarsCube);
            ts_sm.free(); Ta_msp.free();
            BDD s1_sm  = step1.replace(nextToMiddle);
            BDD ts_msp = tauStar.replace(currentToMiddle);
            step1.free();
            BDD wp = s1_sm.relprod(ts_msp, middleVarsCube);
            s1_sm.free(); ts_msp.free();
            return wp;
        }

        BDD computeRestrictedTauStar(BDD T_Yu, BDD T_Yc, BDD sig) {
            BDD sigOnNext = sig.replace(currentToNext);
            BDD sameClass = sig.and(sigOnNext).exist(classBitsCube);
            sigOnNext.free();
            BDD T_Yc_filt = T_Yc.and(sameClass);
            sameClass.free();
            BDD T_combined = T_Yu.or(T_Yc_filt);
            T_Yc_filt.free();
            BDD result = computeTauStar(T_combined);
            T_combined.free();
            return result;
        }

        BDD buildIdentity(BDD states) {
            BDD identity = states.id();
            for (int i = 0; i < currentVars.length; i++)
                identity.andWith(factory.ithVar(currentVars[i]).biimpWith(factory.ithVar(nextVars[i])));
            BDD statesNext = states.replace(currentToNext);
            identity.andWith(statesNext);
            return identity;
        }

        RefineResult refineBy(BDD sig, BDD wp, int classCount) {
            BDD sigOnNext = sig.replace(currentToNext);
            BDD reach = wp.relprod(sigOnNext, nextVarsCube);
            sigOnNext.free();

            BDD newSig = factory.zero();
            int newCount = 0;

            for (int c = 0; c < classCount; c++) {
                BDD blockMask = encodeClass(c);
                BDD blockC = sig.and(blockMask).exist(classBitsCube);
                blockMask.free();
                if (blockC.isZero()) { blockC.free(); continue; }
                BDD remaining = blockC.id();
                blockC.free();

                while (!remaining.isZero()) {
                    BDD rep = remaining.satOne(currentVarsCube, false);
                    BDD pattern = rep.and(reach).exist(currentVarsCube);
                    BDD diff = reach.xor(pattern);
                    BDD differs = diff.exist(classBitsCube);
                    diff.free();
                    BDD sameAsRep = remaining.and(differs.not());
                    differs.free();

                    BDD newId = encodeClass(newCount);
                    newSig.orWith(sameAsRep.and(newId));
                    newId.free();
                    newCount++;

                    BDD newRem = remaining.and(sameAsRep.not());
                    remaining.free();
                    remaining = newRem;
                    sameAsRep.free(); pattern.free(); rep.free();
                }
                remaining.free();
            }
            reach.free();
            return new RefineResult(newSig, newCount);
        }

        // -------- Decodificación de class id --------

        int decodeClassFromBDD(BDD onClassBits) {
            // onClassBits debería ser un cube sobre classBits.
            BDD assign = onClassBits.satOne(classBitsCube, false);
            int c = 0;
            BDD remaining = assign.id();
            for (int j = 0; j < numClassBits; j++) {
                BDD pos = factory.ithVar(classBits[j]);
                BDD test = remaining.and(pos);
                if (!test.isZero()) c |= (1 << j);
                test.free(); pos.free();
            }
            assign.free(); remaining.free();
            return c;
        }

        // -------- Codificación / cubos --------

        BDD encodeInt(int value, int[] vars) {
            BDD enc = factory.one();
            for (int j = 0; j < vars.length; j++) {
                BDD bit = factory.ithVar(vars[j]);
                if ((value & (1 << j)) != 0) enc.andWith(bit);
                else                          enc.andWith(bit.not());
            }
            return enc;
        }

        BDD encodeClass(int classId) {
            return encodeInt(classId, classBits);
        }

        BDD buildCube(int[] vars) {
            BDD c = factory.one();
            for (int v : vars) c.andWith(factory.ithVar(v));
            return c;
        }

        // -------- Limpieza --------

        void dispose() {
            if (stateBDDs != null) for (BDD b : stateBDDs) if (b != null) b.free();
            if (nextStateBDDs != null) for (BDD b : nextStateBDDs) if (b != null) b.free();
            if (actionTransitions != null) actionTransitions.values().forEach(BDD::free);
            if (currentVarsCube != null) currentVarsCube.free();
            if (nextVarsCube != null)    nextVarsCube.free();
            if (middleVarsCube != null)  middleVarsCube.free();
            if (classBitsCube != null)   classBitsCube.free();
            if (factory != null) factory.done();
        }
    }

    private static final class RefineResult {
        final BDD newSig;
        final int newCount;
        RefineResult(BDD s, int c) { newSig = s; newCount = c; }
    }
}