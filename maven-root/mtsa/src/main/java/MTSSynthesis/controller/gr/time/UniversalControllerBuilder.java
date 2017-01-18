package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.game.gr.StrategyState;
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
    Game<Pair<S, List<S>>> res;
    Set<Pair<S,List<S>>> badStates;
    StronglyConnectedComponentsFinder<Pair<S, List<S>>> sccf;
//    Set<Pair<S,List<S>>> deadEnd;
//    Set<Pair<S,List<S>>> uncontrollablyRevisiting;

    public UniversalControllerBuilder(){
        sccf = new StronglyConnectedComponentsFinder<>();
    }

    public List<S> topologicalSort(Game<Pair<S, List<S>>> game){
        //TODO: Implement this method...
        Map<Pair<S, List<S>>,Integer> inDegree = new HashMap<Pair<S, List<S>>, Integer>();
        for (Pair<S, List<S>> state : game.getStates()) {
            game.getPredecessors(state).size();
        }
        return null;
    }

    public Strategy<S, Integer> buildStrategy() {
        Map<S, Integer> currentMemory = new HashMap<>();
        Map<Pair<S, List<S>>, StrategyState<S,Integer>> strategyStates = new HashMap<>();
        if(res!=null) {
            for(Pair<S, List<S>> state : res.getStates()){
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
            for(Pair<S, List<S>> state : res.getStates()){
                Set<StrategyState<S,Integer>> successors = new HashSet<>();
                //TODO: Fix controllability.
                for(Pair<S, List<S>> successor: res.getControllableSuccessors(state)){
                    if(!badStates.contains(successor)){
                         successors.add(strategyStates.get(successor));
                    }
                }
                for(Pair<S, List<S>> successor: res.getUncontrollableSuccessors(state)){
                    successors.add(strategyStates.get(successor));
                }
                strategy.addSuccessors(strategyStates.get(state),successors);
            }
            return strategy;
        }
        return null;
    }


    public Game<Pair<S, List<S>>> unrollIntoDAG(ReachabilityGame<S> game) {
        ReachabilityGame <Pair<S,List<S>>> initialGame = getGameWithId(game);
        badStates = new HashSet<>();
        res = iterativeUnroll(initialGame,game);
//        res = recursiveUnroll(initialGame,game).getFirst();

//        for(Pair<S, List<S>> state : initialGame.getStates()){
//            if(game.getInitialStates().contains(state.getFirst())){
//                System.out.println("State: " + state);
//                System.out.println("Successors: " + initialGame.getSuccessors(state));
//                System.out.println("Predators: " + initialGame.getPredecessors(state));
//                for( Pair<S, List<S>> pred: initialGame.getPredecessors(state)){
//                    System.out.println("....Successor " + pred.toString() +" :" + initialGame.getSuccessors(state));
//                }
//                System.out.print(".................");
//            }
//        }

        //TODO: I think that the problem is not the condition. The problem is that finalStates is empty when it shouldn't be empty.
        //However, I really do not understand how these states are lately connected to an outsider if they're not a finalState.
        for(Pair<S, List<S>> state : res.getStates()){
            if(res.getControllableSuccessors(state).isEmpty() && res.getUncontrollableSuccessors(state).isEmpty() && !game.getGoal().getFinalStates().contains(state.getFirst())){
                badStates.add(state);
            }
        }

        propagateBadState();

        return res;
    }

    private void propagateBadState() {
        Queue<Pair<S,List<S>>> pending = new LinkedList<>();

        for(Pair<S,List<S>> badState: badStates){
            pending.addAll(res.getPredecessors(badState));
        }
        while(!pending.isEmpty()){
            Pair<S,List<S>> state =  pending.poll();
            boolean isBad = false;
            for(Pair<S,List<S>> successor : res.getUncontrollableSuccessors(state)){
                if(badStates.contains(successor)){
                    isBad = true;
                    break;
                }
            }
            if(!isBad && res.getUncontrollableSuccessors(state).isEmpty()){
                int badSuccessors = 0;
                for(Pair<S,List<S>> successor : res.getControllableSuccessors(state)){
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

    private ReachabilityGame<Pair<S,List<S>>> getGameWithId(ReachabilityGame<S> game){
        Set<Pair<S,List<S>>> states = new HashSet<>();
        Set<Pair<S,List<S>>> initialStates = new HashSet<>();
        Set<Pair<S,List<S>>> finalStates = new HashSet<>();
        Map<S, Pair<S,List<S>>> copies = new HashMap<>();

        for(S state : game.getStates()){
            Pair<S, List<S>> copy = new Pair<S, List<S>>(state, new ArrayList<S>());
            states.add(copy);
            copies.put(state,copy);
        }
        for(S state : game.getInitialStates()){
            initialStates.add(copies.get(state));
        }
        for(S state : game.getGoal().getFinalStates()){
            finalStates.add(copies.get(state));
        }
        ReachabilityGoal<Pair<S, List<S>>> goal = new ReachabilityGoal<>(finalStates);
        ReachabilityGame<Pair<S,List<S>>> result = new ReachabilityGame<Pair<S,List<S>>>(initialStates,states,goal);
        for(Pair<S,List<S>> state: result.getStates()){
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
        private Set<Pair<S, List<S>>> outStates;
        private Set<Pair<S, List<S>>> scc;
        private SCCParent<S> parent;

        public SCCLevel(Set<Pair<S, List<S>>> outStates, Set<Pair<S, List<S>>> scc,  SCCParent<S> parent){
            this.outStates = outStates;
            this.scc = scc;
            this.parent = parent;
        }
    }


    private class ElementSubSCC<S>{
        private Pair<S, List<S>> initial;
        private Map<Pair<S, List<S>>,Pair<S, List<S>>> subGraphCopies;
        private boolean visited;
        private SCCLevel<S> level;
        private Set<ElementSubSCC<S>> subElements;


        private ElementSubSCC(Pair<S, List<S>> initial, SCCLevel<S> level) {
            this.initial = initial;
            this.subGraphCopies = new HashMap<>();
            this.visited = false;
            this.level = level;
            this.subElements = new HashSet<>();
        }


        public Pair<S, List<S>> getInitial() {
            return initial;
        }

        public void addSubElements(Set<ElementSubSCC<S>> subElements){
            this.subElements.addAll(subElements);
        }

        public boolean isVisited() {
            return visited;
        }

        public void setVisited(){
            this.visited = true;
        }

        public Map<Pair<S, List<S>>, Pair<S, List<S>>> getSubGraphCopies() {
            return subGraphCopies;
        }

        public Set<ElementSubSCC<S>> getSubElements() {

            return subElements;
        }
        public Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> getCopies(){
            return level.parent.copies;
        }


        public ReachabilityGame<Pair<S, List<S>>> getGame(){
            return level.parent.game;
        }

        public UpdatableStateBasedGame<Pair<S, List<S>>> getResult(){
            return level.parent.result;
        }

        public Set<Pair<S, List<S>>> getOutStates() {
            return level.outStates;
        }

        public Set<Pair<S, List<S>>> getScc() {
            return level.scc;
        }

        @Override
        public String toString() {
            return new StringBuilder().append("In States: ").append(initial).append(", Out States: ").append(level.outStates).append(", SCC: ").append(level.scc.toString()).toString();
        }

    }

    private class SCCParent<S>{
        private ReachabilityGame<Pair<S, List<S>>> game;
        private Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> copies;
        private UpdatableStateBasedGame<Pair<S, List<S>>> result;
        private List<Set<Pair<S, List<S>>>> sccs;

        private SCCParent(ReachabilityGame<Pair<S, List<S>>> game, List<Set<Pair<S, List<S>>>> sccs){
            this.sccs = sccs;
            this.game = game;
            this.result  = new UpdatableStateBasedGame<Pair<S, List<S>>>();
            this.copies = new HashMap<Pair<S, List<S>>,Set<Pair<S, List<S>>>>();
        }
    }


    public Game<Pair<S, List<S>>> iterativeUnroll(ReachabilityGame<Pair<S, List<S>>> game, ReachabilityGame<S> original) {
        Stack<ElementSubSCC<S>> pending = new Stack<>();
        List<Set<Pair<S, List<S>>>> mainSCCS = sccf.getStronglyConnectedComponents(game);
        UpdatableStateBasedGame<Pair<S, List<S>>> result = null;
        if(mainSCCS.size() != game.getStates().size()){
            addToPending(game, pending, mainSCCS);
            result = pending.peek().getResult();
        }
        while(!pending.isEmpty()){
            ElementSubSCC<S> element = pending.pop();
            System.out.println(element.toString());
            if(element.isVisited()){
                Set<ElementSubSCC<S>>  subElements = element.getSubElements();
                for(ElementSubSCC<S> subElement: subElements){
                    System.out.println("Connect with copies??");
                    Game<Pair<S, List<S>>> unrolledSubDAG = subElement.getResult();
                    Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> recursiveCopies = subElement.getCopies();
                    Map<Pair<S, List<S>>, Pair<S, List<S>>> subGraphCopies = element.getSubGraphCopies();

                    updateGame(element.getResult(), unrolledSubDAG);
                    for(Pair<S, List<S>> node : subGraphCopies.keySet()){
                        //@ezecastellano: If the node is not reachable in the recursive call it is not going to have copies.
                        if(recursiveCopies.get(subGraphCopies.get(node)) != null){
                            addCopies(element.getCopies(), node, recursiveCopies.get(subGraphCopies.get(node)));
                        }
                    }
                    //TODO: Acá puede que a alguno que marqué como malo lo debería revivir? Qué debería hacer?
                    for (Pair<S, List<S>> finalNode : element.getOutStates()){
                        if(recursiveCopies.get(getCopy(finalNode,element.getInitial())) != null){
                            for(Pair<S, List<S>> subCopy : recursiveCopies.get(getCopy(finalNode,element.getInitial()))){
                                Set<Pair<S, List<S>>> outsiders = getOutsidersCopies(finalNode, element.getGame(), element.getCopies(), element.getScc());
                                addOutsiders(original, element.getResult(), subCopy, outsiders);
                            }
                        }else{
                            System.out.println("Is it ok not to have a copy?");
                        }
                    }
                }
            }else{
                element.setVisited();
                if (!isSimple(element.getScc())){
                    pending.push(element);
                    ReachabilityGame<Pair<S, List<S>>> subGame = subGame(element.getScc(),element.getGame(),element.getInitial(),element.getSubGraphCopies(),element.getOutStates());
                    List<Set<Pair<S, List<S>>>> sccs = sccf.getStronglyConnectedComponents(subGame);
                    if(sccs.size()!=subGame.getStates().size()){
                        Set<ElementSubSCC<S>> subElements = addToPending(subGame,pending, sccs);
                        //TODO: Está bien que los subelementos sean por initial, me parece que solo me interesa iterar en un nivel más arriba...
                        element.addSubElements(subElements);
                        //Recursive call.... bitch!
                    }else{
                        System.out.println("There is a topological sort.");
                        updateGame(element.getResult(),subGame);
                        for(Pair<S, List<S>> node: element.getSubGraphCopies().keySet()){
                            addCopy(element.getCopies(),node,element.getSubGraphCopies().get(node));
                        }
                        //I am getting a null pointer exception because the copies are local copies in line 266 when I do element.getCopies().
                        for(Pair<S, List<S>>  finalNode : element.getOutStates()){
                            Set<Pair<S, List<S>>> outsiders = getOutsidersCopies(finalNode, element.getGame(), element.getCopies(), element.getScc());
                            addOutsiders(original, element.getResult(), getCopy(finalNode,element.getInitial()), outsiders);
                        }
                    }
                }else{
                    System.out.println("Is simple");
                    for (Pair<S, List<S>> node: element.getScc()){
                        addCopy(element.getCopies(), node, node);
                        Set<Pair<S, List<S>>> outsiders = getOutsidersCopies(node, element.getGame(), element.getCopies(), element.getScc());
                        addOutsiders(original,element.getResult(),node,outsiders);
                    }
                }
            }
        }
        return result;
    }

    private Set<ElementSubSCC<S>> addToPending(ReachabilityGame<Pair<S, List<S>>> game, Stack<ElementSubSCC<S>> pending, List<Set<Pair<S, List<S>>>>  sccs) {
        Set<ElementSubSCC<S>> newElements = new HashSet<>();
        SCCParent<S> parent = new SCCParent<S>(game,sccs);
        for(int i = sccs.size()-1; i>=0; i--){
            Set<Pair<S, List<S>>> scc = sccs.get(i);
            Pair<Set<Pair<S, List<S>>>,Set<Pair<S, List<S>>>> inOutNodes = findInOutStates(scc, game);
            SCCLevel<S> level = new SCCLevel<S>(inOutNodes.getSecond(),scc,parent);
            for(Pair<S, List<S>> initial :  inOutNodes.getFirst()){
                ElementSubSCC element = new ElementSubSCC(initial, level);
                pending.push(element);
                newElements.add(element);
            }
        }
        return newElements;
    }

    private Pair<Game<Pair<S, List<S>>>,  Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>>> recursiveUnroll(ReachabilityGame<Pair<S, List<S>>> game, ReachabilityGame<S> original){
        StronglyConnectedComponentsFinder<Pair<S, List<S>>> sccf = new StronglyConnectedComponentsFinder<>();
        List<Set<Pair<S, List<S>>>> sccs = sccf.getStronglyConnectedComponents(game);
        UpdatableStateBasedGame<Pair<S, List<S>>> result = new UpdatableStateBasedGame<Pair<S, List<S>>>();
        Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> copies = new HashMap<Pair<S, List<S>>,Set<Pair<S, List<S>>>>();
        for (Set<Pair<S, List<S>>> scc : sccs){
            if (!isSimple(scc)){
                Pair<Set<Pair<S, List<S>>>,Set<Pair<S, List<S>>>> inOutNodes = findInOutStates(scc, game);
                for (Pair<S, List<S>> initial : inOutNodes.getFirst()){
                    //TODO: Add final states to the subGame.
                    if(inOutNodes.getSecond().isEmpty()){
                        System.out.println("Why?");
                    }
                    Map<Pair<S, List<S>>,Pair<S, List<S>>> subGraphCopies = new HashMap<>();
                    ReachabilityGame<Pair<S, List<S>>> subGame = subGame(scc,game, initial,subGraphCopies,inOutNodes.getSecond());
                    List<Set<Pair<S, List<S>>>> sccsSubGame = sccf.getStronglyConnectedComponents(subGame);
                    //change to --> topologicalSort(subGame) == null
                    if (!(sccsSubGame.size() == subGame.getStates().size())){
                        Pair<Game<Pair<S, List<S>>>, Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>>> subResult = recursiveUnroll(subGame, original);
                        Game<Pair<S, List<S>>> unrolledSubDAG = subResult.getFirst();
                        Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> recursiveCopies = subResult.getSecond();

                        //ACÁ es donde vuelvo de la recursión.

                        updateGame(result, unrolledSubDAG);
                        for(Pair<S, List<S>> node : subGraphCopies.keySet()){
                            //@ezecastellano: If the node is not reachable in the recursive call it is not going to have copies.
                            if(recursiveCopies.get(subGraphCopies.get(node)) != null){
                                addCopies(copies, node, recursiveCopies.get(subGraphCopies.get(node)));
                            }
                        }
                        //TODO: Acá puede que a alguno que marqué como malo lo debería revivir? Qué debería hacer?
                        for (Pair<S, List<S>> finalNode : inOutNodes.getSecond()){
                            if(recursiveCopies.get(getCopy(finalNode,initial)) != null){
                                for(Pair<S, List<S>> subCopy : recursiveCopies.get(getCopy(finalNode,initial))){
                                    Set<Pair<S, List<S>>> outsiders = getOutsidersCopies(finalNode, game, copies, scc);
                                    addOutsiders(original, result, subCopy, outsiders);
                                }
                            }else{
                                System.out.println("Is it ok not to have a copy?");
                            }
                        }
                    }else{
                        updateGame(result,subGame);
                        for(Pair<S, List<S>> node: subGraphCopies.keySet()){
                            addCopy(copies,node,subGraphCopies.get(node));
                        }
                        for(Pair<S, List<S>>  finalNode : inOutNodes.getSecond()){
                            Set<Pair<S, List<S>>> outsiders = getOutsidersCopies(finalNode, game, copies, scc);
                            addOutsiders(original, result, getCopy(finalNode,initial), outsiders);
                        }
                    }
                }
            }else{
                if(scc.size() != 1){
                    throw new RuntimeException("What's going on??");
                }
                for (Pair<S, List<S>> node: scc){
                    addCopy(copies, node, node);
                    Set<Pair<S, List<S>>> outsiders = getOutsidersCopies(node, game, copies, scc);
                    addOutsiders(original,result,node,outsiders);
                }
            }
        }
        return new Pair<Game<Pair<S, List<S>>>,  Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>>>(result,copies);
    }

    private void addOutsiders(ReachabilityGame<S> original, Game<Pair<S, List<S>>> result,  Pair<S, List<S>> subCopy, Set<Pair<S, List<S>>> outsiders) {
        for (Pair<S, List<S>> outsider : outsiders){
            if(original.getControllableSuccessors(subCopy.getFirst()).contains(outsider.getFirst())){
                result.addControllableSuccessor(subCopy,outsider);
            }
            if(original.getUncontrollableSuccessors(subCopy.getFirst()).contains(outsider.getFirst())){
                result.addUncontrollableSuccessor(subCopy,outsider);
            }
        }
    }

    private ReachabilityGame<Pair<S, List<S>>> subGame(Set<Pair<S, List<S>>> scc, ReachabilityGame<Pair<S, List<S>>> game, Pair<S, List<S>> initial, Map<Pair<S, List<S>>, Pair<S, List<S>>> localCopies, Set<Pair<S, List<S>>> outStates){
        //TODO: Tal vez podria crear una vista del juego basandome en esos datos... aparentemente al subgraph/graph no lo modifico.
        Set<Pair<S, List<S>>> states = new HashSet<>();
        for(Pair<S, List<S>> state : scc){
            Pair<S, List<S>> stateCopy = getCopy(state,initial);
            states.add(stateCopy);
            localCopies.put(state,stateCopy);
        }
        Set<Pair<S, List<S>>> finalStates = new HashSet<>();
        for(Pair<S, List<S>> state: outStates){
            finalStates.add(localCopies.get(state));
        }
        Set<Pair<S,List<S>>>  initialCopy = new HashSet<Pair<S,List<S>>>();
        initialCopy.add(localCopies.get(initial));

        ReachabilityGame<Pair<S,List<S>>> copy = new ReachabilityGame<Pair<S,List<S>>>(initialCopy, states, new ReachabilityGoal<>(finalStates));
        for(Pair<S, List<S>> state: scc){
            Set<Pair<S,List<S>>> uncontrollableSuccessors = new HashSet<>();
            boolean badState = false;
            for(Pair<S, List<S>> successor: game.getUncontrollableSuccessors(state)){
                if(scc.contains(successor)){
                    if(successor.equals(initial)){
                        badState = true;
                        break;
                    }else{
                        uncontrollableSuccessors.add(localCopies.get(successor));
                    }
                }
            }
            Pair<S,List<S>> localCopy = localCopies.get(state);
            if(badState){
                //TODO: Should I add the local copy or the real state?
                badStates.add(localCopy);
            }else{
                Set<Pair<S,List<S>>> controllableSuccessors = new HashSet<>();
                for(Pair<S, List<S>> successor: game.getControllableSuccessors(state)){
                    if(scc.contains(successor) && !successor.equals(initial)){
                        controllableSuccessors.add(localCopies.get(successor));
                    }
                }

                for(Pair<S, List<S>> controllableSuccessor: controllableSuccessors){
                    copy.addControllableSuccessor(localCopy, controllableSuccessor);
                }
                for(Pair<S, List<S>> uncontrollableSuccessor: uncontrollableSuccessors){
                    copy.addUncontrollableSuccessor(localCopy, uncontrollableSuccessor);
                }

            }

        }
        return copy;
    }

    private void  updateGame(UpdatableStateBasedGame<Pair<S, List<S>>> game, Game<Pair<S, List<S>>> subGame){
        //TODO: Ver que pasa con el estado inicial de esto...
        game.addStates(subGame.getStates());
        for(Pair<S, List<S>> state: subGame.getStates()){
            for(Pair<S, List<S>> successor : subGame.getControllableSuccessors(state)){
                game.addControllableSuccessor(state, successor);
            }
            for(Pair<S, List<S>> successor : subGame.getUncontrollableSuccessors(state)){
                game.addUncontrollableSuccessor(state, successor);
            }
        }
    }

    private Pair<S, List<S>> getCopy(Pair<S, List<S>> node, Pair<S, List<S>> inState){
        List<S> id = new ArrayList<>();
        id.addAll(node.getSecond());
        id.add(inState.getFirst());
        return new Pair<S, List<S>>(node.getFirst(),id);
    }

    private void addCopy(Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> copies, Pair<S, List<S>> node, Pair<S, List<S>>  copy){
        if(copies.containsKey(node)){
            copies.get(node).add(copy);
        }else{
            Set<Pair<S, List<S>>> newCopies = new HashSet<Pair<S, List<S>>>();
            newCopies.add(copy);
            copies.put(node,newCopies);
        }
    }

    public Pair<Set<Pair<S, List<S>>>,Set<Pair<S, List<S>>>> findInOutStates(Set<Pair<S, List<S>>> scc, Game<Pair<S, List<S>>> game){
        Set<Pair<S, List<S>>> inStates = new HashSet<Pair<S, List<S>>>();
        Set<Pair<S, List<S>>> outStates = new HashSet<Pair<S, List<S>>>();
        for (Pair<S, List<S>> node : scc){
            //TODO: Change to an implementation where predecessors are the real predecessors.
            if (!scc.containsAll(game.getPredecessors(node)) || game.getInitialStates().contains(node)){
                inStates.add(node);
            }
            if (!scc.containsAll(game.getSuccessors(node))){
                outStates.add(node);
            }
        }
        return new Pair<Set<Pair<S, List<S>>>,Set<Pair<S, List<S>>>>(inStates,outStates);
    }

    public boolean isSimple(Set<?> scc){
        return scc.size()==1;
    }

    public Set<Pair<S, List<S>>> getOutsidersCopies(Pair<S, List<S>> node, Game<Pair<S, List<S>>> game, Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> copies, Set<Pair<S, List<S>>> scc){
        Set<Pair<S, List<S>>> result = new HashSet<Pair<S, List<S>>>();
        for (Pair<S, List<S>> succ : game.getSuccessors(node)){
            if (!scc.contains(succ)){
                result.add(mostSpecific(succ, copies));
            }
        }
        return result;
    }

    public Pair<S, List<S>> mostSpecific(Pair<S, List<S>> node, Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> copies ){
        //TODO: Revisar este código... se tiene que poder hacer más prolijo el tema de ver cuál es el más específico.
       Pair<S, List<S>> result = null;
        int count = -1;
        for(Pair<S, List<S>> copy: copies.get(node)){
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

    public void addCopies(Map<Pair<S, List<S>>,Set<Pair<S, List<S>>>> copies, Pair<S, List<S>> node, Set<Pair<S, List<S>>> newCopies ){
        for(Pair<S, List<S>> copy: newCopies){
            addCopy(copies,node, copy);
        }
    }
}
