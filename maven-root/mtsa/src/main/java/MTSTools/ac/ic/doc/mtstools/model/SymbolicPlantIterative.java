package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import net.sf.javabdd.*;
import java.util.*;
import static org.junit.Assert.*;

public class SymbolicPlantIterative implements SymbolicPlant {
    // TODO: Ver bien que valores deberían ir acá
    private final BDDFactory factory = JFactory.init(5_000_000, 500_000);

    private final Map<String, Integer> labelAsInt = new HashMap<>();
    private final BDDDomain labelDomain;

    private final List<Component> components = new ArrayList<>();

    // "Máscaras". Tengo que usar esto porque no funciona overlapDomain
    private final BDD sourceVarSet = factory.one();
    private final BDD targetVarSet = factory.one();

    private final BDDPairing sourceToTargetRelation = factory.makePair();
    private final BDDPairing targetToSourceRelation = factory.makePair();

    private final BDD transition;
    private final BDD statesExpanded;
    private final BDD statesToExpand;

    private long timeExpanding = 0;
    private long timeGettingTransition = 0;
    private long timeAddingTransition = 0;

    // Copiado casi exacto de SymbolicPlant. Después hay que adaptar bien
    // toda esta parte
    /** Justice sets (system) */
    private final List<BDD> Ji_sys = new ArrayList<>();
    private final List<BDD> Ji_env = new ArrayList<>();

    public SymbolicPlantIterative(
            List<LTS<Long, String>> ltss,
            Set<LTS<Long, String>> assumptions,
            Set<LTS<Long, String>> guarantees
    ) {
        // Revisar
        factory.setIncreaseFactor(2);
        factory.setMinFreeNodes(0.20);

        int nextLabel = 0;
        for (LTS<Long, String> lts : ltss) {
            lts.removeAction("tau"); // Preguntar si esto nunca da problemas
            for (String label : lts.getActions()) if (!labelAsInt.containsKey(label)) {
                labelAsInt.put(label, nextLabel++);
            }
        }

        long[] domainSizes = new long[ltss.size()*2 + 1];
        domainSizes[0] = labelAsInt.size();
        for (int i = 0; i < ltss.size(); i++) {
            int stateAmount = ltss.get(i).getStates().size();
            domainSizes[1 + i] = stateAmount;
            domainSizes[1 + i + ltss.size()] = stateAmount;
        }
        // Se supone que la biblioteca los intercala si los hacemos asi
        BDDDomain[] domains = factory.extDomain(domainSizes);
        labelDomain = domains[0];
        labelDomain.setName("Label");

        for (int i = 0; i < ltss.size(); i++) {
            var lts = ltss.get(i);

            BDDDomain sourceDomain = domains[1 + i];
            sourceDomain.setName("Source " + i);
            sourceVarSet.andWith(sourceDomain.set());

            BDDDomain targetDomain = domains[1 + i + ltss.size()];
            targetDomain.setName("Target " + i);
            targetVarSet.andWith(targetDomain.set());

            sourceToTargetRelation.set(sourceDomain, targetDomain);
            targetToSourceRelation.set(targetDomain, sourceDomain);

            Component c = new Component(lts, labelDomain, sourceDomain, targetDomain, labelAsInt, factory);
            components.add(c);

            // Después hay que adaptar bien
            if (lts instanceof MarkedLTS) {
                if (assumptions.contains(lts)) {
                    Ji_env.add(c.getMarkedStatesBDD());
                }
                if (guarantees.contains(lts)) {
                    Ji_sys.add(c.getMarkedStatesBDD());
                }
            }
        }

        transition = factory.zero();
        statesExpanded = factory.zero();
        statesToExpand = initialState();
    }
    
