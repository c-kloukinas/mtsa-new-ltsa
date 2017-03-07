package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.model.Arena;
import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.gr.time.reachability.UpdatableStateBasedGame;
import MTSSynthesis.controller.gr.time.utils.StronglyConnectedComponentsFinder;
import MTSTools.ac.ic.doc.commons.relations.Pair;

import java.util.*;

/**
 * Created by ezecastellano on 11/2/16.
 */
public class UniversalControllerBuilder<S> {
    Game<HistoryNode<S>> res;
    Set<HistoryNode<S>> badStates;
    StronglyConnectedComponentsFinder<S> sccf;

    public UniversalControllerBuilder(){
        sccf = new StronglyConnectedComponentsFinder<>();
    }

    public Strategy<S, Integer> buildStrategy() {
        Map<S, Integer> currentMemory = new HashMap<>();
        Map<HistoryNode<S>, StrategyState<S,Integer>> strategyStates = new HashMap<>();
        System.out.println(res.getStates().size());
        if(res!=null) {
            for(HistoryNode<S> state : res.getStates()){
                Integer id;
                if(currentMemory.containsKey(state.getFirst())){
                    id = currentMemory.get(state.getFirst()) + 1;

                }else{
                    id = 1;
                }
                strategyStates.put(state,new StrategyState<S, Integer>(state.getFirst(),id));
                currentMemory.put(state.getFirst(),id);
            }
            Strategy<S,Integer> strategy = new Strategy<>();
            for(HistoryNode<S> state : res.getStates()){
                Set<StrategyState<S,Integer>> successors = new HashSet<>();
                //TODO: Fix controllability.
                for(HistoryNode<S> successor: res.getControllableSuccessors(state)){
                    if(!badStates.contains(successor) && !successor.equals(state)){
                         successors.add(strategyStates.get(successor));
                    }
                }
                for(HistoryNode<S> successor: res.getUncontrollableSuccessors(state)){
                    successors.add(strategyStates.get(successor));
                }
                strategy.addSuccessors(strategyStates.get(state),successors);
            }
            return strategy;
        }
        return null;
    }


    long idh = 0;
    List<HistoryNode> log;

    private class HistoryNode<S>{

        private List<S> history;
        private S node;

        public HistoryNode(S node, List<S> history){
            this.history = history;
            this.node = node;
            idh++;
            log.add(this);
        }

        public List<S> getSecond(){
            return this.history;
        }

        public S getFirst(){
            return this.node;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof HistoryNode) ) {
                return false;
            }

            HistoryNode<S> other = (HistoryNode<S>) obj;

