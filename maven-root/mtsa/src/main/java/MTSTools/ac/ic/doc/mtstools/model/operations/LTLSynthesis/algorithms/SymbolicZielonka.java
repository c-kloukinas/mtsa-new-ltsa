package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.algorithms;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.SymbolicPlantDPAProduct;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.Set;

/**
 * Zielonka's recursive algorithm for solving two-player parity games,
 * implemented symbolically over BDDs.
 *
 * <h3>Game Structure</h3>
 * The game is played on the product automaton (plant ⊗ DPA) between:
 * <ul>
 *   <li><b>System (player 0 / even)</b>: controls controllable actions. Wins if
 *       the parity condition is satisfied (highest priority seen infinitely often is even).</li>
 *   <li><b>Environment (player 1 / odd)</b>: controls uncontrollable actions. Wins otherwise.</li>
 * </ul>
 *
 * <h3>Controllable Predecessor Semantics</h3>
 * <p>
 * In the Ramadge-Wonham supervisory control framework:
 * <ul>
 *   <li>Uncontrollable actions are always enabled — the system cannot prevent them.</li>
 *   <li>The system can disable controllable actions but cannot force them if the plant
 *       does not enable them.</li>
 * </ul>
 *
 * <h3>Attractor Definitions</h3>
 *
 * <b>System Attractor (AttrSys):</b> Fixed point μX. U ∪ CPreSys(X) where
 * <pre>
 *   CPreSys(X) = { v | ∀ u ∈ Uncontrollable : succ(v,u) ⊆ X }   // env can't escape
 *              ∧ { v | ∃ a ∈ AllActions       : succ(v,a) ∩ X ≠ ∅ } // game doesn't deadlock
 * </pre>
 * Intuitively: the system can guarantee reaching X by letting only "safe" actions happen.
 * Every uncontrollable successor must stay in X, and at least one successor is in X.
 *
 * <b>Environment Attractor (AttrEnv):</b> Fixed point μX. U ∪ CPreEnv(X) where
 * <pre>
 *   CPreEnv(X) = { v | ∃ u ∈ Uncontrollable : succ(v,u) ∩ X ≠ ∅ }   // env can force into X
 *              ∨ { v | ∀ a ∈ AllActions       : succ(v,a) ⊆ X }        // sys has no escape
 * </pre>
 * Intuitively: the environment wins if it can fire an uncontrollable action into X,
 * or if all actions lead to X anyway.
 *
 * <h3>Zielonka's Algorithm</h3>
 * <pre>
 *   Zielonka(V, maxColor):
 *     if V = ∅: return (∅, ∅)
 *
 *     p = maxColor
 *     player = p % 2          // 0 = system, 1 = environment
 *     U = { v ∈ V | color(v) = p }
 *     A = Attr[player](U, V)
 *
 *     (W0', W1') = Zielonka(V \ A, p)
 *
 *     opponent = 1 - player
 *     if W[opponent]' = ∅:
 *       W[player] = V;  W[opponent] = ∅
 *     else:
 *       B = Attr[opponent](W[opponent]', V)
 *       (W0'', W1'') = Zielonka(V \ B, p)
 *       W[player] = W[player]''
 *       W[opponent] = W[opponent]'' ∪ B
 *
 *     return (W0, W1)
 * </pre>
 */
public class SymbolicZielonka {

    private final BDDFactory factory;
    private final SymbolicPlantMonolithic plant;
    private final SymbolicPlantDPAProduct product;

    // --- BDD variables ---
    private final int[] allStateVars;      // plant state vars + DPA state vars (current)
    private final int[] allNextStateVars;  // plant next vars + DPA next vars
    private final int[] labelVars;         // action label vars

    // --- Cubes for quantification ---
    private final BDD allNextAndLabelCube; // ∃ nextState, label
    private final BDD labelCube;           // ∃ label
    private final BDD allNextCube;         // ∃ nextState

    // --- Action classification ---
    private final BDD controllableActionsBDD;   // ∨ { encode(a) | a ∈ controllable }
    private final BDD uncontrollableActionsBDD; // ∨ { encode(a) | a ∈ uncontrollable }

    // --- Transition relation and pairing ---
    private final BDD transitions;
    private final net.sf.javabdd.BDDPairing nextToCurrent;

    // --- Parity info ---
    private final int[] priorityByDpaState;
    private int maxColor;

