package MTSTools.ac.ic.doc.mtstools.model;

import net.sf.javabdd.*;
import java.util.*;

public class SymbolicPlant {

    private final List<SymbolicComponent> components;
    private final BDDFactory factory;
    private final Set<String> allActions;
    public Map<String, BDD> transByAction = new HashMap<>();

    private List<BDD> Ji_env = new ArrayList<>();
    private List<BDD> Ji_sys = new ArrayList<>();

    public SymbolicPlant(List<LTS<Long, String>> ltss) {

        // 1. Compute per-component state bit widths
        List<Integer> bitsPerComponent = new ArrayList<>();
        int totalVars = 0;
        for (LTS<Long, String> lts : ltss) {
            int bits = (int) Math.ceil(Math.log(lts.getStates().size()) / Math.log(2));
            if (bits == 0) bits = 1; // at least 1 bit for a single-state LTS
            bitsPerComponent.add(bits);

            totalVars += bits * 2; // reserve current + next state variables
        }

        // 2. Initialize BDD factory
        factory = JFactory.init(1000000, 100000);
        factory.setVarNum(totalVars);

        // 3. Initialize components
        components = new ArrayList<>();
        allActions = new HashSet<>();
        int offset = 0;
        for (int i = 0; i < ltss.size(); i++) {
            LTS<Long, String> lts = ltss.get(i);
            
            int bits = bitsPerComponent.get(i);

            SymbolicComponent comp = new SymbolicComponent(lts, factory, offset, bits);
            components.add(comp);
//            Ji_env.add(comp.getMarkedStatesBDD());
            if(lts instanceof MarkedLTS){
                Ji_sys.add(comp.getMarkedStatesBDD());
            }

            offset += bits * 2; // advance offset for next component (current + next)
            allActions.addAll(lts.getActions());
        }
    }

    /** Compose components symbolically with parallel composition */
    public BDD composeParallelTransitions() {
        BDD composed = factory.zero();

        for (String action : allActions) {
            BDD transForAction = factory.one();
            for (SymbolicComponent c : components) {
                if (c.getActions().contains(action)) {
                    transForAction.andWith(c.encodeTransitionsOn(action));
                } else {
                    transForAction.andWith(c.encodeStuttering());
                }
            }
            // Store per-action BDD
            transByAction.put(action, transForAction.id());
            composed.orWith(transForAction);
        }
        return composed;
    }

    /**
     * Print all transitions represented by the composed BDD.
     * Shows both component-level and global composed transitions,
     * including the tuple of local states for each global code.
     */
    public void printComposedTransitions(BDD composedBDD) {
        System.out.println("=== Symbolic Transitions (from → to) ===");

        List<byte[]> allAssignments = composedBDD.allsat();
        int transitionIndex = 0;

        int totalBitsPerState = 0;
        for (SymbolicComponent c : components)
            totalBitsPerState += c.stateVars.length;

        for (byte[] sat : allAssignments) {
            System.out.println("Transition #" + (++transitionIndex) + ":");

            long globalFrom = 0;
            long globalTo = 0;
            int bitOffset = 0;

            // --- Decode per-component transitions ---
            for (int c = 0; c < components.size(); c++) {
                SymbolicComponent comp = components.get(c);
                long from = 0;
                long to = 0;
                int bits = comp.stateVars.length;

                // Decode current-state bits
                for (int i = 0; i < bits; i++) {
                    byte val = sat[comp.stateVars[i]];
                    if (val == 1) from |= (1L << i);
                }

                // Decode next-state bits
                for (int i = 0; i < bits; i++) {
                    byte val = sat[comp.nextStateVars[i]];
                    if (val == 1) to |= (1L << i);
                }

                // Print per-component transition
                System.out.printf("  Component %d: %d → %d%n", c, from, to);

                // Build global state code (bit concatenation)
                globalFrom |= (from << bitOffset);
                globalTo   |= (to   << bitOffset);
                bitOffset  += bits;
            }

            // --- Decode tuples for readability ---
            List<Long> fromTuple = decodeGlobalState(globalFrom);
            List<Long> toTuple   = decodeGlobalState(globalTo);

            System.out.printf("  ==> Composed: (%d → %d)  %s → %s%n",
                    globalFrom, globalTo, fromTuple, toTuple);

            System.out.println("-----------------------------------");
        }

        System.out.println("Total transitions: " + transitionIndex);
    }

