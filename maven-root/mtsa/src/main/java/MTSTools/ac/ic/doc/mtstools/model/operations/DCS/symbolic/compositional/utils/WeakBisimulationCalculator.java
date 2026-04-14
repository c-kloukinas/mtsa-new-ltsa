package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import MTSTools.ac.ic.doc.mtstools.model.CustomSymbolicPlant;
import net.sf.javabdd.*;
import java.util.*;

/**
 * Calcula la Synthesis Observational Equivalence (~Υ) sobre los winningStates
 * de una CustomSymbolicPlant, usando BDDs.
 *
 * Dado M = (S, Σ, →, ŝ) con Σ = Ω ∪ Υ, Σc controlables, Σu no controlables,
 * una relación ~Υ ⊆ S×S es synthesis observational equivalence si para todo
 * x1 ~Υ x2:
 *
 *   Condición 1 (u ∈ Σu):
 *     Si x1 -u→ y1, entonces ∃π1,π2 ∈ (Υ∩Σu)* tal que
 *     x2 -π1·PΩ(u)·π2→ y2  con  y1 ~Υ y2
 *
 *   Condición 2 (c ∈ Σc):
 *     Si x1 -c→ y1, entonces ∃ camino x2=x02 -τ1→...→ x2n -PΩ(c)→ y2
 *     con τi ∈ Υ, y1 ~Υ y2, y si τi ∈ Σc entonces x1 ~Υ x2i.
 *
 * -----------------------------------------------------------------------
 * REPRESENTACIÓN — classMap en lugar de bisim(s, s')
 * -----------------------------------------------------------------------
 * El refinamiento interno sigue usando mirrorVars para calcular ~Υ
 * eficientemente (el BDD de bisim interno es compacto con el layout
 * interleaved). Pero el OUTPUT que se expone al solver monolítico
 * se convierte a un classMap:
 *
 *   classMap(s, c0, c1, ..., ck) = true  iff  s pertenece a la clase c
 *
 * donde c es un entero de ceil(log2(numClases)) bits codificado en
 * classBits = [firstFreeVar, firstFreeVar+1, ..., firstFreeVar+k].
 *
 * La expansión en cox() se hace con dos relprod sobre classBits:
 *   clasesEnX  = ∃s.  X(s) ∧ classMap(s, classBits)
 *   X_expanded = ∃c.  clasesEnX(c) ∧ classMap(s, c)
 *
 * Ventajas:
 *   - No requiere replace(mirrorToCurrent) en el hot path de cox()
 *   - classBits son pocos (ceil(log2(numEstados))) y contiguos
 *   - El BDD de classMap es pequeño (vive sobre currentVars ∪ classBits)
 *
 * Layout de variables auxiliares (solo para el cálculo interno):
 *   mirrorVars[i]  = firstFreeVar + i*4      (interleaved con current)
 *   middleVars[i]  = firstFreeVar + i*4 + 1
 *   witnessVars[i] = firstFreeVar + i*4 + 2
 *   (slot +3 reservado)
 *
 * classBits se ubican DESPUÉS del bloque auxiliar:
 *   classBits[j] = firstFreeVar + totalStateBits*4 + j
 */
public class WeakBisimulationCalculator {

    private final BDDFactory factory;
    private final CustomSymbolicPlant plant;

    private final Set<String> internalActions;
    private final Set<String> controllableActions;

    // Vars de planta
    private final int[] currentVars;
    private final int[] nextVars;

    // Vars auxiliares internas (solo para el refinamiento)
    private final int[] mirrorVars;
    private final int[] middleVars;
    private final int[] witnessVars;

    // Vars de clase (output al solver)
    private final int[] classBits;
    private final int   numClassBits;

    // Pairings internos
    private final BDDPairing currentToMirror;
    private final BDDPairing currentToMiddle;
    private final BDDPairing nextToMiddle;
    private final BDDPairing nextToMirror;
    private final BDDPairing mirrorToMiddle;
    private final BDDPairing mirrorToCurrent;
    private final BDDPairing mirrorToWitness;

    // Cubos internos
    private final BDD labelVarsCube;
    private final BDD middleVarsCube;
    private final BDD mirrorVarsCube;
    private final BDD currentVarsCube;
    private final BDD witnessVarsCube;
    private final BDD classBitsCube;
    private final BDD formulaVarsCube;