    // --- Result ---
    private BDD winningSys;   // W0: winning region for system
    private BDD winningEnv;   // W1: winning region for environment

    /**
     * @param plant           the symbolic plant
     * @param product         the plant ⊗ DPA product
     * @param controllable    set of controllable action names
     * @param uncontrollable  set of uncontrollable action names
     */
    public SymbolicZielonka(SymbolicPlantMonolithic plant,
                            SymbolicPlantDPAProduct product,
                            Set<String> controllable,
                            Set<String> uncontrollable) {
        this.factory = plant.getFactory();
        this.plant = plant;
        this.product = product;

        // --- Combine all state vars (plant + DPA) ---
        int[] plantState = plant.getStateVars();
        int[] dpaState = product.getDpaStateVars();
        this.allStateVars = concat(plantState, dpaState);

        int[] plantNext = plant.getNextStateVars();
        int[] dpaNext = product.getDpaNextStateVars();
        this.allNextStateVars = concat(plantNext, dpaNext);

        this.labelVars = plant.getLblVars();

        // --- Build quantification cubes ---
        this.allNextCube = buildCube(allNextStateVars);
        this.labelCube = buildCube(labelVars);
        this.allNextAndLabelCube = allNextCube.and(labelCube);

        // --- Build next→current pairing ---
        this.nextToCurrent = factory.makePair();
        for (int i = 0; i < allStateVars.length; i++) {
            nextToCurrent.set(allNextStateVars[i], allStateVars[i]);
        }

        // --- Encode controllable / uncontrollable actions as BDDs ---
        this.controllableActionsBDD = encodeActionSet(controllable);
        this.uncontrollableActionsBDD = encodeActionSet(uncontrollable);

        // --- Transition relation of the product ---
        this.transitions = product.getProductTransitions();

        // --- Parity ---
        this.priorityByDpaState = product.getPriorityByDpaState();
        System.err.println("[Zielonka] priorityByDpaState length: " + priorityByDpaState.length);
        for (int i = 0; i < priorityByDpaState.length; i++) {
            System.err.println("[Zielonka] priority[" + i + "] = " + priorityByDpaState[i]);
        }
        int mc = 0;
        for (int c : priorityByDpaState) {
            if (c > mc) mc = c;
        }
        this.maxColor = mc;
        System.err.println("[Zielonka] maxColor = " + maxColor);
    }

    /**
     * Runs Zielonka's algorithm. Call this once, then use getters.
     * @param gameStates the set of reachable/relevant product states (BDD over allStateVars).
     *                   Typically product initial → reachable set computation, or factory.one()
     *                   if you want to solve over all encodable states.
     */
    public void solve(BDD gameStates) {
        BDD[] result = zielonka(gameStates, maxColor);
        this.winningSys = result[0];
        this.winningEnv = result[1];
    }

    /**
     * @return true if the initial state of the product is in the system's winning region.
     */
    public boolean isWinning() {
        if (winningSys == null) {
            throw new IllegalStateException("Call solve() first");
        }
        BDD init = product.getProductInitial();
        BDD test = winningSys.and(init);
        boolean result = !test.isZero();
        test.free();
        return result;
    }

    // ================================================================
    // ZIELONKA (RECURSIVE)
    // ================================================================

    /**
     * Zielonka(V, maxColor) → (W0, W1)
     * W0 = winning region for system (player 0, even)
     * W1 = winning region for environment (player 1, odd)
     */
    private BDD[] zielonka(BDD V, int p) {
        // Base case: empty game
        if (V.isZero()) {
            return new BDD[]{ factory.zero(), factory.zero() };
        }

        // Find effective max color in V
        // (optimization: skip colors not present in V)
        while (p >= 0 && colorStates(p).and(V).isZero()) {
            p--;
        }
        if (p < 0) {
            // No colors at all → all states "win" for even (color 0 is even by convention)
            return new BDD[]{ V.id(), factory.zero() };
        }

        int player = p % 2; // 0 = system (even), 1 = environment (odd)

        // U = states in V with color p
        BDD U = colorStates(p).and(V);

        // A = Attr[player](U) within V
        BDD A = attractor(player, U, V);

        // Recurse on V \ A
        BDD VminusA = V.and(A.not());
        BDD[] sub1 = zielonka(VminusA, p);
        // sub1[0] = W0', sub1[1] = W1'

        int opponent = 1 - player;

        if (sub1[opponent].isZero()) {
            // Opponent didn't win anything in the subgame → player wins all of V
            BDD[] result = new BDD[2];
            result[player] = V.id();
            result[opponent] = factory.zero();

            // Cleanup
            U.free(); A.free(); VminusA.free();
            sub1[0].free(); sub1[1].free();

            return result;
        } else {
            // B = Attr[opponent](W[opponent]') within V
            BDD B = attractor(opponent, sub1[opponent], V);

            // Recurse on V \ B
            BDD VminusB = V.and(B.not());
            BDD[] sub2 = zielonka(VminusB, p);

            BDD[] result = new BDD[2];
            result[player] = sub2[player]; // don't free, it's the result
            result[opponent] = sub2[opponent].or(B);

            // Cleanup
            U.free(); A.free(); VminusA.free();
            sub1[0].free(); sub1[1].free();
            B.free(); VminusB.free();
            sub2[opponent].free(); // we already or'd it into result

            return result;
        }
    }

