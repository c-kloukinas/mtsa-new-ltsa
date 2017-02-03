package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.model.Arena;
import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGoal;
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
//    Set<HistoryNode<S>> deadEnd;
//    Set<HistoryNode<S>> uncontrollablyRevisiting;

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
        System.out.println("Nodes created: " + idh);
        System.out.println("Nodes detail: " + log.toString());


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
//
//    private ReachabilityGame<HistoryNode<S>> getGameWithId(ReachabilityGame<S> game){
//        Set<HistoryNode<S>> states = new HashSet<>();
//        Set<HistoryNode<S>> initialStates = new HashSet<>();
//        Set<HistoryNode<S>> finalStates = new HashSet<>();
//        Map<S, HistoryNode<S>> copies = new HashMap<>();
//
//        for(S state : game.getStates()){
//            HistoryNode<S> copy = new HistoryNode<S>(state, new ArrayList<S>());
//            states.add(copy);
//            copies.put(state,copy);
//        }
//        for(S state : game.getInitialStates()){
//            initialStates.add(copies.get(state));
//        }
//        for(S state : game.getGoal().getFinalStates()){
//            finalStates.add(copies.get(state));
//        }
//        ReachabilityGoal<HistoryNode<S>> goal = new ReachabilityGoal<>(finalStates);
//        ReachabilityGame<HistoryNode<S>> result = new ReachabilityGame<HistoryNode<S>>(initialStates,states,goal);
//        for(HistoryNode<S> state: result.getStates()){
//            for(S successor: game.getControllableSuccessors(state.getFirst())){
//                result.addControllableSuccessor(state,copies.get(successor));
//            }
//            for(S successor: game.getUncontrollableSuccessors(state.getFirst())){
//                result.addUncontrollableSuccessor(state,copies.get(successor));
//            }
//        }
//        return result;
//    }



    private class SCCLevel<S>{
        private Set<S> outStates;
        private Set<S> scc;
        private SCCParent<S> parent;
        private Map<S, Set<SCCLevel<S>>> successors;
        private List<S> history;


        public SCCLevel(Set<S> outStates, Set<S> scc,  SCCParent<S> parent, List<S> history){
            this.outStates = outStates;
            this.scc = scc;
            this.parent = parent;
            this.successors = new HashMap<S, Set<SCCLevel<S>>>();
            this.history = history;
        }

        public void addSuccessor(S node, SCCLevel<S> successor){
                if(!successors.containsKey(node)){
                    this.successors.put(node, new HashSet<SCCLevel<S>>());
                }
                this.successors.get(node).add(successor);
        }
    }


    private class ElementSubSCC<S>{
        private S initial;
        private boolean visited;
        private SCCLevel<S> level;
        private Set<SCCParent<S>> subElements;

        private ElementSubSCC(S initial, SCCLevel<S> level) {
            this.initial = initial;
            this.visited = false;
            this.level = level;
            this.subElements = new HashSet<>();
            subSCCNumber++;
        }

        public List<S> getHistory(){
            return this.level.history;
        }

        public S getInitial() {
            return initial;
        }

        public void addSubElements(SCCParent<S> subElement){
            this.subElements.add(subElement);
        }

        public boolean isVisited() {
            return visited;
        }

        public void setVisited(){
            this.visited = true;
        }


        public Set<SCCParent<S>> getSubElements() {
            return subElements;
        }
        public Map<S,Set<HistoryNode<S>>> getCopies(){
            return level.parent.copies;
        }


        public Arena<S> getGame(){
            return level.parent.game;
        }

        public UpdatableStateBasedGame<HistoryNode<S>> getResult(){
            return level.parent.result;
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
        private Arena<S> game;
        private Map<S,Set<HistoryNode<S>>> copies;
        private UpdatableStateBasedGame<HistoryNode<S>> result;
        private List<Set<S>> sccs;

        private SCCParent(Arena<S> game, List<Set<S>> sccs){
            this.sccs = sccs;
            this.game = game;
            this.result  = new UpdatableStateBasedGame<HistoryNode<S>>();
            this.copies = new HashMap<S,Set<HistoryNode<S>>>();
            parentNumber++;
            System.out.println("Sub-games created " + parentNumber);
            System.out.println("Subscc created " + subSCCNumber);
        }

        public UpdatableStateBasedGame<HistoryNode<S>> getResult() {
            return result;
        }

        public Map<S, Set<HistoryNode<S>>> getCopies() {
            return copies;
        }
    }

    Long parentNumber;
    Long subSCCNumber;

    public Game<HistoryNode<S>> iterativeUnroll(ReachabilityGame<S> original) {
        parentNumber = 0L;
        subSCCNumber = 0L;
        Stack<ElementSubSCC<S>> pending = new Stack<>();
        List<Set<S>> mainSCCS = sccf.getStronglyConnectedComponents(original);
        UpdatableStateBasedGame<HistoryNode<S>> finalResult = null;

        addToPending(original, pending, mainSCCS, new ArrayList<S>());
        if(pending.size()>0){
            finalResult = pending.peek().getResult();
        }
        while(!pending.isEmpty()){
            System.out.println("Stack size: " + pending.size());
            ElementSubSCC<S> element = pending.pop();
            if(element.isVisited()){
                Set<SCCParent<S>>  subElements = element.getSubElements();
                for(SCCParent<S> subElement: subElements){
                    Game<HistoryNode<S>> unrolledSubDAG = subElement.getResult();
                    Map<S,Set<HistoryNode<S>>> recursiveCopies = subElement.getCopies();
                    //TODO: Ojo que estoy dejando de usar subgraphCopies, esto me afecta como venía laburando
                    addRecursiveSubGraphToResult(original, element.getResult(), element.getCopies(), element.getScc(), element.getOutStates(), unrolledSubDAG, recursiveCopies);
                }
            }else{
                element.setVisited();
                if (!isSimple(element)){
                    Arena<S> subGame = getSubGameView(element.getScc(),original, element.getInitial(),element.getHistory(), element.getOutStates());
                    List<Set<S>> sccs = sccf.getStronglyConnectedComponents(subGame);
                    if(sccs.size()!=subGame.getStates().size()){
                        pending.push(element);
                        List<S> history = new ArrayList<S>();
                        history.addAll(element.getHistory());
                        history.add(element.getInitial());
                        SCCParent<S> recursiveElement = addToPending(subGame, pending, sccs, history);
                        element.addSubElements(recursiveElement);
                    }else{
                        //TODO: Podría pasarle el juego en vez de la SCC.
                        addTopologicalSortedToResult(original, element.getResult(), element.getCopies(), element.getScc(), element.getOutStates(), element.getInitial(), subGame, element.getHistory());
                    }
                }else{
//                    System.out.println("Is simple");
                    addSimpleSCCtoResult(original, element.getResult(), element.getCopies(), element.getScc(), element.getHistory(), element.getInitial());
                }
            }
        }
        return finalResult;
    }

    private SCCParent<S> addToPending(Arena<S> game, Stack<ElementSubSCC<S>> pending, List<Set<S>>  sccs, List<S> history) {
        SCCParent<S> parent = new SCCParent<S>(game,sccs);
        Map<S, Set<SCCLevel<S>>> predecessors = new HashMap<>();
        for(int i = sccs.size()-1; i>=0; i--){
            Set<S> scc = sccs.get(i);
            Pair<Set<S>,Set<S>> inOutNodes = findInOutStates(scc, game);
            SCCLevel<S> level = new SCCLevel<S>(inOutNodes.getSecond(),scc,parent, history);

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

    //TODO: Poruqué sigo teninendo dos results? Debería poder trabajar con uno sólo me parece.
    private void addRecursiveSubGraphToResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, Set<S> finalStates, Game<HistoryNode<S>> unrolledSubDAG, Map<S, Set<HistoryNode<S>>> recursiveCopies) {
        updateGame(result, unrolledSubDAG);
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
                    Set<HistoryNode<S>> outsiders = getOutsidersCopies(finalNode, original, copies, scc, subCopy.getSecond());
                    addOutsiders(original, result, subCopy, outsiders);
                }
            }else{
                System.out.println("Is it ok not to have a copy?");
            }
        }
    }

    private void addTopologicalSortedToResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, Set<S> finalNodes, S initial, Arena<S> subGame, List<S> history) {

        //TODO:
        // Viernes: Estoy un poco confundido con este caso, la verdad que yo pensaba que en el caso en el que tuviera un orden topológico podía copiar lo que tenía en el grafo original agregando la history
        // pero que pasa si ya estoy en un nivel en el que tengo las copias.
        // Lunes: No me queda claro si esto es un problema... si tengo un orden topológico no es que no tengo ninguna subcopia abajo?

        //Add the nodes to the result.
        Map<S,HistoryNode<S>> localCopies =  new HashMap<>();
        for(S state: subGame.getStates()){
            HistoryNode<S> copy = getCopy(history,initial,state) ;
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
            Set<HistoryNode<S>> outsiders = getOutsidersCopies(finalNode, original, copies, scc, history);
            addOutsiders(original, result, localCopies.get(finalNode), outsiders);
        }
    }

    private void  updateGame(UpdatableStateBasedGame<HistoryNode<S>> game, Arena<HistoryNode<S>> subGame){
        //TODO: Ver que pasa con el estado inicial de esto...
        game.addStates(subGame.getStates());
        for(HistoryNode<S> state: subGame.getStates()){
            for(HistoryNode<S> successor : subGame.getControllableSuccessors(state)){
                game.addControllableSuccessor(state, successor);
            }
            for(HistoryNode<S> successor : subGame.getUncontrollableSuccessors(state)){
                game.addUncontrollableSuccessor(state, successor);
            }
        }
    }

    private void  addSimpleSCCtoResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<S, Set<HistoryNode<S>>> copies, Set<S> scc, List<S> history, S node ) {

        HistoryNode<S> copy = getCopy(history,node,node);
        addCopy(copies, copy);
        if(history.contains(history.contains(node))){
            System.out.println(result.toString());
            throw new RuntimeException("No men!");
        }
        //TODO: Está bien donde estoy buscando los outsiders?? NO debería ser en la copia del parent?
        Set<HistoryNode<S>> outsiders = getOutsidersCopies(node, original, copies, scc, history);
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


    private GameSCCView<S> getSubGameView(Set<S> scc, Arena<S> game, S initial, List<S> history, Set<S> outStates) {
        return new GameSCCView<S>(game,scc,history,initial,outStates);
    }

    //TODO: Check si al momemnto the hacer el getCopy ya le metí al inState al history.
    private HistoryNode<S> getCopy(List<S> history, S inState, S node){
        List<S> id = new ArrayList<>();
        if(!history.isEmpty() && history.get(history.size()-1).equals(inState)){
            if(inState.equals(node)){
                return new HistoryNode<S>(node,history);
            }else{
                throw new RuntimeException("OMG");
            }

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

    public Pair<Set<S>,Set<S>> findInOutStates(Set<S> scc, Arena<S> game){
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
        return new Pair<Set<S>,Set<S>>(inStates,outStates);
    }

    public boolean isSimple(ElementSubSCC<S> element){
        return element.getScc().size()==1 ;//|| (element.getOutStates().size()==1 && element.getOutStates().contains(element.getInitial()));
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