    // firstFreeVar guardado para getNextFreeVar()
    private final int firstFreeVar;
    private final int totalStateBits;

    // =========================================================
    //  CONSTRUCTOR
    // =========================================================

    public WeakBisimulationCalculator(CustomSymbolicPlant plant,
                                      int firstFreeVar,
                                      Set<String> internalActions,
                                      Set<String> controllableActions) {
        this.factory             = plant.getFactory();
        this.plant               = plant;
        this.firstFreeVar        = firstFreeVar;
        this.internalActions     = Collections.unmodifiableSet(new HashSet<>(internalActions));
        this.controllableActions = Collections.unmodifiableSet(new HashSet<>(controllableActions));

        // 1. Recolectar vars de planta
        List<CustomSymbolicPlant.SymbolicComponent> plantComps = plant.getPlantComponents();
        this.totalStateBits = plantComps.stream()
                .mapToInt(c -> c.getStateVars().length)
                .sum();

        this.currentVars = new int[totalStateBits];
        this.nextVars    = new int[totalStateBits];
        this.mirrorVars  = new int[totalStateBits];
        this.middleVars  = new int[totalStateBits];
        this.witnessVars = new int[totalStateBits];

        int idx = 0;
        for (CustomSymbolicPlant.SymbolicComponent comp : plantComps) {
            int[] sv  = comp.getStateVars();
            int[] nsv = comp.getNextStateVars();
            for (int i = 0; i < sv.length; i++, idx++) {
                currentVars[idx] = sv[i];
                nextVars[idx]    = nsv[i];
                // Layout interleaved — mantiene bisim interno compacto
                mirrorVars[idx]  = firstFreeVar + idx * 4;
                middleVars[idx]  = firstFreeVar + idx * 4 + 1;
                witnessVars[idx] = firstFreeVar + idx * 4 + 2;
                // slot +3 reservado
            }
        }

        // classBits: ceil(log2(totalStateBits+1)) bits, ubicados después del bloque auxiliar
        // En el peor caso hay tantas clases como estados, que es <= 2^totalStateBits.
        // Usamos totalStateBits bits de clase (suficiente para cualquier partición).
        this.numClassBits = totalStateBits;
        this.classBits    = new int[numClassBits];
        int classStart    = firstFreeVar + totalStateBits * 4;
        for (int j = 0; j < numClassBits; j++) {
            classBits[j] = classStart + j;
        }

        // 2. Expandir factory
        int neededVars = classStart + numClassBits;
        if (neededVars > factory.varNum()) {
            factory.setVarNum(neededVars);
        }

        // 3. Pairings internos
        this.currentToMirror = factory.makePair();
        this.currentToMiddle = factory.makePair();
        this.nextToMiddle    = factory.makePair();
        this.nextToMirror    = factory.makePair();
        this.mirrorToMiddle  = factory.makePair();
        this.mirrorToCurrent = factory.makePair();
        this.mirrorToWitness = factory.makePair();

        for (int i = 0; i < totalStateBits; i++) {
            currentToMirror.set(currentVars[i], mirrorVars[i]);
            currentToMiddle.set(currentVars[i], middleVars[i]);
            nextToMiddle   .set(nextVars[i],    middleVars[i]);
            nextToMirror   .set(nextVars[i],    mirrorVars[i]);
            mirrorToMiddle .set(mirrorVars[i],  middleVars[i]);
            mirrorToCurrent.set(mirrorVars[i],  currentVars[i]);
            mirrorToWitness.set(mirrorVars[i],  witnessVars[i]);
        }

        // 4. Cubos
        this.labelVarsCube   = buildCube(plant.getLblVars());
        this.middleVarsCube  = buildCube(middleVars);
        this.mirrorVarsCube  = buildCube(mirrorVars);
        this.currentVarsCube = buildCube(currentVars);
        this.witnessVarsCube = buildCube(witnessVars);
        this.classBitsCube   = buildCube(classBits);

        BDD fCube = factory.one();
        for (CustomSymbolicPlant.SymbolicComponent comp : plant.getFormulaComponents()) {
            for (int v : comp.getStateVars())     fCube.andWith(factory.ithVar(v));
            for (int v : comp.getNextStateVars()) fCube.andWith(factory.ithVar(v));
        }
        this.formulaVarsCube = fCube;

        System.out.println("[BISIM] currentVars:         " + Arrays.toString(currentVars));
        System.out.println("[BISIM] nextVars:             " + Arrays.toString(nextVars));
        System.out.println("[BISIM] mirrorVars:           " + Arrays.toString(mirrorVars));
        System.out.println("[BISIM] classBits:            " + Arrays.toString(classBits));
        System.out.println("[BISIM] internalActions  (Υ): " + internalActions);
        System.out.println("[BISIM] controllableActions:  " + controllableActions);
        System.out.println("[BISIM] Yu (Υ∩Σu):           " + getYu());
        System.out.println("[BISIM] Yc (Υ∩Σc):           " + getYc());
        System.out.println("[BISIM] visibleUnctrl (Ω∩Σu): " + getVisibleUncontrollable());
        System.out.println("[BISIM] visibleCtrl   (Ω∩Σc): " + getVisibleControllable());
    }