    // ================================================================
    // ATTRACTORS
    // ================================================================

    /**
     * Computes the attractor for the given player within the game restricted to V.
     *
     * @param player 0 = system, 1 = environment
     * @param target the target set to attract towards (BDD over current state vars)
     * @param V      the game arena (BDD over current state vars)
     * @return the attractor set (includes target), BDD over current state vars
     */
    private BDD attractor(int player, BDD target, BDD V) {
        // Restrict transitions to V → V
        BDD transInV = restrictTransitionsToArena(V);

        BDD attr = target.id();
        BDD old;

        do {
            old = attr.id();

            BDD pre;
            if (player == 0) {
                pre = cpreSys(attr, transInV);
            } else {
                pre = cpreEnv(attr, transInV);
            }

            // Only add states that are in V
            attr.orWith(pre.and(V));
            pre.free();

        } while (!attr.equals(old));

        old.free();
        transInV.free();
        return attr;
    }

    /**
     * Controllable predecessor for System (player 0).
     *
     * <pre>
     * CPreSys(X) = { v ∈ V |
     *     ∀ u ∈ Uncontrollable : (v,u,v') ∈ T → v' ∈ X     // env can't escape
     *   ∧ ∃ a ∈ AllActions     : (v,a,v') ∈ T ∧ v' ∈ X      // not stuck
     * }
     * </pre>
     *
     * Symbolically:
     * <pre>
     *   targetNext = X renamed to next-vars
     *
     *   // States that have at least one successor in X (any action)
     *   existsGood = ∃ next,lbl . (T ∧ targetNext)
     *
     *   // States that have an uncontrollable successor OUTSIDE X
     *   badUnctrl = ∃ next,lbl . (T ∧ unctrlBDD ∧ ¬targetNext)
     *
     *   CPreSys(X) = existsGood ∧ ¬badUnctrl
     * </pre>
     */
    private BDD cpreSys(BDD target, BDD trans) {
        BDD targetNext = targetToNextVars(target);

        // ∃ next, lbl . (T ∧ targetNext) → states with at least one good successor
        BDD existsGood = trans.and(targetNext).exist(allNextAndLabelCube);

        // ∃ next, lbl . (T ∧ unctrl ∧ ¬targetNext) → states with a bad uncontrollable successor
        BDD notTargetNext = targetNext.not();
        BDD badUnctrl = trans.and(uncontrollableActionsBDD).and(notTargetNext)
                .exist(allNextAndLabelCube);

        // CPreSys = existsGood ∧ ¬badUnctrl
        BDD result = existsGood.and(badUnctrl.not());

        // Cleanup
        targetNext.free();
        existsGood.free();
        notTargetNext.free();
        badUnctrl.free();

        return result;
    }