    /**
     * Decodes a global state number into its tuple of local component states.
     * It uses the bit widths of each component to extract their sub-state values.
     */
    private List<Long> decodeGlobalState(long global) {
        List<Long> tuple = new ArrayList<>();
        int bitOffset = 0;

        for (SymbolicComponent comp : components) {
            int bits = comp.stateVars.length;
            long mask = (1L << bits) - 1;
            long local = (global >> bitOffset) & mask;
            tuple.add(local);
            bitOffset += bits;
        }

        return tuple;
    }



    public BDDFactory getFactory() { return factory; }

    public List<SymbolicComponent> getComponents() {
        return components;
    }

    public Set<String> getAllActions() {
        Set<String>  allActions = new HashSet<>();
        for(SymbolicComponent c : components){
            allActions.addAll(c.getActions());
        }
        return allActions;
    }

    /**
     * Returns the array of state BDD variables for the composed plant
     * by concatenating the nextStateVars arrays of each component.
     */
    public int[] getStateVars() {
        int totalBits = 0;
        for (SymbolicComponent c : components) {
            totalBits += c.stateVars.length;
        }

        int[] composedVars = new int[totalBits];
        int offset = 0;

        for (SymbolicComponent c : components) {
            System.arraycopy(c.stateVars, 0, composedVars, offset, c.stateVars.length);
            offset += c.stateVars.length;
        }

        return composedVars;
    }

    /**
     * Returns the array of next-state BDD variables for the composed plant
     * by concatenating the nextStateVars arrays of each component.
     */
    public int[] getNextStateVars() {
        int totalBits = 0;
        for (SymbolicComponent c : components) {
            totalBits += c.nextStateVars.length;
        }

        int[] composedNextVars = new int[totalBits];
        int offset = 0;

        for (SymbolicComponent c : components) {
            System.arraycopy(c.nextStateVars, 0, composedNextVars, offset, c.nextStateVars.length);
            offset += c.nextStateVars.length;
        }

        return composedNextVars;
    }

    /**
     * TODO: change to real parametric initial state
     * Returns a BDD representing the initial states of the composed plant
     * where all current-state bits are 0.
     */
    public BDD encodeInitialStateAllZeros() {
        BDDFactory factory = this.factory;
        BDD bdd = factory.one();

        // Loop over each component
        for (SymbolicComponent comp : components) {
            for (int var : comp.stateVars) {
                BDD tmp = bdd.and(factory.nithVar(var)); // variable = 0
                bdd.free();
                bdd = tmp;
            }
        }
        return bdd;
    }

    /**
     * Returns a BDD representing the set of states that are destinations
     * of transitions labeled with the given action.
     * Uses transByAction BDDs and existentially quantifies next-state variables.
     */
    public BDD statesReachedByAction(String action) {
        BDD trans = transByAction.get(action);
        if (trans == null) {
            return factory.zero(); // no transitions for this action
        }

        // Build cube of current-state variables to eliminate them
        BDD currentCube = factory.one();
        for (SymbolicComponent comp : components) {
            for (int var : comp.stateVars) {
                BDD tmp = currentCube.and(factory.ithVar(var));
                currentCube.free();
                currentCube = tmp;
            }
        }

        // Existentially quantify current-state vars -> keep next-state vars
        BDD nextStatesBDD = trans.exist(currentCube);
        currentCube.free();

        // Rename next-state variables to current ones (for interpretation)
        BDDPairing pair = factory.makePair();
        for (SymbolicComponent comp : components) {
            int[] current = comp.stateVars;
            int[] next = comp.nextStateVars;
            for (int i = 0; i < current.length; i++) {
                pair.set(next[i], current[i]);
            }
        }

        BDD result = nextStatesBDD.replace(pair);
//        pair.free();
        nextStatesBDD.free();

        return result; // BDD over current-state vars only
    }

    /**
     * Returns a BDD representing the initial states of the composed plant
     * where all current-state bits are 0.
     */
    public BDD encodeInitialState(List<Long> initialStatesOfLTSs) {

        BDDFactory factory = this.factory;
        BDD bdd = factory.one();

        // Loop over each component
        int compNum=0;
        for (SymbolicComponent comp : components) {
            BDD initialStateInBDD = comp.encodeStateAsBDD(initialStatesOfLTSs.get(compNum));
            compNum++;
            bdd.andWith(initialStateInBDD);
        }
        return bdd;

    }