    // =========================================================
    //  API PÚBLICA
    // =========================================================

    /**
     * Calcula ~Υ y devuelve un ClassMapInfo que contiene:
     *   classMap(s, classBits) sobre currentVars ∪ classBits
     *
     * @param winningStates BDD sobre currentVars (sin vars de fórmula)
     * @return ClassMapInfo con classMap y metadata para cox()
     */
    public ClassMapInfo compute(BDD winningStates) {

        // Paso 0: restringir winningStates a solo currentVars de esta subplanta.
        // winningStates puede contener vars de otras subplantas ya procesadas
        // (batches anteriores) que contaminarían effectiveStates y la bisim.
        Set<Integer> currentVarSet = new HashSet<>();
        for (int cv : currentVars) currentVarSet.add(cv);

        BDD cleanWinning = winningStates.id();
        int[] wsProfile = winningStates.varProfile();
        for (int v = 0; v < wsProfile.length; v++) {
            if (wsProfile[v] > 0 && !currentVarSet.contains(v)) {
                BDD cube = factory.ithVar(v);
                BDD tmp  = cleanWinning.exist(cube);
                cleanWinning.free();
                cube.free();
                cleanWinning = tmp;
            }
        }

        // Paso 1: transiciones restringidas a estados válidos de la subplanta
        BDD winNext = cleanWinning.replace(buildCurrentToNextPairing());
        BDD T_win   = plant.getComposedTransitions()
                .and(cleanWinning)
                .andWith(winNext)
                .exist(formulaVarsCube);

        // Limpiar vars extra de T_win — vars de otras subplantas que no son
        // currentVars ni nextVars de esta subplanta (ej: vars de batches anteriores)
        Set<Integer> allowedVars = new HashSet<>();
        for (int v : currentVars) allowedVars.add(v);
        for (int v : nextVars)    allowedVars.add(v);
        int[] tProfile = T_win.varProfile();
        for (int v = 0; v < tProfile.length; v++) {
            if (tProfile[v] > 0 && !allowedVars.contains(v)) {
                BDD cube = factory.ithVar(v);
                BDD tmp  = T_win.exist(cube);
                T_win.free();
                cube.free();
                T_win = tmp;
            }
        }

        // Paso 1b: estados efectivos
        BDD effectiveStates = cleanWinning.isOne()
                ? computeReachableStates(T_win)
                : cleanWinning.id();
        cleanWinning.free();

        int numStates = (int) effectiveStates.satCount(buildCube(currentVars));
        System.out.println("[BISIM] effectiveStates satCount=" + numStates);

        BDD effectiveNext = effectiveStates.replace(buildCurrentToNextPairing());

        // Paso 2: separar T_Yu y T_Yc
        BDD T_Yu = buildInternalTransitions(T_win, false);
        BDD T_Yc = buildInternalTransitions(T_win, true);

        System.out.println("[BISIM] T_Yu nodes=" + T_Yu.nodeCount()
                + " isZero=" + T_Yu.isZero());
        System.out.println("[BISIM] T_Yc nodes=" + T_Yc.nodeCount()
                + " isZero=" + T_Yc.isZero());

        // Paso 3: tauStar_Yu
        BDD tauStar_Yu = computeTauStar(T_Yu);
        tauStar_Yu.orWith(buildIdentity(effectiveStates));

        // Paso 4: wpFixed
        Map<String, BDD> wpFixed = new HashMap<>();
        for (String action : getVisibleUncontrollable()) {
            BDD T_a     = extractActionTransitions(T_win, action);
            BDD wp      = computeWeakPost(tauStar_Yu, T_a);
            BDD wpClean = wp.and(effectiveStates).andWith(effectiveNext.id());
            BDD wpMirr  = wpClean.replace(nextToMirror);
            wp.free(); wpClean.free(); T_a.free();
            wpFixed.put(action, wpMirr);
        }

        // Paso 5: T_a visibles controlables
        Map<String, BDD> T_controllableVisible = new HashMap<>();
        for (String action : getVisibleControllable()) {
            T_controllableVisible.put(action, extractActionTransitions(T_win, action));
        }

        // Paso 6: refinamiento — produce bisim(s, s') interno sobre currentVars ∪ mirrorVars
        BDD bisimInternal = computePartitionRefinement(
                effectiveStates, wpFixed, T_controllableVisible,
                T_Yu, T_Yc, tauStar_Yu, effectiveStates, effectiveNext);

        // Limpieza interna
        tauStar_Yu.free();
        effectiveNext.free();
        wpFixed.values().forEach(BDD::free);
        T_controllableVisible.values().forEach(BDD::free);
        T_Yu.free();
        T_Yc.free();

        // Guardar estados fuente de T_win proyectados sobre solo currentVars.
        // exist(nextVars) elimina las vars "next", luego buildCubeExcluding
        // elimina cualquier var extra (goal, otras subplantas) dejando
        // solo currentVars=[2,4] en el soporte. Esto es necesario para que
        // expandY pueda hacer AND con el contexto completo (goal incluido)
        // sin conflictos de valor.
        BDD rawForExpand = T_win.exist(buildCube(nextVars));
        BDD extraCube    = buildCubeExcluding(currentVars, rawForExpand);
        BDD effectiveStatesForExpand = rawForExpand.exist(extraCube);
        rawForExpand.free();
        extraCube.free();
        T_win.free();

        BDD cleanBisim = bisimInternal.exist(middleVarsCube).exist(witnessVarsCube);
        bisimInternal.free();

        // Paso 7: convertir bisim(s,s') → classMap(s, classBits)
        BDD classMap = buildClassMap(cleanBisim, effectiveStates);
        cleanBisim.free();
        effectiveStates.free();

        int numClasses = (int) classMap.satCount(
                buildCube(concat(currentVars, classBits))) / numStates;
        System.out.println("[BISIM] Clases de equivalencia: ~" + numClasses);
        System.out.println("[BISIM] classMap nodes=" + classMap.nodeCount());

        return new ClassMapInfo(classMap, currentVars.clone(), classBits.clone(),
                currentVarsCube.id(), classBitsCube.id(), effectiveStatesForExpand);
    }

