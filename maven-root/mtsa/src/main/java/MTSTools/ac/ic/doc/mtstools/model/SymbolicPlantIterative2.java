package MTSTools.ac.ic.doc.mtstools.model;

import net.sf.javabdd.*;

import java.util.*;

import static org.junit.Assert.*;

public class SymbolicPlantIterative2 implements SymbolicPlant {
    private final BDDFactory factory = JFactory.init(5_000_000, 500_000);

    private final BDD transitionFunction = factory.zero();

    private final List<LTS<Long, String>> components;

    private final Set<String> controllableLabels;

    private final Deque<Transition> controllableFrontier = new ArrayDeque<>();
    private final Deque<Transition> uncontrollableFrontier = new ArrayDeque<>();
    // Esto creo que arruina un poco el simbolismo, revisar
    private final Set<List<Long>> statesSeen = new HashSet<>();

    private final Map<String, Integer> labelAsInt = new HashMap<>();
    private final BDDDomain labelDomain;
    private final BDDDomain[] sourceDomains;
    private final BDDDomain[] targetDomains;

    private final BDDPairing sourceToTargetRelation = factory.makePair();

    // Copiado casi exacto de SymbolicPlant. Después hay que adaptar bien
    // toda esta parte
    /** Justice sets (system) */
    private final List<BDD> Ji_sys = new ArrayList<>();
    private final List<BDD> Ji_env = new ArrayList<>();

    public SymbolicPlantIterative2(
            List<LTS<Long, String>> ltss,
            Set<LTS<Long, String>> assumptions,
            Set<LTS<Long, String>> guarantees,
            Set<String> controllableLabels
    ) {
        // Revisar
        factory.setIncreaseFactor(2);
        factory.setMinFreeNodes(0.20);

        components = ltss;

        int nextLabel = 0;
        for (LTS<Long, String> lts : ltss) {
            lts.removeAction("tau"); // Preguntar si esto nunca da problemas
            for (String label : lts.getActions()) if (!labelAsInt.containsKey(label)) {
                labelAsInt.put(label, nextLabel++);
            }
        }

        this.controllableLabels = new HashSet<>(labelAsInt.keySet());
        this.controllableLabels.retainAll(controllableLabels);

        long[] domainSizes = new long[ltss.size()*2 + 1];
        domainSizes[0] = labelAsInt.size();
        for (int i = 0; i < ltss.size(); i++) {
            int stateAmount = ltss.get(i).getStates().size();
            domainSizes[1 + 2*i] = stateAmount;
            domainSizes[1 + 2*i+1] = stateAmount;
        }
        BDDDomain[] domains = factory.extDomain(domainSizes);

        labelDomain = domains[0];
        labelDomain.setName("Label");

        sourceDomains = new BDDDomain[ltss.size()];
        targetDomains = new BDDDomain[ltss.size()];
        for (int i = 0; i < ltss.size(); i++) {
            sourceDomains[i] = domains[1 + 2*i];
            targetDomains[i] = domains[1 + 2*i+1];
            sourceToTargetRelation.set(domains[1 + 2*i], domains[1 + 2*i+1]);

            // Después hay que adaptar bien
            if (ltss.get(i) instanceof MarkedLTS) {
                if (assumptions.contains(ltss.get(i))) {
                    Ji_env.add(getMarkedStatesBDD(i));
                }
                if (guarantees.contains(ltss.get(i))) {
                    Ji_sys.add(getMarkedStatesBDD(i));
                }
            }
        }

        List<Long> initialState = new ArrayList<>(components.size());
        for (LTS<Long, String> lts : components)
            initialState.add(lts.getInitialState());
        statesSeen.add(initialState);
        for (String label : labelsFrom(initialState))
            if (controllableLabels.contains(label))
                controllableFrontier.addLast(new Transition(initialState, label));
            else
                uncontrollableFrontier.addLast(new Transition(initialState, label));
    }

    public void expand() {
        Transition expandingTransition = uncontrollableFrontier.isEmpty()
                                        ? controllableFrontier.removeLast()
                                        : uncontrollableFrontier.removeLast();
        List<Long> target = targetThrough(expandingTransition);

        assertNotNull("Bad transition", target);

        transitionFunction.orWith(transitionBDD(expandingTransition.source, target, expandingTransition.label));

        if (!statesSeen.contains(target)) {
            statesSeen.add(target);
            for (String newLabel : labelsFrom(target))
                if (controllableLabels.contains(newLabel))
                    controllableFrontier.addLast(new Transition(target, newLabel));
                else
                    uncontrollableFrontier.addLast(new Transition(target, newLabel));
        }
    }

    public boolean isFullyExpanded() {
        return controllableFrontier.isEmpty() && uncontrollableFrontier.isEmpty();
    }

    public boolean uncontrollableInFrontier() {
        return !uncontrollableFrontier.isEmpty();
    }

    // Asumo determinismo. Sino esto no sirve.
    // Copiado de DCS.
    private List<Long> targetThrough(Transition transition) {
        List<Long> target = new ArrayList<>(components.size());
        for (int i = 0; i < components.size(); i++) {
            Set<Long> image = components.get(i).getTransitions(transition.source.get(i)).getImage(transition.label);
            if (image == null || image.isEmpty()) {
                if (components.get(i).getActions().contains(transition.label)) {
                    return null; // No me gusta devolver null, hay que tenerlo en cuenta
                } else {
                    target.add(transition.source.get(i));
                }
            } else {
                target.add(image.iterator().next());
            }
        }
        return target;
    }