    public List<BDD> getJi_sys() {
        return Ji_sys;
    }


    // =======================
    // Inner class: SymbolicComponent
    // =======================
    public static class SymbolicComponent {
        private final LTS<Long, String> lts;
        private final BDDFactory factory;
        private final int[] stateVars;
        private final int[] nextStateVars;
        public final Map<Long, BDD> stateEncodings = new HashMap<>();
        private BDD markedStatesBDD;

        public SymbolicComponent(LTS<Long, String> lts, BDDFactory factory, int varOffset, int bitWidth) {
            this.lts = lts;
            this.factory = factory;

            this.stateVars = new int[bitWidth];
            this.nextStateVars = new int[bitWidth];

            this.markedStatesBDD = factory.zero();

            for (int i = 0; i < bitWidth; i++) {
                this.stateVars[i] = varOffset + i;
                this.nextStateVars[i] = varOffset + i + bitWidth;
            }
            encodeStates();
            if(lts instanceof MarkedLTS){ // TODO: separar entre assumptions y guarantees
                for(Long markedState : ((MarkedLTS<Long, String>) lts).getMarkedStates()){
                    BDD markedStateBDD = stateEncodings.get(markedState).id();
                    markedStatesBDD.orWith(markedStateBDD);
                }
            }else{
                markedStatesBDD = factory.one();
            }
        }

        private void encodeStates() {
            for (Long s : lts.getStates()) {
                stateEncodings.put(s, encodeStateAsBDD(s));
            }
        }

        public BDD getMarkedStatesBDD() {
            return markedStatesBDD;
        }

        private BDD encodeStateAsBDD(Long stateId) {
            BDD b = factory.one();
            for (int i = 0; i < stateVars.length; i++) {
                boolean bit = ((stateId >> i) & 1) == 1;
                BDD lit = bit ? factory.ithVar(stateVars[i]) : factory.nithVar(stateVars[i]);
                BDD tmp = b.and(lit);
                b.free();
                lit.free();
                b = tmp;
            }
            return b;
        }

        private long decodeBDDToStateId(BDD stateBDD) {
            BDD assignment = stateBDD.satOne();
            long stateId = 0L;

            for (int i = 0; i < stateVars.length; i++) {
                int var = stateVars[i];
                // Returns 1 if variable is true in this satisfying assignment
                boolean bit = !assignment.restrict(factory.nithVar(var)).isZero();
                if (bit) {
                    stateId |= (1L << i);
                }
            }

            assignment.free();
            return stateId;
        }


        /** Encode only transitions labeled with a specific action */
        public BDD encodeTransitionsOn(String action) {
            BDD transitions = factory.zero();
            for (Long from : lts.getStates()) {
                for (Long to : lts.getTransitions(from).getImage(action)) {

                    System.out.println(from + " -> " + to);
                    BDD fromBDD = stateEncodings.get(from).id();

                    // Encode "to" in nextStateVars
                    BDD toBDD = factory.one();
                    for (int i = 0; i < nextStateVars.length; i++) {
                        boolean bit = ((to >> i) & 1) == 1;
                        BDD lit = bit ? factory.ithVar(nextStateVars[i]) : factory.nithVar(nextStateVars[i]);
                        BDD tmp = toBDD.and(lit);
                        toBDD.free();
                        lit.free();
                        toBDD = tmp;
                    }

                    BDD trans = fromBDD.and(toBDD);
                    transitions.orWith(trans);

                    fromBDD.free();
                    toBDD.free();
                }
            }
            return transitions;
        }

        /** Encode stuttering (from = to) */
        public BDD encodeStuttering() {
            BDD stutter = factory.one();
            for (int i = 0; i < stateVars.length; i++) {
                BDD a = factory.ithVar(stateVars[i]);
                BDD b = factory.ithVar(nextStateVars[i]);

                // Manual bi-implication
                BDD b1 = a.and(b);
                BDD b2 = a.not().and(b.not());
                BDD biimp = b1.or(b2);
                b1.free();
                b2.free();

                stutter.andWith(biimp);
            }
            return stutter;
        }

        public Set<String> getActions() { return lts.getActions(); }

        public int[] getStateVars() {  return stateVars; }
        public int[] getNextStateVars() {  return nextStateVars; }
        public LTS<Long, String>  getLTS() { return lts; }
    }
}