    // =========================================================
    //  CONVERSIÓN bisim(s,s') → classMap(s, classBits)
    // =========================================================

    /**
     * Convierte la bisimulación en forma de pares (s, s') a un mapa de clases
     * (s, classId) donde classId es un entero binario en classBits.
     *
     * Algoritmo:
     *   1. Enumerar las clases iterando sobre estados representantes.
     *   2. Para cada clase c (representante r):
     *      a. Obtener todos los s equivalentes a r: clase_c = bisim(r, ·) proyectado
     *      b. Codificar c en classBits y hacer AND con clase_c(s)
     *      c. Agregar al classMap
     *   3. Eliminar estados ya clasificados y repetir.
     */
    private BDD buildClassMap(BDD bisim, BDD effectiveStates) {
        BDD classMap     = factory.zero();
        BDD unclassified = effectiveStates.id();
        int classId      = 0;

        BDDPairing mirrorToCurrentLocal = mirrorToCurrent;

        while (!unclassified.isZero()) {
            // Tomar un representante: primer estado no clasificado
            BDD rep = unclassified.satOne(currentVarsCube, false);

            // Obtener la clase de rep: todos los s' tales que bisim(rep, s')
            // bisim(rep, s') — fijar s=rep, proyectar s' (mirrorVars) → currentVars
            BDD crossed   = rep.and(bisim);           // (rep_fixed, mirror)
            BDD inMirror  = crossed.exist(currentVarsCube); // solo mirrorVars
            crossed.free();
            BDD classStates = inMirror.replace(mirrorToCurrentLocal); // → currentVars
            inMirror.free();

            // Codificar classId en classBits
            BDD classEncoding = encodeClass(classId);

            // classMap += classStates(s) ∧ classEncoding(classBits)
            BDD entry = classStates.and(classEncoding);
            classEncoding.free();
            classMap = classMap.orWith(entry);

            // Remover esta clase de unclassified
            BDD newUnclassified = unclassified.and(classStates.not());
            unclassified.free();
            unclassified = newUnclassified;
            classStates.free();
            rep.free();

            classId++;
        }

        unclassified.free();
        return classMap;
    }