            return this.node.equals(other.node) && this.history.equals(other.history);
        }

        @Override
        public int hashCode() {
            return (31 + node.hashCode()) * 31 + history.hashCode();
        }

        @Override
        public String toString() {
            return new StringBuilder().append("<").append(node.toString()).append(",").append(history.toString()).append(">").toString();
        }
    }


    public Game<HistoryNode<S>> unrollIntoDAG(ReachabilityGame<S> game) {
        idh = 0;
        log = new ArrayList<>();
        //ReachabilityGame <HistoryNode<S>> initialGame = getGameWithId(game);
        badStates = new HashSet<>();
        res = iterativeUnroll(game);

        System.out.println("Original: ");
        System.out.println(game.toString());

        System.out.println("Nodes created: " + idh);
        System.out.println("Nodes detail: " + log.toString());
        System.out.println("Result: ");
        System.out.println(res.toString());


//        res = recursiveUnroll(initialGame,game).getFirst();

//        for(HistoryNode<S> state : initialGame.getStates()){
//            if(game.getInitialStates().contains(state.getFirst())){
//                System.out.println("State: " + state);
//                System.out.println("Successors: " + initialGame.getSuccessors(state));
//                System.out.println("Predators: " + initialGame.getPredecessors(state));
//                for( HistoryNode<S> pred: initialGame.getPredecessors(state)){
//                    System.out.println("....Successor " + pred.toString() +" :" + initialGame.getSuccessors(state));
//                }
//                System.out.print(".................");
//            }
//        }

        //TODO: I think that the problem is not the condition. The problem is that finalStates is empty when it shouldn't be empty.
        //However, I really do not understand how these states are lately connected to an outsider if they're not a finalState.
        for(HistoryNode<S> state : res.getStates()){
            if(res.getControllableSuccessors(state).isEmpty() && res.getUncontrollableSuccessors(state).isEmpty() && !game.getGoal().getFinalStates().contains(state.getFirst())){
                badStates.add(state);
            }
        }
        System.out.println("Bad before: " + badStates.size());
        propagateBadState();
        System.out.println("Bad after: " + badStates.size());

        return res;
    }

    private void propagateBadState() {
        Queue<HistoryNode<S>> pending = new LinkedList<>();

        for(HistoryNode<S> badState: badStates){
            pending.addAll(res.getPredecessors(badState));
        }
        while(!pending.isEmpty()){
            HistoryNode<S> state =  pending.poll();
            boolean isBad = false;
            for(HistoryNode<S> successor : res.getUncontrollableSuccessors(state)){
                if(badStates.contains(successor)){
                    isBad = true;
                    break;
                }
            }
            if(!isBad && res.getUncontrollableSuccessors(state).isEmpty()){
                int badSuccessors = 0;
                for(HistoryNode<S> successor : res.getControllableSuccessors(state)){
                    if(!badStates.contains(successor)){
                        break;
                    }
                    badSuccessors++;
                }
                if(badSuccessors == res.getControllableSuccessors(state).size()){
                    isBad = true;
                }
            }
            if(isBad){
                badStates.add(state);
                pending.addAll(res.getPredecessors(state));
            }
        }
    }


    private class SCCLevel<S>{
        private Set<S> outStates;
        private Set<S> scc;
        private SCCParent<S> parent;
        private Map<S, Set<SCCLevel<S>>> successors;
        private Map<S,ElementSubSCC<S>> elements;
        private Integer id;


        public SCCLevel(Set<S> outStates, Set<S> scc,  SCCParent<S> parent){
            this.outStates = outStates;
            this.scc = scc;
            this.parent = parent;
            this.elements = new HashMap<>();
            this.parent.addSCCLevel(this);
            this.successors = new HashMap<S, Set<SCCLevel<S>>>();
        }

        public void addSuccessor(S node, SCCLevel<S> successor){
                if(!successors.containsKey(node)){
                    this.successors.put(node, new HashSet<SCCLevel<S>>());
                }
                this.successors.get(node).add(successor);
        }

        public void addElement(ElementSubSCC<S> elementSubSCC) {
            this.elements.put(elementSubSCC.getInitial(),elementSubSCC);
        }
    }


    private class ElementSubSCC<S>{
        private S initial;
        private boolean visited;
        private SCCLevel<S> level;
        private SCCParent<S> subElements;

        private ElementSubSCC(S initial, SCCLevel<S> level) {
            this.initial = initial;
            this.visited = false;
            this.level = level;
            this.level.addElement(this);
            this.subElements = null;
            subSCCNumber++;
        }

        public List<S> getHistory(){
            return this.level.parent.history;
        }

        public Set<HistoryNode<S>> getLevelSuccesors(S node, Game<S> original){
            Set<HistoryNode<S>> result =  new HashSet<>();
            if(this.level.successors.get(node) != null){
                for(SCCLevel<S> level: this.level.successors.get(node)){
                    for (S succ : original.getSuccessors(node)){
                        if (!this.level.scc.contains(succ)){
                            ElementSubSCC<S> succesorElement = level.elements.get(succ);
                            if(succesorElement != null){
                                Map<S, Set<HistoryNode<S>>> succesorCopies = succesorElement.getCopies();
                                if(succesorCopies.get(succ)!= null){
                                    if(succesorCopies.get(succ).size()==1){
                                        result.addAll(succesorElement.getCopies().get(succ));
                                    }else if(succesorCopies.get(succ).size()>1){
                                        result.add(mostSpecific(succ,succesorCopies,this.getHistory()));
                                    }
                                    else{
                                        System.out.println("I am bit lost");
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return result;
        }


        private HistoryNode<S> mostSpecific(S node, Map<S,Set<HistoryNode<S>>> copies, List<S> history){
            //TODO: Revisar este código... se tiene que poder hacer más prolijo el tema de ver cuál es el más específico.
            HistoryNode<S> result = null;
            int count = -1;
            if(copies.get(node)!= null){
                for(HistoryNode<S> copy: copies.get(node)){
                    if (count == -1 || copy.getSecond().size()<count){
                        result =copy;
                        count  = copy.getSecond().size() - history.size();
                    }else if ((copy.getSecond().size() - history.size()) == count){
                        if(copy.getSecond().contains(copy.getFirst())){
                            result = copy;
                        }
                    }
                }
            }
            return result;
        }

        public S getInitial() {
            return initial;
        }

        public void setSubElement(SCCParent<S> subElement){
            this.subElements = subElement;
        }

        public boolean isVisited() {
            return visited;
        }

        public void setVisited(){
            this.visited = true;
        }


        public SCCParent<S> getSubElements() {return subElements;
        }
        public Map<S,Set<HistoryNode<S>>> getCopies(){
            return level.parent.copies;
        }


        public Set<S> getOutStates() {
            return level.outStates;
        }

        public Set<S> getScc() {
            return level.scc;
        }

        @Override
        public String toString() {
            return new StringBuilder().append("In States: ").append(initial).append(", Out States: ").append(level.outStates).append(", SCC: ").append(level.scc.toString()).toString();
        }

    }

    private class SCCParent<S>{
        private Map<S,Set<HistoryNode<S>>> copies;
        private List<SCCLevel<S>> sccLevels;
        private List<S> history;
        private SCCParent(List<S> history){
            this.copies = new HashMap<S,Set<HistoryNode<S>>>();
            this.sccLevels = new ArrayList<SCCLevel<S>>();
            parentNumber++;
            this.history = history;
            System.out.println("Sub-games created " + parentNumber);
            System.out.println("Subscc created " + subSCCNumber);

        }

        public Map<S, Set<HistoryNode<S>>> getCopies() {
            return copies;
        }

        public void addSCCLevel(SCCLevel<S> sccLevel) {
            sccLevel.id = sccLevels.size();
            this.sccLevels.add(sccLevel);
        }

        public List<SCCLevel<S>> getSccLevels() {
            return sccLevels;
        }
    }

    Long parentNumber;
    Long subSCCNumber;

    public Game<HistoryNode<S>> iterativeUnroll(ReachabilityGame<S> original) {
        parentNumber = 0L;
        subSCCNumber = 0L;
        Stack<ElementSubSCC<S>> pending = new Stack<>();
        List<Set<S>> mainSCCS = sccf.getStronglyConnectedComponents(original);
        UpdatableStateBasedGame<HistoryNode<S>> finalResult =  new UpdatableStateBasedGame<HistoryNode<S>>();
        GameSCCView<S> subGame = new GameSCCView<S>(original);
        addToPending(original, pending, mainSCCS, new ArrayList<S>(), new HashSet<S>());

        while(!pending.isEmpty()){
            System.out.println("Stack size: " + pending.size());
            ElementSubSCC<S> element = pending.pop();
            if(element.isVisited()){
                Map<S,Set<HistoryNode<S>>> recursiveCopies = element.getSubElements().getCopies();
//                    //TODO: Ojo que estoy dejando de usar subgraphCopies, esto me afecta como venía laburando
//                    for(S node : element.getOutStates()){
//                        if(recursiveCopies.get(node) != null){
//                            for(HistoryNode<S>  successor: element.getLevelSuccesors(node,original)){
//                                 for(HistoryNode<S> copies: recursiveCopies.get(node)){
//                                    System.out.println(successor.toString());
//                                }
//                            }
//                        }
//                    }

                addRecursiveSubGraphToResult(original, finalResult, element.getCopies(), element.getScc(), element.getOutStates(), recursiveCopies, element);

            }else{
                element.setVisited();
                if (!isSimple(element)){
                   subGame.setup(element.getScc(), element.getInitial(), element.getOutStates());
                    List<Set<S>> sccs = sccf.getStronglyConnectedComponents(subGame);
                    if(sccs.size()!=subGame.getStates().size()){
                        pending.push(element);
                        List<S> history = new ArrayList<S>();
                        history.addAll(element.getHistory());
                        history.add(element.getInitial());
                        SCCParent<S> recursiveElement = addToPending(subGame, pending, sccs, history, subGame.getFinalStates());
                        element.setSubElement(recursiveElement);
                    }else{
                        //TODO: Podría pasarle el juego en vez de la SCC.
                        addTopologicalSortedToResult(original, finalResult, element.getCopies(), element.getScc(), element.getOutStates(), element.getInitial(), subGame, element.getHistory(), element);
                    }
                }else{
//                    System.out.println("Is simple");
                    addSimpleSCCtoResult(original, finalResult, element.getCopies(), element.getScc(), element.getHistory(), element.getInitial(), element);
                }
            }
        }
        return finalResult;
    }

    private SCCParent<S> addToPending(Arena<S> game, Stack<ElementSubSCC<S>> pending, List<Set<S>>  sccs, List<S> history, Set<S> finalStates) {
        SCCParent<S> parent = new SCCParent<S>(history);
        Map<S, Set<SCCLevel<S>>> predecessors = new HashMap<>();
        for(int i = sccs.size()-1; i>=0; i--){
            Set<S> scc = sccs.get(i);
            Pair<Set<S>,Set<S>> inOutNodes = findInOutStates(scc, game, finalStates);
            SCCLevel<S> level = new SCCLevel<S>(inOutNodes.getSecond(),scc,parent);

            for(S initial:  inOutNodes.getFirst()){
                for(S predecessor: game.getPredecessors(initial)){
                    if(predecessors.containsKey(predecessor)){
                        for(SCCLevel<S> ancestor : predecessors.get(predecessor)){
                            ancestor.addSuccessor(predecessor,level);
                        }
                    }
                }
            }

            for(S finalNode:  inOutNodes.getSecond()){
                if(!predecessors.containsKey(finalNode)){
                    predecessors.put(finalNode, new HashSet<SCCLevel<S>>());
                }
                predecessors.get(finalNode).add(level);
            }
            for(S initial :  inOutNodes.getFirst()){
                ElementSubSCC<S> element = new ElementSubSCC<S>(initial, level);
                pending.push(element);
            }
        }
        return parent;
    }

    private void addRecursiveSubGraphToResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, Set<S> finalStates, Map<S, Set<HistoryNode<S>>> recursiveCopies, ElementSubSCC<S> element) {
        for(S node : scc){
            //@ezecastellano: If the node is not reachable in the recursive call it is not going to have copies.
            if(recursiveCopies.get(node) != null){
                    addCopies(copies, node, recursiveCopies.get(node));
            }
        }
        //TODO: Acá puede que a alguno que marqué como malo lo debería revivir? Qué debería hacer?
        for (S finalNode : finalStates){
            if(recursiveCopies.get(finalNode) != null){
                for(HistoryNode<S> subCopy : recursiveCopies.get(finalNode)){
                    Set<HistoryNode<S>> outsiders = getOutsiders(original, copies, scc, element, finalNode, subCopy.getSecond());
                    addOutsiders(original, result, subCopy, outsiders);
                }
            }else{
                System.out.println("Is it ok not to have a copy?");
            }
        }
    }

    private Set<HistoryNode<S>> getOutsiders(ReachabilityGame<S> original, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, ElementSubSCC<S> element, S finalNode, List<S> history) {
        Set<HistoryNode<S>> outsiders = getOutsidersCopies(finalNode, original, copies, scc, history);
        Set<HistoryNode<S>> newOutsiders = element.getLevelSuccesors(finalNode,original);

//        if(!history.equals(element.getHistory())){
//            System.out.println("I want to understand why.");
//        }

//        if(!outsiders.equals(newOutsiders)){
//            for(HistoryNode<S> outNode :outsiders){
//                for(int i = 0; i < Math.min(outNode.getSecond().size(),history.size());i++){
//                    if(outNode.getSecond().get(i) != history.get(i)){
//                        System.out.println("This is cualquiera.");
//                    }
//                }
//            }
//
//            System.out.println("My mother hates me!");
//        }

        return outsiders;
    }

    private void addTopologicalSortedToResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, Set<S> finalNodes, S initial, Arena<S> subGame, List<S> history, ElementSubSCC<S> element) {

        //TODO:
        // Viernes: Estoy un poco confundido con este caso, la verdad que yo pensaba que en el caso en el que tuviera un orden topológico podía copiar lo que tenía en el grafo original agregando la history
        // pero que pasa si ya estoy en un nivel en el que tengo las copias.
        // Lunes: No me queda claro si esto es un problema... si tengo un orden topológico no es que no tengo ninguna subcopia abajo?

        //Add the nodes to the result.
        Map<S,HistoryNode<S>> localCopies =  new HashMap<>();
        for(S state: subGame.getStates()){
            HistoryNode<S> copy = getCopy(history,initial,state, finalNodes) ;
            addCopy(copies,copy);
            result.addState(copy);
            localCopies.put(state, copy);
        }
        //Add the transitions.
        for(S state: subGame.getStates()){
            for(S successor : subGame.getControllableSuccessors(state)){
                result.addControllableSuccessor(localCopies.get(state), localCopies.get(successor));
            }
            for(S successor : subGame.getUncontrollableSuccessors(state)){
                result.addUncontrollableSuccessor(localCopies.get(state), localCopies.get(successor));
            }
        }
        //Add the outsid nodes of this.
        for(S  finalNode : finalNodes){
            Set<HistoryNode<S>> outsiders = getOutsiders(original, copies, scc, element, finalNode, history);//getOutsidersCopies(finalNode, original, copies, scc, history);
            addOutsiders(original, result, localCopies.get(finalNode), outsiders);
        }
    }

    private void  addSimpleSCCtoResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, List<S> history, S node, ElementSubSCC<S> element ) {

        HistoryNode<S> copy = getCopy(history,node,node,scc);
        addCopy(copies, copy);
//        I don't know why I've thought that this was wrong.
//        if(history.contains(node)){
//            System.out.println(result.toString());
//            throw new RuntimeException("No men!");
//        }
        //TODO: Está bien donde estoy buscando los outsiders?? NO debería ser en la copia del parent? Yo creo que está bien, y después se van a agregar las relaciones cuando busque las copias del estad final (ya que agrega la relación a todas).
        Set<HistoryNode<S>> outsiders =  getOutsiders(original, copies, scc, element, node, history);//getOutsidersCopies(node, original, copies, scc, history);
        addOutsiders(original,result,copy,outsiders);
    }

    private void addOutsiders(ReachabilityGame<S> original, Game<HistoryNode<S>> result,  HistoryNode<S> subCopy, Set<HistoryNode<S>> outsiders) {
        for (HistoryNode<S> outsider : outsiders){
            if(original.getControllableSuccessors(subCopy.getFirst()).contains(outsider.getFirst())){
                result.addControllableSuccessor(subCopy,outsider);
            }
            if(original.getUncontrollableSuccessors(subCopy.getFirst()).contains(outsider.getFirst())){
                result.addUncontrollableSuccessor(subCopy,outsider);
            }
        }
    }

    //TODO: Check si al momemnto the hacer el getCopy ya le metí al inState al history.
    private HistoryNode<S> getCopy(List<S> history, S inState, S node, Set<S> finalStates){
        List<S> id = new ArrayList<>();
        if(!history.isEmpty() && history.get(history.size()-1).equals(inState) || (finalStates.size()==1 && finalStates.contains(node))){
            return new HistoryNode<S>(node,history);
//            if(inState.equals(node)){
//            }else{
//                throw new RuntimeException("OMG");
//            }
        }
        id.addAll(history);
        id.add(inState);
        return new HistoryNode<S>(node,id);
    }

    //TODO: Para mi solo deberían quedarme new the HistoryNode en este método, en el resto de los lugares debería poder arreglarmelas sin crear nuevos nodos.
    private void addCopy(Map<S,Set<HistoryNode<S>>> copies, HistoryNode<S> node){
        if(!copies.containsKey(node.getFirst())){
            copies.put(node.getFirst(),new HashSet<HistoryNode<S>>());
        }
        copies.get(node.getFirst()).add(node);
    }

    public Pair<Set<S>,Set<S>> findInOutStates(Set<S> scc, Arena<S> game, Set<S> finalStates){
        Set<S> inStates = new HashSet<S>();
        Set<S> outStates = new HashSet<S>();
        for (S node : scc){
            if (!scc.containsAll(game.getPredecessors(node)) || game.getInitialStates().contains(node)){
                inStates.add(node);
            }
            if (!scc.containsAll(game.getSuccessors(node))){
                outStates.add(node);
            }
        }

        for(S node: finalStates){
            if(scc.contains(node)){
                outStates.add(node);
            }
        }

        return new Pair<Set<S>,Set<S>>(inStates,outStates);
    }

    public boolean isSimple(ElementSubSCC<S> element){
        return element.getScc().size()==1 || (element.getOutStates().size()==1 && element.getOutStates().contains(element.getInitial()));
    }



    //TODO: Acá me parece que de alguna manera debería poder usar la información que me estoy guardando de como se conectan las distintas SCC.
    public Set<HistoryNode<S>> getOutsidersCopies(S node, Game<S> original, Map<S,Set<HistoryNode<S>>> copies, Set<S> scc, List<S> history){
        Set<HistoryNode<S>> result = new HashSet<HistoryNode<S>>();
        for (S succ : original.getSuccessors(node)){
            if (!scc.contains(succ)){
                HistoryNode<S> mostSpecificCopy = mostSpecific(succ, copies, history);
                if(mostSpecificCopy != null){
                    result.add(mostSpecificCopy);
                }
            }
        }
        if(result.size()>1){
            System.out.println("I am interested!");
        }
        return result;
    }

    public HistoryNode<S> mostSpecific(S node, Map<S,Set<HistoryNode<S>>> copies, List<S> history){
        //TODO: Revisar este código... se tiene que poder hacer más prolijo el tema de ver cuál es el más específico.
       HistoryNode<S> result = null;
        int count = -1;
        if(copies.get(node)!= null){
            for(HistoryNode<S> copy: copies.get(node)){
                if (count == -1 || copy.getSecond().size()<count){
                    result =copy;
                    count  = copy.getSecond().size() - history.size();
                }else if ((copy.getSecond().size() - history.size()) == count){
                    if(copy.getSecond().contains(copy.getFirst())){
                        result = copy;
                    }
                }
            }
        }

        return result;
    }

    public void addCopies(Map<S,Set<HistoryNode<S>>> copies, S node, Set<HistoryNode<S>> newCopies ){
        for(HistoryNode<S> copy: newCopies){
            addCopy(copies,copy);
        }
    }
}