    // Después hay que ver como enchufar heurísticas en este proceso
    public void expand() {
        assertFalse("No states left to expand.", statesToExpand.isZero());
        long expansionStart = System.nanoTime();

        BDD expandingState = statesToExpand.satOne(sourceVarSet, true);
        statesExpanded.orWith(expandingState.id());
        statesToExpand.andWith(expandingState.not());

        long gettingStart = System.nanoTime();
        BDD outgoing = factory.one();
        for (Component c : components) {
            // Esto debería funcionar sin tener cuidado con los labels porque la fórmula es una
            // conjunción de disyunciones, pero en cada or si o si hay un label y, como solo
            // se puede satisfacer un label a la vez, la fórmula solo es satisfacible si
            // se elige una transición para cada componente con el mismo label en todas.
            // (hacer dibujito para entender)
            outgoing.andWith(c.outgoing(expandingState));
        }
        timeGettingTransition += System.nanoTime() - gettingStart;

        long addingStart = System.nanoTime();
        // source + label(s) y target(s)
        transition.orWith(outgoing.and(expandingState));
        timeAddingTransition += System.nanoTime() - addingStart;

        BDD outgoingStates = outgoing.exist(labelDomain.set()).replace(targetToSourceRelation);
        BDD newStates = outgoingStates.and(statesExpanded.not());
        statesToExpand.orWith(newStates);

        expandingState.free();
        outgoing.free();
        outgoingStates.free();
        timeExpanding += System.nanoTime() - expansionStart;
    }

    public void printExpandingStats() {
        System.out.println("Seconds expanding: " + ((double)(timeExpanding)/1e9));
        System.out.println("Seconds getting transition: " + ((double)(timeGettingTransition)/1e9));
        System.out.println("Seconds adding transition: " + ((double)(timeAddingTransition)/1e9));
        System.out.println("Percentage of sum: " + (double)(timeGettingTransition+timeAddingTransition)/(double)timeExpanding);
        System.out.println("Percentage of adding: " + (double)(timeAddingTransition)/(double)(timeExpanding));
    }

    public boolean isFullyExpanded() {
        return statesToExpand.isZero();
    }

    public BDD initialState() {
        BDD bdd = factory.one();
        for (Component c : components) {
            bdd.andWith(c.initialState());
        }
        return bdd;
    }

    public BDD sourceToTarget(BDD sourceStates) {
        return sourceStates.replace(sourceToTargetRelation);
    }

    public BDD sourceStates(BDD transitions) {
        return transitions.exist(targetVarSet).exist(labelDomain.set());
    }

    // Solo porque lo usa RealizabilityChecker
    public Set<String> getAllActions() {
        return labelAsInt.keySet();
    }

    // Solo porque lo usa TransitionSystemDispatcher
    public BDD getComposedTransitions() {
        return transition;
    }

    public BDD getLabelEncoding(String label) {
        return labelDomain.ithVar(labelAsInt.get(label));
    }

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

    public BDDFactory getFactory() {
        return factory;
    }

    public List<BDD> getJi_sys() {
        return Ji_sys;
    }

    public List<BDD> getJi_env() {
        return Ji_env;
    }

    /** TODO: estos métodos fueron agregados porque están en la interfaz
     *  getComponents() va a volar y chequear que hacemos uno por uno **/

    // Creo que todas las get*Vars deberían volar y esa info debería quedar encerrada en la planta.
    public int[] getNextStateVars() {
        ArrayList<Integer> varList = new ArrayList<>();
        for (int i = 0; i < factory.varNum(); i++) {
            if (targetVarSet.and(factory.nithVar(i)).isZero()) {
                varList.add(i);
            }
        }

        int[] vars = new int[varList.size()];
        for (int i = 0; i < varList.size(); i++) vars[i] = varList.get(i);
        return vars;
    }

    public int[] getStateVars() {
        ArrayList<Integer> varList = new ArrayList<>();
        for (int i = 0; i < factory.varNum(); i++) {
            if (sourceVarSet.and(factory.nithVar(i)).isZero()) {
                varList.add(i);
            }
        }

        int[] vars = new int[varList.size()];
        for (int i = 0; i < varList.size(); i++) vars[i] = varList.get(i);
        return vars;
    }

    public int[] getLblVars() {
        return labelDomain.vars();
    }

    public BDD encodeInitialState(List<Long> initialStatesOfLTSs) {
        return initialState();
    }