    /**
     * Codifica un entero classId como BDD sobre classBits.
     * classBits[0] es el bit menos significativo.
     */
    private BDD encodeClass(int classId) {
        BDD encoding = factory.one();
        for (int j = 0; j < numClassBits; j++) {
            BDD bitVar = factory.ithVar(classBits[j]);
            if ((classId & (1 << j)) != 0) {
                encoding.andWith(bitVar);
            } else {
                encoding.andWith(bitVar.not());
            }
        }
        return encoding;
    }

    // =========================================================
    //  CLAUSURA TRANSITIVA
    // =========================================================

    private BDD computeTauStar(BDD T) {
        BDD R    = T.id();
        BDD prev = factory.zero();

        while (!R.equals(prev)) {
            prev.free();
            prev = R.id();

            BDD R_sz  = R.replace(nextToMiddle);
            BDD R_zsp = R.replace(currentToMiddle);
            BDD step  = R_sz.relprod(R_zsp, middleVarsCube);
            R_sz.free();
            R_zsp.free();
            R = R.orWith(step);
        }

        prev.free();
        return R;
    }

    // =========================================================
    //  CLAUSURA TAU RESTRINGIDA (condición 2)
    // =========================================================

    private BDD computeRestrictedTauStar(BDD T_Yu, BDD T_Yc, BDD bisim, BDD winningStates) {
        BDD R    = buildIdentity(winningStates);
        BDD prev = factory.zero();

        while (!R.equals(prev)) {
            prev.free();
            prev = R.id();

            BDD R_om   = R.replace(nextToMiddle);
            BDD TYu_mz = T_Yu.replace(currentToMiddle);
            BDD stepYu = R_om.relprod(TYu_mz, middleVarsCube);
            R_om.free();
            TYu_mz.free();

            BDD R_mirr     = R.replace(nextToMirror);
            BDD R_filtered = R_mirr.and(bisim);
            R_mirr.free();

            BDD TYc_mirr = T_Yc.replace(currentToMirror);
            BDD stepYc   = R_filtered.relprod(TYc_mirr, mirrorVarsCube);
            R_filtered.free();
            TYc_mirr.free();

            R = R.orWith(stepYu).orWith(stepYc);
        }

        prev.free();
        return R;
    }

    // =========================================================
    //  WEAK POST
    // =========================================================

    private BDD computeWeakPost(BDD tauStar, BDD T_a) {
        BDD ts_sz   = tauStar.replace(nextToMiddle);
        BDD Ta_zzp  = T_a.replace(currentToMiddle);
        BDD joined1 = ts_sz.relprod(Ta_zzp, middleVarsCube);
        ts_sz.free();
        Ta_zzp.free();

        BDD j1_sm  = joined1.replace(nextToMiddle);
        BDD ts_msp = tauStar.replace(currentToMiddle);
        joined1.free();
        BDD wp = j1_sm.relprod(ts_msp, middleVarsCube);
        j1_sm.free();
        ts_msp.free();

        return wp;
    }

    // =========================================================
    //  REFINAMIENTO DE PARTICIONES
    // =========================================================