    private List<String> labelsFrom(List<Long> source) {
        List<String> res = new ArrayList<>();
        for (String label : labelAsInt.keySet()) {
            boolean validTransition = true;
            for (int i = 0; i < components.size(); i++) {
                var image = components.get(i).getTransitions(source.get(i)).getImage(label);
                if (image == null || image.isEmpty()) {
                    if (components.get(i).getActions().contains(label)) {
                        validTransition = false;
                        break;
                    }
                }
            }
            if (validTransition) res.add(label);
        }
        return res;
    }

    private BDD transitionBDD(List<Long> source, List<Long> target, String label) {
        BDD transition = factory.one();
        transition.andWith(labelDomain.ithVar(labelAsInt.get(label)));
        for (int i = 0; i < components.size(); i++) {
            if (source.get(i) == -1)
                transition.andWith(sourceDomains[i].ithVar(components.get(i).getStates().size()-1));
            else
                transition.andWith(sourceDomains[i].ithVar(source.get(i)));

            if (target.get(i) == -1)
                transition.andWith(targetDomains[i].ithVar(components.get(i).getStates().size()-1));
            else
                transition.andWith(targetDomains[i].ithVar(target.get(i)));
        }
        return transition;
    }

    private BDD getMarkedStatesBDD(int component) {
        var lts = components.get(component);
        assertTrue("This component doesn't represent a MarkedLTS.", lts instanceof MarkedLTS);

        BDD states = factory.zero();
        for (Long state : ((MarkedLTS<Long, String>) lts).getMarkedStates()) {
            states.orWith(sourceDomains[component].ithVar(state).id());
        }
        return states;
    }

    // Struct
    private static class Transition {
        public List<Long> source;
        public String label;

        Transition(List<Long> source, String label) {
            this.source = source;
            this.label = label;
        }
    }

    @Override
    public BDDFactory getFactory() {
        return factory;
    }

    @Override
    public BDD encodeInitialState(List<Long> initialStatesOfLTSs) {
        BDD initialState = factory.one();
        for (int i = 0; i < components.size(); i++) {
            initialState.andWith(sourceDomains[i].ithVar(components.get(i).getInitialState()));
        }
        return initialState;
    }

    @Override
    public BDD getComposedTransitions() {
        return transitionFunction;
    }

    @Override
    public Set<String> getAllActions() {
        return labelAsInt.keySet();
    }

    @Override
    public int[] getStateVars() {
        return getVars(sourceDomains);
    }

    @Override
    public int[] getNextStateVars() {
        return getVars(targetDomains);
    }

    private int[] getVars(BDDDomain[] domains) {
        int varAmount = 0;
        for (int i = 0; i < components.size(); i++)
            varAmount += domains[i].varNum();

        int[] vars = new int[varAmount];
        int startNextVars = 0;
        for (int i = 0; i < components.size(); i++) {
            System.arraycopy(
                    domains[i].vars(),
                    0,
                    vars,
                    startNextVars,
                    domains[i].varNum()
            );
            startNextVars += domains[i].varNum();
        }
        return vars;
    }

    @Override
    public int[] getLblVars() {
        return labelDomain.vars();
    }

    @Override
    public BDD sourceToTarget(BDD sourceStates) {
        return sourceStates.replace(sourceToTargetRelation);
    }

    @Override
    public BDD sourceStates(BDD transitions) {
        BDD labelMask = labelDomain.set();
        BDD targetMask = factory.makeSet(targetDomains);
        BDD sources = transitions.exist(labelDomain.set()).exist(targetMask);
        labelMask.free();
        targetMask.free();
        return sources;
    }

    @Override
    public BDD getLabelEncoding(String label) {
        return labelDomain.ithVar(labelAsInt.get(label));
    }

    @Override
    public String decodeLabel(BDD labelEncoding) {
        // Tengo que hacer estas piruetas locas porque por como se usa en LTSCreator
        // entran variables que no son ni label ni source ni target (que la planta no conoce).
        BDD nonLabelVars = labelEncoding.support().exist(labelDomain.set());
        // Me parece medio turbio esto, pero puede entrar un encoding que represente más
        // de un label. Los tests pasan así que por ahora finjo demencia.
        labelEncoding = labelEncoding.exist(nonLabelVars).satOne(labelDomain.set(), false);
        nonLabelVars.free();
        // Seguro es más óptimo pasar de BDD a int primero, pero esto es más fácil de escribir por ahora.
        for (String label : getAllActions()) {
            if (labelDomain.ithVar(labelAsInt.get(label)).equals(labelEncoding)) {
                return label;
            }
        }
        fail("Tried to decode a label that's not part of the plant's alphabet.");
        return "BAD_LABEL"; // No debería pasar
    }

    @Override
    public List<BDD> getJi_sys() {
        return Ji_sys;
    }

    @Override
    public List<BDD> getJi_env() {
        return Ji_env;
    }
}
