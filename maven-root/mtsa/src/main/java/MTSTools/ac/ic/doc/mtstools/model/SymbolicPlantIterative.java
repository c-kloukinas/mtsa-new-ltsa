package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import net.sf.javabdd.*;
import java.util.*;
import static org.junit.Assert.*;

// Por que no puedo tener esto aca
//Integer log2(Long n) {
//    return Math.max(1, (int) Math.ceil(n) / Math.log(2)));;
//}

public class SymbolicPlantIterative {
    // Ver bien que valores deberian ir aca
    private final BDDFactory factory = JFactory.init(1_000_000, 100_000);

//    private final Map<String, BDD> labelEncoding = new HashMap<>();

    private final List<Component> components = new ArrayList<>();

    private final BDD transition;
    private final BDD statesExpanded;
    private final BDD statesToExpand;

    public SymbolicPlantIterative(List<LTS<Long, String>> ltss) {
        Set<String> alphabet = new HashSet<>();
        int composedStateSize = 0;
        for (LTS<Long, String> lts : ltss) {
            lts.removeAction("tau"); // Preguntar si esto nunca da problemas
            alphabet.addAll(lts.getActions());
            composedStateSize += Math.max(1, (int) Math.ceil(Math.log(lts.getStates().size()) / Math.log(2)));
        }
        int labelSize = Math.max(1, (int) Math.ceil(Math.log(alphabet.size()) / Math.log(2)));
        factory.setVarNum(labelSize + composedStateSize*2);

        Map<String, BDD> labelEncoding = new HashMap<>();
        long nextLabel = 0;
        for (String label : alphabet) {
            labelEncoding.put(label, encodedLabel(nextLabel++, labelSize));
        }

        int stateVariableOffset = labelSize;
        for (LTS<Long, String> lts : ltss) {
            components.add(new Component(lts, stateVariableOffset, labelEncoding, factory));
            stateVariableOffset += 2*Math.max(1, (int) Math.ceil(Math.log(lts.getStates().size()) / Math.log(2)));
        }

        transition = factory.zero();
        statesExpanded = factory.zero();

        BDD initialState = factory.one();
        for (Component c : components) {
            initialState.andWith(c.initialState().id());
        }
        statesToExpand = initialState;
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

    public boolean fullyExpanded() {
        return statesToExpand.isZero();
    }

    public BDD getTransition() {
        return transition;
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
            Integer stateSize = Math.max(1, (int) Math.ceil(Math.log(lts.getStates().size()) / Math.log(2)));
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
//            BDD asTargets = transition.constrain(state);
//            BDD asSources = factory.zero();
//            // Revisar como hacer esto con allsat que seguro esta mas optimizado
//            while (!asTargets.isZero()) {
//                BDD source = asTargets.satOne();
//                asTargets.andWith(source.not());
//                asSources.orWith(flipSourceTarget(source));
//            }
//            return asSources;
        }

        // "Renombre" que hace falta porque cuando queremos sacar los sucesores
        // de un estado conseguimos las versiones target pero queremos las source.
        // Aca seguramente vengan bits de label y de otras componentes, no deberian importar.
        public BDD flipSourceTarget(BDD state) {
            return sourceTargetRelation.constrain(state);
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