    private BDD computePartitionRefinement(
            BDD winningStates,
            Map<String, BDD> wpFixed,
            Map<String, BDD> T_controllableVisible,
            BDD T_Yu,
            BDD T_Yc,
            BDD tauStar_Yu,
            BDD winningStatesForClean,
            BDD effectiveNext) {

        BDD winMirror = winningStates.replace(currentToMirror);
        BDD bisim     = winningStates.and(winMirror);
        winMirror.free();

        System.out.println("[BISIM] Pares iniciales: "
                + (int) bisim.satCount(buildCube(concat(currentVars, mirrorVars))));

        BDD prev = factory.zero();
        int iterations = 0;

        while (!bisim.equals(prev)) {
            prev.free();
            prev = bisim.id();
            iterations++;

            BDD tauStar_Yc = computeRestrictedTauStar(T_Yu, T_Yc, bisim, winningStates);
            tauStar_Yc.orWith(buildIdentity(winningStates));

            System.out.println("[BISIM] iter=" + iterations
                    + " tauStar_Yc.nodes=" + tauStar_Yc.nodeCount());

            for (Map.Entry<String, BDD> e : wpFixed.entrySet()) {
                bisim = refineWith(bisim, e.getValue(), e.getKey(), iterations);
            }

            for (Map.Entry<String, BDD> e : T_controllableVisible.entrySet()) {
                BDD wp      = computeWeakPost(tauStar_Yc, e.getValue());
                BDD wpClean = wp.and(winningStatesForClean).andWith(effectiveNext.id());
                BDD wpMirr  = wpClean.replace(nextToMirror);
                wp.free(); wpClean.free();
                bisim = refineWith(bisim, wpMirr, e.getKey(), iterations);
                wpMirr.free();
            }

            tauStar_Yc.free();
        }

        System.out.println("[BISIM] Convergió en " + iterations + " iteraciones.");
        System.out.println("[BISIM] Pares finales: "
                + (int) bisim.satCount(buildCube(concat(currentVars, mirrorVars))));

        prev.free();
        return bisim;
    }

    private BDD refineWith(BDD bisim, BDD wp, String label, int iter) {
        BDD reachS      = wp.replace(mirrorToWitness);
        BDD reachMirror = reachS.replace(currentToMirror);

        BDD xor           = reachS.xor(reachMirror);
        reachS.free();
        reachMirror.free();

        BDD distinguishable = xor.exist(witnessVarsCube);
        xor.free();

        BDD newBisim = bisim.and(distinguishable.not());
        distinguishable.free();
        bisim.free();

        System.out.println("[BISIM]   iter=" + iter + " action='" + label
                + "' bisim.nodes=" + newBisim.nodeCount());
        return newBisim;
    }

    // =========================================================
    //  HELPERS INTERNOS
    // =========================================================

    private Set<String> getYu() {
        Set<String> yu = new HashSet<>(internalActions);
        yu.removeAll(controllableActions);
        return yu;
    }

    private Set<String> getYc() {
        Set<String> yc = new HashSet<>(internalActions);
        yc.retainAll(controllableActions);
        return yc;
    }

    private Set<String> getVisibleUncontrollable() {
        Set<String> all = plant.getAllActions();
        all.removeAll(internalActions);
        all.removeAll(controllableActions);
        return all;
    }

    private Set<String> getVisibleControllable() {
        Set<String> all = plant.getAllActions();
        all.removeAll(internalActions);
        all.retainAll(controllableActions);
        return all;
    }

    private BDD buildInternalTransitions(BDD T_win, boolean controllable) {
        BDD result = factory.zero();
        for (String action : internalActions) {
            if (controllableActions.contains(action) == controllable) {
                result.orWith(extractActionTransitions(T_win, action));
            }
        }
        return result;
    }

    private BDD extractActionTransitions(BDD T_win, String action) {
        BDD lbl = plant.getLabelEncoding(action);
        BDD T_a = T_win.and(lbl).exist(labelVarsCube);
        lbl.free();
        return T_a;
    }

    private BDD buildIdentity(BDD winningStates) {
        BDD identity = winningStates.id();
        for (int i = 0; i < currentVars.length; i++) {
            identity.andWith(
                    factory.ithVar(currentVars[i]).biimpWith(factory.ithVar(nextVars[i]))
            );
        }
        BDD winNext = winningStates.replace(buildCurrentToNextPairing());
        identity.andWith(winNext);
        return identity;
    }