    // Solo para testear
    public BDD superCompose() {
        BDD T = factory.one();
        for (Component c : components) T.andWith(c.getTransition().id());
        return T;
    }
    public BDD getSourceVarSet() {
        return sourceVarSet;
    }

    private static class Component {

        private final LTS<Long, String> lts; // Borrable capaz
        private final BDDFactory factory;

        private final BDDDomain labelDomain;
        private final BDDDomain sourceDomain;
        private final BDDDomain targetDomain;

        private BDD transition; // el único motivo por el que esto no es final es porque quiero
                                // hacer transition = factory.zero() en buildTransitionBDD y java
                                // no se da cuenta de que eso solo ocurre en el constructor

        public Component(
                LTS<Long, String> lts,
                BDDDomain labelDomain,
                BDDDomain sourceDomain,
                BDDDomain targetDomain,
                Map<String, Integer> labelAsInt,
                BDDFactory factory
        ) {
            this.lts = lts;
            this.factory = factory;
            this.labelDomain = labelDomain;
            this.sourceDomain = sourceDomain;
            this.targetDomain = targetDomain;
            buildTransitionBDD(labelAsInt);
        }

        public BDD initialState() {
            return sourceDomain.ithVar(lts.getInitialState());
        }

        // En realidad state va a tener bits de más porque es un estado de la planta.
        // Creo que eso no debería importar porque transition no debería decir nada
        // de esos bits, pero estar atento a bugs por aca.
        // Se devuelven con sus respectivos labels (revisar).
        public BDD outgoing(BDD state) {
            return transition.constrain(state);
//            return transition.and(state);
        }

        // Después hay que adaptar bien
        public BDD getMarkedStatesBDD() {
            assertTrue("This component doesn't represent a MarkedLTS.", lts instanceof MarkedLTS);

            BDD states = factory.zero();
            for (Long state : ((MarkedLTS<Long, String>) lts).getMarkedStates()) {
                states.orWith(sourceDomain.ithVar(state).id());
            }
            return states;
        }

        // Solo para testear
        public BDD getTransition() {
            return transition;
        }

        private void buildTransitionBDD(Map<String, Integer> labelAsInt) {
            transition = factory.zero();
            assert(transition != null); // Al pedo pero sino IntelliJ me pone warnings y me molestan

            Set<String> ownLabels = lts.getActions();
            for (Long source : lts.getStates()) if (source != -1) {

                BDD sourceBDD = sourceDomain.ithVar(source);

                BinaryRelation<String, Long> outgoing = lts.getTransitions(source);
                for (String label : labelAsInt.keySet()) {
                    if (ownLabels.contains(label)) {
                        Set<Long> image = outgoing.getImage(label);
                        if (image != null) { // La interfaz no tiene contains
                            for (Long target : image) {
                                if (target == -1) target = (long) lts.getStates().size()-1; // Estado error

                                BDD labelBDD = labelDomain.ithVar(labelAsInt.get(label));
                                BDD targetBDD = targetDomain.ithVar(target);
                                transition.orWith(labelBDD.and(sourceBDD).and(targetBDD));

                                labelBDD.free();
                                targetBDD.free();
                            }
                        }
                    } else {
                        BDD labelBDD = labelDomain.ithVar(labelAsInt.get(label));
                        BDD targetBDD = targetDomain.ithVar(source);
                        transition.orWith(labelBDD.and(sourceBDD).and(targetBDD));

                        labelBDD.free();
                        targetBDD.free();
                    }
                }
                sourceBDD.free();
            }
        }
    }
}

// Idea: En vez de codificar los labels usar diccionarios para cada uno
// Motivo para no hacer eso: El algoritmo aprovecha que los labels están
// codificados y cuando pido los sucesores de un estado solo da en los
// que coincide el label (que es lo que tiene que dar).

// Creo que hay un bug en la biblioteca lol
//        int amount = factory.numberOfDomains();
//        BDDDomain a = factory.extDomain(4);
//        amount = factory.numberOfDomains();
//        BDDDomain b = factory.extDomain(4);
//        amount = factory.numberOfDomains();
//        BDDDomain d = factory.overlapDomain(a, b);  // Excepción
//        amount = factory.numberOfDomains();