    /**
     * Controllable predecessor for Environment (player 1).
     *
     * <pre>
     * CPreEnv(X) = { v ∈ V |
     *     ∃ u ∈ Uncontrollable : (v,u,v') ∈ T ∧ v' ∈ X       // env can force into X
     *   ∨ (∀ a ∈ AllActions    : (v,a,v') ∈ T → v' ∈ X)       // sys has no escape
     * }
     * </pre>
     *
     * Symbolically:
     * <pre>
     *   targetNext = X renamed to next-vars
     *
     *   // States where env has an uncontrollable move into X
     *   envForces = ∃ next,lbl . (T ∧ unctrlBDD ∧ targetNext)
     *
     *   // States where ALL successors are in X (sys can't escape at all)
     *   badAny = ∃ next,lbl . (T ∧ ¬targetNext)
     *   allGood = ¬badAny  // but only for states that actually have successors
     *   hasSucc = ∃ next,lbl . T
     *   sysTrapped = allGood ∧ hasSucc
     *
     *   CPreEnv(X) = envForces ∨ sysTrapped
     * </pre>
     */
    private BDD cpreEnv(BDD target, BDD trans) {
        BDD targetNext = targetToNextVars(target);

        // ∃ next, lbl . (T ∧ unctrl ∧ targetNext) → env can force into X
        BDD envForces = trans.and(uncontrollableActionsBDD).and(targetNext)
                .exist(allNextAndLabelCube);

        // ∃ next, lbl . (T ∧ ¬targetNext) → states with some successor outside X
        BDD notTargetNext = targetNext.not();
        BDD badAny = trans.and(notTargetNext).exist(allNextAndLabelCube);

        // States that have at least one successor
        BDD hasSucc = trans.exist(allNextAndLabelCube);

        // sysTrapped = has successors, and none of them escape X
        BDD sysTrapped = hasSucc.and(badAny.not());

        BDD result = envForces.or(sysTrapped);

        // Cleanup
        targetNext.free();
        envForces.free();
        notTargetNext.free();
        badAny.free();
        hasSucc.free();
        sysTrapped.free();

        return result;
    }

    // ================================================================
    // HELPERS
    // ================================================================

    /**
     * Returns BDD of all product states (s,q) where color(q) == c.
     * The BDD is over dpaStateVars only (acts as a constraint on the DPA component).
     */
    private BDD colorStates(int color) {
        BDD result = factory.zero();
        int[] dpaVars = product.getDpaStateVars();
        for (int q = 0; q < priorityByDpaState.length; q++) {
            if (priorityByDpaState[q] == color) {
                result.orWith(encodeDpaState(q, dpaVars));
            }
        }
        return result;
    }

    /** Encodes DPA state q as a conjunction of literals over the given var array. */
    private BDD encodeDpaState(int q, int[] vars) {
        BDD res = factory.one();
        for (int i = 0; i < vars.length; i++) {
            boolean bit = ((q >> i) & 1) == 1;
            BDD lit = bit ? factory.ithVar(vars[i]) : factory.nithVar(vars[i]);
            BDD tmp = res.and(lit);
            res.free();
            lit.free();
            res = tmp;
        }
        return res;
    }

    /**
     * Renames a BDD from current state vars to next state vars.
     * Used to express "target in the successor" for pre-image computation.
     */
    private BDD targetToNextVars(BDD target) {
        net.sf.javabdd.BDDPairing currentToNext = factory.makePair();
        for (int i = 0; i < allStateVars.length; i++) {
            currentToNext.set(allStateVars[i], allNextStateVars[i]);
        }
        return target.replace(currentToNext);
    }

    /**
     * Restricts the product transitions to only those whose source AND target
     * are within the arena V. This is needed because Zielonka recurses on sub-arenas.
     *
     * trans_in_V = T ∧ V(current) ∧ V(next)
     */
    private BDD restrictTransitionsToArena(BDD V) {
        BDD Vnext = targetToNextVars(V);
        BDD restricted = transitions.and(V).and(Vnext);
        Vnext.free();
        return restricted;
    }

    /** Builds a conjunction cube for existential quantification. */
    private BDD buildCube(int[] vars) {
        BDD cube = factory.one();
        for (int v : vars) {
            cube.andWith(factory.ithVar(v));
        }
        return cube;
    }

    /** Encodes a set of action names as the disjunction of their label encodings. */
    private BDD encodeActionSet(Set<String> actions) {
        BDD result = factory.zero();
        for (String act : actions) {
            result.orWith(plant.getLabelEncoding(act));
        }
        return result;
    }

    /** Concatenates two int arrays. */
    private static int[] concat(int[] a, int[] b) {
        int[] result = new int[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return result;
    }

    // ================================================================
    // GETTERS
    // ================================================================

    /** Winning region for the system (player 0 / even). */
    public BDD getWinningSys() { return winningSys; }

    /** Winning region for the environment (player 1 / odd). */
    public BDD getWinningEnv() { return winningEnv; }
}