    public int[] getCurrentVars() {
        return currentVars.clone();
    }

    private BDD buildCubeExcluding(int[] keepVars, BDD bdd) {
        Set<Integer> keep = new HashSet<>();
        for (int v : keepVars) keep.add(v);
        BDD cube = factory.one();
        int[] profile = bdd.varProfile();
        for (int v = 0; v < profile.length; v++) {
            if (profile[v] > 0 && !keep.contains(v)) {
                cube.andWith(factory.ithVar(v));
            }
        }
        return cube;
    }

    private BDDPairing buildCurrentToNextPairing() {
        BDDPairing p = factory.makePair();
        for (int i = 0; i < currentVars.length; i++) {
            p.set(currentVars[i], nextVars[i]);
        }
        return p;
    }

    private BDDPairing buildNextToCurrentPairing() {
        BDDPairing p = factory.makePair();
        for (int i = 0; i < currentVars.length; i++) {
            p.set(nextVars[i], currentVars[i]);
        }
        return p;
    }

    private BDD computeReachableStates(BDD T_win) {
        BDD reached = plant.getInitial().id();
        BDD prev    = factory.zero();

        int[] lblVars = plant.getLblVars();
        int[] toExist = lblVars != null ? concat(currentVars, lblVars) : currentVars;
        BDD existCube = buildCube(toExist);

        BDDPairing nextToCurrent = buildNextToCurrentPairing();

        while (!reached.equals(prev)) {
            prev.free();
            prev = reached.id();

            BDD frontier    = reached.and(T_win);
            BDD image       = frontier.exist(existCube);
            frontier.free();

            BDD imageShifted = image.replace(nextToCurrent);
            image.free();

            reached = reached.orWith(imageShifted);
        }

        prev.free();
        existCube.free();
        return reached;
    }

    /**
     * Devuelve el primer índice de variable libre después de todos los
     * vars auxiliares de este calculator (mirror, middle, witness, classBits).
     */
    public int getNextFreeVar() {
        return classBits[classBits.length - 1] + 1;
    }

    private BDD buildCube(int[] vars) {
        BDD cube = factory.one();
        for (int v : vars) cube.andWith(factory.ithVar(v));
        return cube;
    }

    private int[] concat(int[] a, int[] b) {
        int[] r = new int[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    // =========================================================
    //  OUTPUT — ClassMapInfo
    // =========================================================

    /**
     * Información de clases de equivalencia para usar en cox().
     *
     * classMap(s, classBits) — BDD sobre currentVars ∪ classBits.
     *
     * Expansión en cox():
     *   clasesEnX  = classMap.relprod(X, currentVarsCube)  — qué clases hay en X
     *   X_expanded = classMap.relprod(clasesEnX, classBitsCube) — todos los estados de esas clases
     *
     * Ambas operaciones son relprod sobre vars pequeñas y contiguas.
     * No requiere replace().
     */
    public static class ClassMapInfo {
        /** BDD sobre currentVars ∪ classBits */
        public final BDD   classMap;
        /** Índices de currentVars de esta subplanta */
        public final int[] currentVars;
        /** Índices de classBits de esta subplanta */
        public final int[] classBits;
        /** Cubo de currentVars para relprod */
        public final BDD   currentVarsCube;
        /** Cubo de classBits para relprod */
        public final BDD   classBitsCube;
        /**
         * Estados efectivos de la subplanta sobre currentVars.
         * Puede ser one() si todos los estados son alcanzables.
         * Usado en expandY cuando classMap no tiene vars de estado en su soporte.
         */
        public final BDD   effectiveStates;

        public ClassMapInfo(BDD classMap,
                            int[] currentVars,
                            int[] classBits,
                            BDD currentVarsCube,
                            BDD classBitsCube,
                            BDD effectiveStates) {
            this.classMap        = classMap;
            this.currentVars     = currentVars;
            this.classBits       = classBits;
            this.currentVarsCube = currentVarsCube;
            this.classBitsCube   = classBitsCube;
            this.effectiveStates = effectiveStates;
        }

        public void free() {
            classMap.free();
            currentVarsCube.free();
            classBitsCube.free();
            effectiveStates.free();
        }
    }
}