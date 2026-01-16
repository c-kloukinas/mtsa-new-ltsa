package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import net.sf.javabdd.*;
import java.util.*;
import static org.junit.Assert.*;
import static MTSTools.ac.ic.doc.mtstools.utils.Valen.*;

public class SymbolicPlantIterative {
    // Ver bien que valores deberian ir aca
    private final BDDFactory factory = JFactory.init(1_000_000, 100_000);

    private final Map<String, BDD> labelEncoding = new HashMap<>();

    private final List<Component> components = new ArrayList<>();

    private final BDD transition;
    private final BDD statesExpanded;
    private final BDD statesToExpand;

    // Copiado casi exacto de SymbolicPlant. Despues hay que adaptar bien
    // toda esta parte
    /** Justice sets (system) */
    private final List<BDD> Ji_sys = new ArrayList<>();
    private final List<BDD> Ji_env = new ArrayList<>();

    public SymbolicPlantIterative(
            List<LTS<Long, String>> ltss,
            Set<LTS<Long, String>> assumptions,
            Set<LTS<Long, String>> guarantees
    ) {
        Set<String> alphabet = new HashSet<>();
        int composedStateSize = 0;
        for (LTS<Long, String> lts : ltss) {
            lts.removeAction("tau"); // Preguntar si esto nunca da problemas
            alphabet.addAll(lts.getActions());
            composedStateSize += log2(lts.getStates().size());
        }
        int labelSize = log2(alphabet.size());
        factory.setVarNum(labelSize + composedStateSize*2);

        long nextLabel = 0;
        for (String label : alphabet) {
            labelEncoding.put(label, encodedLabel(nextLabel++, labelSize));
        }

        int stateVariableOffset = labelSize;
        for (LTS<Long, String> lts : ltss) {
            Component c = new Component(lts, stateVariableOffset, labelEncoding, factory);
            components.add(c);
            stateVariableOffset += 2*log2(lts.getStates().size());

            // Despues hay que adaptar bien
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
    
    // Despues hay que ver como enchufar heuristicas en este proceso
    public void expand() {
        assertFalse("No states left to expand.", statesToExpand.isZero());
        BDD expandingState = statesToExpand.satOne();
        statesExpanded.orWith(expandingState.id());
        statesToExpand.andWith(expandingState.not());

        BDD outgoing = factory.one();
        for (Component c : components) {
            // Esto deberia funcionar sin tener cuidado con los labels porque la formula es una
            // conjuncion de disyunciones pero en cada or si o si hay un label y, como solo
            // se puede satisfacer un label a la vez, la formula solo es satisfacible si
            // se elije una transicion para cada componente con el mismo label en todas.
            // (hacer dibujito para entender)
            outgoing.andWith(c.outgoing(expandingState));
        }
        // source + label(s) y target(s)
        transition.orWith(expandingState.and(outgoing));

        // Ver como hacer con allsat
        while (!outgoing.isZero()) {
            BDD labelAndTarget = outgoing.satOne();
            BDD asSource = flipSourceTarget(labelAndTarget);
            outgoing.andWith(labelAndTarget.not());
            if (statesExpanded.constrain(asSource).isZero()) {
                statesToExpand.orWith(asSource);
            }
        }
    }

    public boolean isFullyExpanded() {
        return statesToExpand.isZero();
    }

    public BDD initialState() {
        BDD bdd = factory.one();
        for (Component c : components) {
            bdd.andWith(c.initialState().id());
        }
        return bdd;
    }

    // Los estados (expandidos) que llegan en un paso a states, con sus respectivos labels
    public BDD incoming(BDD states) {
        BDD asTargets = flipSourcesTargets(states);
        return transition.constrain(asTargets);
    }

    // Los estados (expandidos) que llegan en un paso a states
    public BDD predecessors(BDD states) {
        BDD incomingTransitions = incoming(states);
        BDD pre = factory.zero();
        for (String label : getAllActions()) {
            pre.orWith(incomingTransitions.constrain(labelEncoding.get(label)));
        }
        return pre;
    }

    // Solo porque lo usa RealizabilityChecker
    public Set<String> getAllActions() {
        return labelEncoding.keySet();
    }

    // Solo porque lo usa TransitionSystemDispatcher
    public BDD getTransition() {
        return transition;
    }

    // Revisar
    public BDD getStates() {
        return statesExpanded.or(statesToExpand);
    }

    // Horrible
    public BDD getLabelEncoding(String label) {
        return labelEncoding.get(label);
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

    // Mergear con el encoded de Compontent.
    // Idealmente querria un encodeNumber mas general por fuera de estas clases.
    private BDD encodedLabel(Long label, Integer size) {
        BDD bdd = factory.one();
        for (int i = 0; i < size; i++) {
            if (((label >> i) & 1) == 1) {
                bdd.andWith(factory.ithVar(i));
            } else {
                bdd.andWith(factory.nithVar(i));
            }
        }
        return bdd;
    }

    // Puede venir con bits de label, no deberia importar pero estar atento a bugs.
    private BDD flipSourceTarget(BDD state) {
        BDD flipped = factory.one();
        for (Component c : components) {
            flipped.andWith(c.flipSourceTarget(state));
        }
        return flipped;
    }

    // REVISAR .replace() con BDDPairing
    public BDD flipSourcesTargets(BDD states) {
        BDD flipped = factory.zero();
        BDD S = states.id();
        while (!S.isZero()) {
            BDD state = S.satOne(); // REVISAR
            S.andWith(state.not());
            flipped.orWith(flipSourceTarget(state));
        }
        return flipped;
    }

    private static class Component {
        private final LTS<Long, String> lts; // Borrable capaz
        private final BDDFactory factory;

        private final Map<Long, BDD> sourceStateEncoding = new HashMap<>();
        private final Map<Long, BDD> targetStateEncoding = new HashMap<>();
        private final BDD sourceTargetRelation;

        private BDD transition; // el unico motivo por el que esto no es final es porque quiero
                                // hacer transition = factory.zero() en buildTransitionBDD

        public Component(
                LTS<Long, String> lts,
                Integer stateVariableOffset,
                Map<String, BDD> labelEncoding,
                BDDFactory factory
        ) {
            this.lts = lts;
            this.factory = factory;

            sourceTargetRelation = factory.zero();
            Integer stateSize = log2(lts.getStates().size());
            for (Long state : lts.getStates()) {
                BDD asSource = encoded(state, stateSize, stateVariableOffset);
                BDD asTarget = encoded(state, stateSize, stateVariableOffset+stateSize);
                sourceStateEncoding.put(state, asSource);
                targetStateEncoding.put(state, asTarget);
                sourceTargetRelation.orWith(asSource.and(asTarget));
            }

            buildTransitionBDD(labelEncoding);
        }

        public BDD initialState() {
            return sourceStateEncoding.get(lts.getInitialState());
        }

        // state en realidad va a tener bits de mas porque es un estado de la planta.
        // Creo que eso no deberia importar porque transition no deberia decir nada
        // de esos bits, pero estar atento a bugs por aca.
        // Se devuelven con sus respectivos labels (revisar).
        public BDD outgoing(BDD state) {
            return transition.constrain(state);
        }

        // "Renombre" que hace falta porque cuando queremos sacar los sucesores
        // de un estado conseguimos las versiones target pero queremos las source.
        // Aca seguramente vengan bits de label y de otras componentes, no deberian importar.
        // REVISAR: .replace() con BDDPairing
        public BDD flipSourceTarget(BDD state) {
            return sourceTargetRelation.constrain(state);
        }

        // Solo porque lo usa RealizabilityChecker
        public Set<String> getActions() {
            return lts.getActions();
        }

        // Despues hay que adaptar bien
        public BDD getMarkedStatesBDD() {
            assertTrue("This component doesn't represent a MarkedLTS.", lts instanceof MarkedLTS);

            BDD states = factory.zero();
            for (Long state : ((MarkedLTS<Long, String>) lts).getMarkedStates()) {
                states.orWith(sourceStateEncoding.get(state).id());
            }
            return states;
        }

        // Hecho asi nomas, despues hay que ver bien el tema del orden
        private BDD encoded(Long state, Integer size, Integer offset) {
            BDD bdd = factory.one();
            for (int i = 0; i < size; i++) {
                if (((state >> i) & 1) == 1) {
                    bdd.andWith(factory.ithVar(i + offset));
                } else {
                    bdd.andWith(factory.nithVar(i + offset));
                }
            }
            return bdd;
        }

        private void buildTransitionBDD(Map<String, BDD> labelEncoding) {
            transition = factory.zero();

            Set<String> ownLabels = lts.getActions();
            for (Long source : lts.getStates()) {
                BDD sourceBDD = sourceStateEncoding.get(source);

                BinaryRelation<String, Long> outgoing = lts.getTransitions(source);
                for (String label : labelEncoding.keySet()) {
                    if (ownLabels.contains(label)) {
                        Set<Long> image = outgoing.getImage(label);
                        if (image != null) { // La interfaz no tiene contains
                            for (Long target : image) {
                                BDD labelBDD = labelEncoding.get(label);
                                BDD targetBDD = targetStateEncoding.get(target);
                                transition.orWith(labelBDD.and(sourceBDD).and(targetBDD));
                            }
                        }
                    } else {
                        BDD labelBDD = labelEncoding.get(label);
                        BDD targetBDD = targetStateEncoding.get(source);
                        transition.orWith(labelBDD.and(sourceBDD).and(targetBDD));
                    }
                }
            }
        }
    }
}

// Idea: En vez de codificar los labels usar diccionarios para cada uno
// Motivo para no hacer eso: El algoritmo aprovecha que los labels estan
// codificados y cuando pido los sucesores de un estado solo da en los
// que coincide el label (que es lo que tiene que dar).