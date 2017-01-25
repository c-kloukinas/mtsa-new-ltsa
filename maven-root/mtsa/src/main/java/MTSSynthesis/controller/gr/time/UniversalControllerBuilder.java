package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGoal;
import MTSSynthesis.controller.gr.time.reachability.UpdatableStateBasedGame;
import MTSSynthesis.controller.gr.time.utils.StronglyConnectedComponentsFinder;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import gov.nasa.ltl.graph.SCC;
import org.apache.commons.collections.map.HashedMap;

import java.util.*;

/**
 * Created by ezecastellano on 11/2/16.
 */
public class UniversalControllerBuilder<S> {
    Game<HistoryNode<S>> res;
    Set<HistoryNode<S>> badStates;
    StronglyConnectedComponentsFinder<HistoryNode<S>> sccf;
//    Set<HistoryNode<S>> deadEnd;
//    Set<HistoryNode<S>> uncontrollablyRevisiting;

    public UniversalControllerBuilder(){
        sccf = new StronglyConnectedComponentsFinder<>();
    }

    public List<S> topologicalSort(Game<HistoryNode<S>> game){
        //TODO: Implement this method...
        Map<HistoryNode<S>,Integer> inDegree = new HashMap<HistoryNode<S>, Integer>();
        for (HistoryNode<S> state : game.getStates()) {
            game.getPredecessors(state).size();
        }
        return null;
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


    private class HistoryNode<S>{

        private List<S> history;
        private S node;

        public HistoryNode(S node, List<S> history){
            this.history = history;
            this.node = node;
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
            return history.toString();
        }
    }


    public Game<HistoryNode<S>> unrollIntoDAG(ReachabilityGame<S> game) {
        ReachabilityGame <HistoryNode<S>> initialGame = getGameWithId(game);
        badStates = new HashSet<>();
        res = iterativeUnroll(initialGame,game);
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

    private ReachabilityGame<HistoryNode<S>> getGameWithId(ReachabilityGame<S> game){
        Set<HistoryNode<S>> states = new HashSet<>();
        Set<HistoryNode<S>> initialStates = new HashSet<>();
        Set<HistoryNode<S>> finalStates = new HashSet<>();
        Map<S, HistoryNode<S>> copies = new HashMap<>();

        for(S state : game.getStates()){
            HistoryNode<S> copy = new HistoryNode<S>(state, new ArrayList<S>());
            states.add(copy);
            copies.put(state,copy);
        }
        for(S state : game.getInitialStates()){
            initialStates.add(copies.get(state));
        }
        for(S state : game.getGoal().getFinalStates()){
            finalStates.add(copies.get(state));
        }
        ReachabilityGoal<HistoryNode<S>> goal = new ReachabilityGoal<>(finalStates);
        ReachabilityGame<HistoryNode<S>> result = new ReachabilityGame<HistoryNode<S>>(initialStates,states,goal);
        for(HistoryNode<S> state: result.getStates()){
            for(S successor: game.getControllableSuccessors(state.getFirst())){
                result.addControllableSuccessor(state,copies.get(successor));
            }
            for(S successor: game.getUncontrollableSuccessors(state.getFirst())){
                result.addUncontrollableSuccessor(state,copies.get(successor));
            }
        }
        return result;
    }



    private class SCCLevel<S>{
        private Set<HistoryNode<S>> outStates;
        private Set<HistoryNode<S>> scc;
        private SCCParent<S> parent;
        private Map<HistoryNode<S>, Set<SCCLevel<S>>> successors;

        public SCCLevel(Set<HistoryNode<S>> outStates, Set<HistoryNode<S>> scc,  SCCParent<S> parent, Map<HistoryNode<S>, Set<SCCLevel<S>>> visitedSCCs){
            this.outStates = outStates;
            this.scc = scc;
            this.parent = parent;
            this.successors = new HashMap<HistoryNode<S>, Set<SCCLevel<S>>>();
        }

        public void addSuccessor(HistoryNode<S> node, SCCLevel<S> successor){
                if(!successors.containsKey(node)){
                    this.successors.put(node, new HashSet<SCCLevel<S>>());
                }
                this.successors.get(node).add(successor);
        }
    }


    private class ElementSubSCC<S>{
        private HistoryNode<S> initial;
        private Map<HistoryNode<S>,HistoryNode<S>> subGraphCopies;
        private boolean visited;
        private SCCLevel<S> level;
        private Set<SCCParent<S>> subElements;


        private ElementSubSCC(HistoryNode<S> initial, SCCLevel<S> level) {
            this.initial = initial;
            this.subGraphCopies = new HashMap<>();
            this.visited = false;
            this.level = level;
            this.subElements = new HashSet<>();
            subSCCNumber++;
        }


        public HistoryNode<S> getInitial() {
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

        public Map<HistoryNode<S>, HistoryNode<S>> getSubGraphCopies() {
            return subGraphCopies;
        }

        public Set<SCCParent<S>> getSubElements() {
            return subElements;
        }
        public Map<HistoryNode<S>,Set<HistoryNode<S>>> getCopies(){
            return level.parent.copies;
        }


        public ReachabilityGame<HistoryNode<S>> getGame(){
            return level.parent.game;
        }

        public UpdatableStateBasedGame<HistoryNode<S>> getResult(){
            return level.parent.result;
        }

        public Set<HistoryNode<S>> getOutStates() {
            return level.outStates;
        }

        public Set<HistoryNode<S>> getScc() {
            return level.scc;
        }

        @Override
        public String toString() {
            return new StringBuilder().append("In States: ").append(initial).append(", Out States: ").append(level.outStates).append(", SCC: ").append(level.scc.toString()).toString();
        }

    }

    private class SCCParent<S>{
        private ReachabilityGame<HistoryNode<S>> game;
        private Map<HistoryNode<S>,Set<HistoryNode<S>>> copies;
        private UpdatableStateBasedGame<HistoryNode<S>> result;
        private List<Set<HistoryNode<S>>> sccs;

        private SCCParent(ReachabilityGame<HistoryNode<S>> game, List<Set<HistoryNode<S>>> sccs){
            this.sccs = sccs;
            this.game = game;
            this.result  = new UpdatableStateBasedGame<HistoryNode<S>>();
            this.copies = new HashMap<HistoryNode<S>,Set<HistoryNode<S>>>();
            parentNumber++;
            System.out.println("Sub-games created " + parentNumber);
            System.out.println("Subscc created " + subSCCNumber);
        }

        public UpdatableStateBasedGame<HistoryNode<S>> getResult() {
            return result;
        }

        public Map<HistoryNode<S>, Set<HistoryNode<S>>> getCopies() {
            return copies;
        }
    }

    Long parentNumber;
    Long subSCCNumber;

    public Game<HistoryNode<S>> iterativeUnroll(ReachabilityGame<HistoryNode<S>> game, ReachabilityGame<S> original) {
        parentNumber = 0L;
        subSCCNumber = 0L;
        Stack<ElementSubSCC<S>> pending = new Stack<>();
        List<Set<HistoryNode<S>>> mainSCCS = sccf.getStronglyConnectedComponents(game);
        UpdatableStateBasedGame<HistoryNode<S>> finalResult = null;

        addToPending(game, pending, mainSCCS);
        if(pending.size()>0){
            finalResult = pending.peek().getResult();
        }
        while(!pending.isEmpty()){
            System.out.println("Stack size: " + pending.size());
            ElementSubSCC<S> element = pending.pop();
//            System.out.println(element.toString());
            if(element.isVisited()){
                Set<SCCParent<S>>  subElements = element.getSubElements();
                for(SCCParent<S> subElement: subElements){
//                    System.out.println("Connect with copies??");
                    Game<HistoryNode<S>> unrolledSubDAG = subElement.getResult();
                    Map<HistoryNode<S>,Set<HistoryNode<S>>> recursiveCopies = subElement.getCopies();
                    addRecursiveSubGraphToResult(element.getGame(), original, element.getResult(), element.getCopies(), element.getScc(), element.getOutStates(), element.getInitial(), element.getSubGraphCopies(), unrolledSubDAG, recursiveCopies);
                    for(HistoryNode<S> a : subElement.getCopies().keySet()){
                        System.out.println("History size: " + a.getSecond().size());
                        break;
                    }
                }
            }else{
                element.setVisited();
                if (!isSimple(element.getScc())){
                    pending.push(element);
                    ReachabilityGame<HistoryNode<S>> subGame = subGame(element.getScc(),element.getGame(),element.getInitial(),element.getSubGraphCopies(),element.getOutStates());
                    List<Set<HistoryNode<S>>> sccs = sccf.getStronglyConnectedComponents(subGame);
                    if(sccs.size()!=subGame.getStates().size()){
                        SCCParent<S> recursiveElement = addToPending(subGame, pending, sccs);
                        element.addSubElements(recursiveElement);
                    }else{
//                        System.out.println("There is a topological sort.");
                        addTopologicalSortedToResult(element.getGame(), original, element.getResult(), element.getCopies(), element.getScc(), element.getOutStates(), element.getInitial(), element.getSubGraphCopies(), subGame);
                    }
                }else{
//                    System.out.println("Is simple");

                    addSimpleSCCtoResult(element.getGame(), original, element.getResult(), element.getCopies(), element.getScc());
                }
            }
        }
        return finalResult;
    }

    private SCCParent<S> addToPending(ReachabilityGame<HistoryNode<S>> game, Stack<ElementSubSCC<S>> pending, List<Set<HistoryNode<S>>>  sccs) {
        SCCParent<S> parent = new SCCParent<S>(game,sccs);
        Map<HistoryNode<S>, Set<SCCLevel<S>>> predecessors = new HashMap<>();
        for(int i = sccs.size()-1; i>=0; i--){
            Set<HistoryNode<S>> scc = sccs.get(i);
            Pair<Set<HistoryNode<S>>,Set<HistoryNode<S>>> inOutNodes = findInOutStates(scc, game);
            SCCLevel<S> level = new SCCLevel<S>(inOutNodes.getSecond(),scc,parent, predecessors);

            for(HistoryNode<S> node:  inOutNodes.getFirst()){
                for(HistoryNode<S> predecessor: game.getPredecessors(node)){
                    if(predecessors.containsKey(predecessor)){
                        for(SCCLevel<S> ancestor : predecessors.get(predecessor)){
                            ancestor.addSuccessor(predecessor,level);
                        }
                    }
                }
            }

            for(HistoryNode<S> node:  inOutNodes.getSecond()){
                if(!predecessors.containsKey(node)){
                    predecessors.put(node, new HashSet<SCCLevel<S>>());
                }
                predecessors.get(node).add(level);
            }
            for(HistoryNode<S> initial :  inOutNodes.getFirst()){
                ElementSubSCC<S> element = new ElementSubSCC<S>(initial, level);
                pending.push(element);
            }
        }
        return parent;
    }

    private Pair<Game<HistoryNode<S>>,  Map<HistoryNode<S>,Set<HistoryNode<S>>>> recursiveUnroll(ReachabilityGame<HistoryNode<S>> game, ReachabilityGame<S> original){
        StronglyConnectedComponentsFinder<HistoryNode<S>> sccf = new StronglyConnectedComponentsFinder<>();
        List<Set<HistoryNode<S>>> sccs = sccf.getStronglyConnectedComponents(game);
        UpdatableStateBasedGame<HistoryNode<S>> result = new UpdatableStateBasedGame<HistoryNode<S>>();
        Map<HistoryNode<S>,Set<HistoryNode<S>>> copies = new HashMap<HistoryNode<S>,Set<HistoryNode<S>>>();
        for (Set<HistoryNode<S>> scc : sccs){
            if (!isSimple(scc)){
                Pair<Set<HistoryNode<S>>,Set<HistoryNode<S>>> inOutNodes = findInOutStates(scc, game);
                for (HistoryNode<S> initial : inOutNodes.getFirst()){
                    //TODO: Add final states to the subGame.
                    if(inOutNodes.getSecond().isEmpty()){
                        System.out.println("Why?");
                    }
                    Map<HistoryNode<S>,HistoryNode<S>> subGraphCopies = new HashMap<>();
                    ReachabilityGame<HistoryNode<S>> subGame = subGame(scc,game, initial,subGraphCopies,inOutNodes.getSecond());
                    List<Set<HistoryNode<S>>> sccsSubGame = sccf.getStronglyConnectedComponents(subGame);
                    //change to --> topologicalSort(subGame) == null
                    if (!(sccsSubGame.size() == subGame.getStates().size())){
                        Pair<Game<HistoryNode<S>>, Map<HistoryNode<S>,Set<HistoryNode<S>>>> subResult = recursiveUnroll(subGame, original);
                        Game<HistoryNode<S>> unrolledSubDAG = subResult.getFirst();
                        Map<HistoryNode<S>,Set<HistoryNode<S>>> recursiveCopies = subResult.getSecond();
                        //ACÁ es donde vuelvo de la recursión.
                        addRecursiveSubGraphToResult(game, original, result, copies, scc, inOutNodes.getSecond(), initial, subGraphCopies, unrolledSubDAG, recursiveCopies);
                    }else{
                        addTopologicalSortedToResult(game, original, result, copies, scc, inOutNodes.getSecond(), initial, subGraphCopies, subGame);
                    }
                }
            }else{
                addSimpleSCCtoResult(game, original, result, copies, scc);
            }
        }
        return new Pair<Game<HistoryNode<S>>,  Map<HistoryNode<S>,Set<HistoryNode<S>>>>(result,copies);
    }

    private void addRecursiveSubGraphToResult(ReachabilityGame<HistoryNode<S>> game, ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<HistoryNode<S>, Set<HistoryNode<S>>> copies, Set<HistoryNode<S>> scc, Set<HistoryNode<S>> finalStates, HistoryNode<S> initial, Map<HistoryNode<S>, HistoryNode<S>> subGraphCopies, Game<HistoryNode<S>> unrolledSubDAG, Map<HistoryNode<S>, Set<HistoryNode<S>>> recursiveCopies) {
        updateGame(result, unrolledSubDAG);
        for(HistoryNode<S> node : subGraphCopies.keySet()){
            //@ezecastellano: If the node is not reachable in the recursive call it is not going to have copies.
            if(recursiveCopies.get(subGraphCopies.get(node)) != null){
                addCopies(copies, node, recursiveCopies.get(subGraphCopies.get(node)));
            }
        }
        //TODO: Acá puede que a alguno que marqué como malo lo debería revivir? Qué debería hacer?
        for (HistoryNode<S> finalNode : finalStates){
            if(recursiveCopies.get(getCopy(finalNode,initial)) != null){
                for(HistoryNode<S> subCopy : recursiveCopies.get(getCopy(finalNode,initial))){
                    Set<HistoryNode<S>> outsiders = getOutsidersCopies(finalNode, game, copies, scc);
                    addOutsiders(original, result, subCopy, outsiders);
                }
            }else{
                System.out.println("Is it ok not to have a copy?");
            }
        }
    }

    private void addTopologicalSortedToResult(ReachabilityGame<HistoryNode<S>> game, ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<HistoryNode<S>, Set<HistoryNode<S>>> copies, Set<HistoryNode<S>> scc, Set<HistoryNode<S>> finalNodes, HistoryNode<S> initial, Map<HistoryNode<S>, HistoryNode<S>> subGraphCopies, ReachabilityGame<HistoryNode<S>> subGame) {
        updateGame(result,subGame);
        for(HistoryNode<S> node: subGraphCopies.keySet()){
            addCopy(copies,node,subGraphCopies.get(node));
        }
        for(HistoryNode<S>  finalNode : finalNodes){
            Set<HistoryNode<S>> outsiders = getOutsidersCopies(finalNode, game, copies, scc);
            addOutsiders(original, result, getCopy(finalNode,initial), outsiders);
        }
    }

    private void addSimpleSCCtoResult(ReachabilityGame<HistoryNode<S>> game, ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Map<HistoryNode<S>, Set<HistoryNode<S>>> copies, Set<HistoryNode<S>> scc) {
        if(scc.size() != 1){
            throw new RuntimeException("What's going on??");
        }
        for (HistoryNode<S> node: scc){
            addCopy(copies, node, node);
            Set<HistoryNode<S>> outsiders = getOutsidersCopies(node, game, copies, scc);
            addOutsiders(original,result,node,outsiders);
        }
    }

    private void addSimpleSCCtoResult2( ReachabilityGame<S> original, ElementSubSCC<S> element) {
        if(element.getScc().size() != 1){
            throw new RuntimeException("What's going on??");
        }
        for (HistoryNode<S> node: element.getOutStates()){
            addCopy(element.getCopies(), node, node);
//            Set<HistoryNode<S>> outsiders = getOutsidersCopies(node, game, copies, scc);
//            addOutsiders(original,result,node,outsiders);
        }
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


    private ReachabilityGame<HistoryNode<S>> subGame(Set<HistoryNode<S>> scc, ReachabilityGame<HistoryNode<S>> game, HistoryNode<S> initial, Map<HistoryNode<S>, HistoryNode<S>> localCopies, Set<HistoryNode<S>> outStates){
        //TODO: Tal vez podria crear una vista del juego basandome en esos datos... aparentemente al subgraph/graph no lo modifico.
        Set<HistoryNode<S>> states = new HashSet<>();
        for(HistoryNode<S> state : scc){
            HistoryNode<S> stateCopy = getCopy(state,initial);
            states.add(stateCopy);
            localCopies.put(state,stateCopy);
        }
        Set<HistoryNode<S>> finalStates = new HashSet<>();
        for(HistoryNode<S> state: outStates){
            finalStates.add(localCopies.get(state));
        }
        Set<HistoryNode<S>>  initialCopy = new HashSet<HistoryNode<S>>();
        initialCopy.add(localCopies.get(initial));

        ReachabilityGame<HistoryNode<S>> copy = new ReachabilityGame<HistoryNode<S>>(initialCopy, states, new ReachabilityGoal<>(finalStates));

        for(HistoryNode<S> state: scc){
            Set<HistoryNode<S>> uncontrollableSuccessors = new HashSet<>();
            boolean badState = false;
            for(HistoryNode<S> successor: game.getUncontrollableSuccessors(state)){
                if(scc.contains(successor)){
                    if(successor.equals(initial)){
                        badState = true;
                        break;
                    }else{
                        uncontrollableSuccessors.add(localCopies.get(successor));
                    }
                }
            }
            HistoryNode<S> localCopy = localCopies.get(state);
            if(badState){
                //TODO: Should I add the local copy or the real state?
                badStates.add(localCopy);
            }else{
                Set<HistoryNode<S>> controllableSuccessors = new HashSet<>();
                for(HistoryNode<S> successor: game.getControllableSuccessors(state)){
                    if(scc.contains(successor) && !successor.equals(initial)){
                        controllableSuccessors.add(localCopies.get(successor));
                    }
                }

                for(HistoryNode<S> controllableSuccessor: controllableSuccessors){
                    copy.addControllableSuccessor(localCopy, controllableSuccessor);
                }
                for(HistoryNode<S> uncontrollableSuccessor: uncontrollableSuccessors){
                    copy.addUncontrollableSuccessor(localCopy, uncontrollableSuccessor);
                }

            }

        }
        return copy;
    }

    private void  updateGame(UpdatableStateBasedGame<HistoryNode<S>> game, Game<HistoryNode<S>> subGame){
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

    private HistoryNode<S> getCopy(HistoryNode<S> node, HistoryNode<S> inState){
        List<S> id = new ArrayList<>();
        id.addAll(node.getSecond());
        id.add(inState.getFirst());
        return new HistoryNode<S>(node.getFirst(),id);
    }

    private void addCopy(Map<HistoryNode<S>,Set<HistoryNode<S>>> copies, HistoryNode<S> node, HistoryNode<S>  copy){
        if(copies.containsKey(node)){
            copies.get(node).add(copy);
        }else{
            Set<HistoryNode<S>> newCopies = new HashSet<HistoryNode<S>>();
            newCopies.add(copy);
            copies.put(node,newCopies);
        }
    }

    public Pair<Set<HistoryNode<S>>,Set<HistoryNode<S>>> findInOutStates(Set<HistoryNode<S>> scc, ReachabilityGame<HistoryNode<S>> game){
        Set<HistoryNode<S>> inStates = new HashSet<HistoryNode<S>>();
        Set<HistoryNode<S>> outStates = new HashSet<HistoryNode<S>>();
        for (HistoryNode<S> node : scc){
            if (!scc.containsAll(game.getPredecessors(node)) || game.getInitialStates().contains(node)){
                inStates.add(node);
            }
            if (!scc.containsAll(game.getSuccessors(node))){
                outStates.add(node);
            }
        }
        return new Pair<Set<HistoryNode<S>>,Set<HistoryNode<S>>>(inStates,outStates);
    }

    public boolean isSimple(Set<?> scc){
        return scc.size()==1;
    }


    public Set<HistoryNode<S>> getOutsidersCopies(HistoryNode<S> node, Game<HistoryNode<S>> game, Map<HistoryNode<S>,Set<HistoryNode<S>>> copies, Set<HistoryNode<S>> scc){
        Set<HistoryNode<S>> result = new HashSet<HistoryNode<S>>();
        for (HistoryNode<S> succ : game.getSuccessors(node)){
            if (!scc.contains(succ)){
                result.add(mostSpecific(succ, copies));
            }
        }
        if(result.size()>1){
            System.out.println("I am interested!");
        }
        return result;
    }

    public HistoryNode<S> mostSpecific(HistoryNode<S> node, Map<HistoryNode<S>,Set<HistoryNode<S>>> copies ){
        //TODO: Revisar este código... se tiene que poder hacer más prolijo el tema de ver cuál es el más específico.
       HistoryNode<S> result = null;
        int count = -1;
        for(HistoryNode<S> copy: copies.get(node)){
            if (count == -1 || copy.getSecond().size()<count){
                result =copy;
                count  = copy.getSecond().size() - node.getSecond().size();
            }else if (copy.getSecond().size() == count){
                if(copy.getSecond().contains(copy.getFirst())){
                    result = copy;
                }
            }
        }
        return result;
    }

    public void addCopies(Map<HistoryNode<S>,Set<HistoryNode<S>>> copies, HistoryNode<S> node, Set<HistoryNode<S>> newCopies ){
        for(HistoryNode<S> copy: newCopies){
            addCopy(copies,node, copy);
        }
    }
}
