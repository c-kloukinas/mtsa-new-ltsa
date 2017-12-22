package MTSSynthesis.controller.gr.time;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.model.Arena;
import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGameBuilder;
import MTSSynthesis.controller.gr.time.reachability.UpdatableStateBasedGame;
import MTSSynthesis.controller.gr.time.utils.StronglyConnectedComponentsFinder;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import com.google.common.collect.Sets;

import java.lang.reflect.Array;
import java.util.*;

/**
 * Created by ezecastellano on 11/2/16.
 */
public class UniversalControllerBuilder<S> {
    Game<HistoryNode<S>> res;
    Set<HistoryNode<S>> badStates;
    StronglyConnectedComponentsFinder<S> sccf;
    private static boolean logging = false;
    public UniversalControllerBuilder(){
        sccf = new StronglyConnectedComponentsFinder<>();
        gameBuilder = new ReachabilityGameBuilder<>(false);
    }

    public Strategy<S, Integer> buildStrategy() {
        Map<S, Integer> currentMemory = new HashMap<>();
        Map<HistoryNode<S>, StrategyState<S,Integer>> strategyStates = new HashMap<>();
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
        private Long scc_id;
        private S node;

        public HistoryNode(S node, Long scc_id){
            this.node = node;
            this.scc_id = scc_id;
            idh++;
            log.add(this);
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

            return this.node.equals(other.node) && this.scc_id.equals(other.scc_id);
        }

        @Override
        public int hashCode() {
            return ((31 + node.hashCode()) * 31 + scc_id.hashCode());
        }

        @Override
        public String toString() {
            return new StringBuilder().append("<").append(node.toString()).append(",").append(idMemory.get(scc_id).toString()).append(">").toString();
        }
    }

    public Game<HistoryNode<S>> unrollIntoDAG(ReachabilityGame<S> game) {
        idh = 0;
        log = new ArrayList<>();
        if(logging) {
            System.out.println("Original: ");
            System.out.println(game.toString());

            Double uncontrollable = 0.0;
            Double controllable = 0.0;
            Integer uStates = 0;
            for(S state: game.getStates()){
                uncontrollable+=game.getUncontrollableSuccessors(state).size();
                controllable+=game.getControllableSuccessors(state).size();
                uStates+=game.getUncontrollableSuccessors(state).isEmpty()?0:1;
            }

            ChannelManager.getInstance().outln(MessageType.LOG, "Winning Region: " + game.getStates().size() +
                    " \n Avg. Successors: " + (uncontrollable+controllable)/game.getStates().size() +
                    " \n Avg. Ctrl. Successors: " + (controllable)/game.getStates().size() +
                    " \n Avg. Unc. Successors: " + (uncontrollable)/game.getStates().size() +
                    " \n Uncontrollable States: "  + uStates);
        }
        badStates = new HashSet<>();
        res = iterativeUnroll(game);
        ChannelManager.getInstance().outln(MessageType.DEBUG, "Nodes created: " + idh +
        "\n Nodes detail: " + log.toString() + "\n Result: " + res.toString());
        for(HistoryNode<S> state : res.getStates()){
            if(res.getControllableSuccessors(state).isEmpty() && res.getUncontrollableSuccessors(state).isEmpty() && !game.getGoal().getFinalStates().contains(state.getFirst())){
                badStates.add(state);
            }
        }
        ChannelManager.getInstance().outln(MessageType.DEBUG, "Number of bad states before propagation: " + badStates.size());
        propagateBadState();
        ChannelManager.getInstance().outln(MessageType.DEBUG, "Number of bad states after propagation" + badStates.size());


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
        private Set<S> globalOutStates;
        private Set<S> sccOutStates;
        private Set<S> scc;
        private SCCParent<S> parent;
        private Map<S, Set<SCCLevel<S>>> successors;
        private Map<S,ElementSubSCC<S>> elements;
        private Sets.SetView<S> outStates;

        public SCCLevel(Set<S> outStates, Set<S> scc,  SCCParent<S> parent, Set<S> globalFinalStates){
            this.sccOutStates = outStates;
            this.globalOutStates = new HashSet<S>();
            for(S node: globalFinalStates){
                if(scc.contains(node)){
                    this.globalOutStates.add(node);
                }
            }
            this.scc = scc;
            this.parent = parent;
            this.elements = new HashMap<>();
            this.outStates = Sets.union(this.globalOutStates,this.sccOutStates);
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
        private HistoryNode<S> localCopy;
        private Set<S> memory;


        private ElementSubSCC(S initial, SCCLevel<S> level, Set<S> memory) {
            this.localCopy = null;
            this.initial = initial;
            this.visited = false;
            this.level = level;
            this.level.addElement(this);
            this.subElements = null;
            this.memory = memory;
        }

        public void setLocalCopy(HistoryNode<S> copy) {
            this.localCopy = copy;
        }

        public Set<HistoryNode<S>> getLevelSuccesors(S node, Game<S> original){
            Set<HistoryNode<S>> result =  new HashSet<>();
            if(this.level.successors.get(node) != null){
                for(SCCLevel<S> level: this.level.successors.get(node)){
                    for (S succ : original.getSuccessors(node)){
                        addCopy(result, level, succ);
                    }
                }
            }
            return result;
        }

        public Set<S> getMemory() {
            return memory;
        }

        private void addCopy(Set<HistoryNode<S>> result, SCCLevel<S> level, S succ) {
            if (!this.level.scc.contains(succ)){
                ElementSubSCC<S> succesorElement = level.elements.get(succ);
                if(succesorElement != null){
                    boolean stop = false;
                    while(succesorElement.localCopy == null && !stop){
                        stop = true;
                        if(succesorElement.subElements !=null){
                            for(SCCLevel<S> sccLevels: succesorElement.getSubElements().getSccLevels()){
                                if(sccLevels.scc.contains(succ)){
                                    succesorElement = sccLevels.elements.get(succ);
                                    stop = false;
                                    break;
                                }
                            }
                        }
                    }
                    if(!stop){
                        result.add(succesorElement.localCopy);
                    }
                }
            }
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
        public Set<S> getGlobalOutStates() {
            return level.globalOutStates;
        }
        public Set<S> getSCCOutStates() {
            return level.sccOutStates;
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
        private SCCParent(){
            this.copies = new HashMap<S,Set<HistoryNode<S>>>();
            this.sccLevels = new ArrayList<SCCLevel<S>>();
        }

        public Map<S, Set<HistoryNode<S>>> getCopies() {
            return copies;
        }

        public void addSCCLevel(SCCLevel<S> sccLevel) {
            this.sccLevels.add(sccLevel);
        }

        public List<SCCLevel<S>> getSccLevels() {
            return sccLevels;
        }
    }

    private  ReachabilityGameBuilder<S> gameBuilder;

    public Game<HistoryNode<S>> iterativeUnroll(ReachabilityGame<S> original) {
        memoryId = new HashMap<>();
        idMemory = new HashMap<>();
        memoryNumber = 0L;
        Stack<ElementSubSCC<S>> pending = new Stack<>();
        List<Set<S>> mainSCCS = sccf.getStronglyConnectedComponents(original);
        UpdatableStateBasedGame<HistoryNode<S>> finalResult =  new UpdatableStateBasedGame<HistoryNode<S>>();
        ReachabilityGame<S> subGame;// = new GameSCCView<S>(original);

        memoryId.put(new HashSet<S>(), memoryNumber);
        idMemory.put(memoryNumber, new HashSet<S>());
        addToPending(original, pending, mainSCCS, original.getGoal().getFinalStates(), new HashSet<S>());

        if(original.getStates().size() != mainSCCS.size()){
            ChannelManager.getInstance().outln(MessageType.REPORT, "The plant is not a DAG");
        }else{
            ChannelManager.getInstance().outln(MessageType.REPORT, "The plant is a DAG");
        }

        while(!pending.isEmpty()){

            ChannelManager.getInstance().out(MessageType.DEBUG, "Stack size: " + pending.size());

            ElementSubSCC<S> element = pending.pop();

            if(element.isVisited()){
                Map<S,Set<HistoryNode<S>>> recursiveCopies = element.getSubElements().getCopies();
                addRecursiveSubGraphToResult(original, finalResult, recursiveCopies, element);
            }else{
                element.setVisited();
                if (!isSimple(element)){
                    Set<S> initialStates = new HashSet<>();
                    initialStates.add(element.getInitial());
                    subGame = gameBuilder.buildReachabilityGame(original,element.getOutStates(),element.getScc(),initialStates);
                    if(!Sets.intersection(subGame.getStates(), element.getOutStates()).isEmpty()){
                        List<Set<S>> sccs = sccf.getStronglyConnectedComponents(subGame);
                        if(sccs.size()!=subGame.getStates().size()){
                            pending.push(element);
                            SCCParent<S> recursiveElement = addToPending(subGame, pending, sccs, subGame.getGoal().getFinalStates(), element.getMemory());
                            element.setSubElement(recursiveElement);
                        }else{
                            addTopologicalSortedToResult(original, finalResult, subGame, element);
                        }
                    }
                }else{
                    addSimpleSCCtoResult(original, finalResult, element.getInitial(),  element);
                }
            }
        }

        ChannelManager.getInstance().out(MessageType.DEBUG, finalResult.toString());

        return finalResult;
    }

    private Map<Set<S>, Long> memoryId;
    private Map<Long, Set<S>> idMemory;
    private Long memoryNumber;
    Long getMemoryId(Set<S> id){
        if(!memoryId.containsKey(id)){
            memoryNumber++;
            idMemory.put(memoryNumber,id);
            memoryId.put(id,memoryNumber);
        }
        return memoryId.get(id);
    }


    private SCCParent<S> addToPending(Arena<S> game, Stack<ElementSubSCC<S>> pending, List<Set<S>>  sccs, Set<S> finalStates,  Set<S> memory) {
        SCCParent<S> parent = new SCCParent<S>();
        Map<S, Set<SCCLevel<S>>> predecessors = new HashMap<>();
        for(int i = sccs.size()-1; i>=0; i--){
            Set<S> scc = sccs.get(i);
            Pair<Set<S>,Set<S>> inOutNodes = findInOutStates(scc, game);
            SCCLevel<S> level = new SCCLevel<S>(inOutNodes.getSecond(), scc, parent, finalStates);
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
            boolean needMemory = inOutNodes.getFirst().size()>1;
            for(S initial :  inOutNodes.getFirst()){
                ElementSubSCC<S> element;
                if(needMemory){
                    Set<S> extendedMemory = new HashSet<>(memory);
                    extendedMemory.add(initial);
                    element = new ElementSubSCC<S>(initial, level, extendedMemory);
                }else{
                    element = new ElementSubSCC<S>(initial, level, memory);
                }
                pending.push(element);
            }
        }
        return parent;
    }

    private void addRecursiveSubGraphToResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result,  Map<S, Set<HistoryNode<S>>> recursiveCopies, ElementSubSCC<S> element) {
        //Since the finalStates includes if it was a finalState in an upper level, I think it is only necessary to iterate the set of finalstates.
        for(S node : element.getGlobalOutStates()){
            //@ezecastellano: If the node is not reachable in the recursive call it is not going to have copies.
            if(recursiveCopies.get(node) != null){
                addCopies(node, element.getCopies(), recursiveCopies.get(node));
            }
        }
        for (S finalNode : element.getSCCOutStates()){
            //A final node might not have a copy if it has an uncontrollable loop back to the initial state.
            if(recursiveCopies.get(finalNode) != null){
                for(HistoryNode<S> subCopy : recursiveCopies.get(finalNode)){
                    Set<HistoryNode<S>> outsiders = getOutsiders(original, element, finalNode);
                    addOutsiders(original, result, subCopy, outsiders);
                }
            }
        }
    }

    private Set<HistoryNode<S>> getOutsiders(ReachabilityGame<S> original, ElementSubSCC<S> element, S finalNode) {
        Set<HistoryNode<S>> newOutsiders = element.getLevelSuccesors(finalNode,original);
        return newOutsiders;
    }

    private void addTopologicalSortedToResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, Arena<S> subGame, ElementSubSCC<S> element) {
        Map<S, HistoryNode<S>> localCopies = new HashMap<>();
        //Add the nodes to the result.
        for(S state: subGame.getStates()){
            HistoryNode<S> copy = getCopy(element.getOutStates(), state, element.getInitial(), element.getMemory());
            result.addState(copy);
            localCopies.put(state, copy);
        }
        element.setLocalCopy(localCopies.get(element.getInitial()));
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
        for(S  finalNode : element.getSCCOutStates()){
            if(subGame.getStates().contains(finalNode)){
                Set<HistoryNode<S>> outsiders = getOutsiders(original, element, finalNode);
                addOutsiders(original, result,localCopies.get(finalNode), outsiders);
            }
        }
        //Add
        for(S globalFinalNode: element.getGlobalOutStates()){
            if(subGame.getStates().contains(globalFinalNode)) {
                addCopy(globalFinalNode, element.getCopies(), localCopies.get(globalFinalNode));
            }
        }
    }

    private HistoryNode<S> getCopy(Set<S> finalStates, S node, S initial, Set<S> memory) {
        boolean initialCondition =  node.equals(initial);
        boolean finalCondition = finalStates.contains(node) && !finalStates.contains(initial);
        if ((!memory.isEmpty() && memory.contains(initial)) && (initialCondition || finalCondition )){
            Set<S> reducedMemory  =  new HashSet<>(memory);
            reducedMemory.remove(initial);
            return new HistoryNode<S>(node,getMemoryId(reducedMemory));
        }else{
          return new HistoryNode<S>(node,getMemoryId(memory));
        }
    }

    private void  addSimpleSCCtoResult(ReachabilityGame<S> original, UpdatableStateBasedGame<HistoryNode<S>> result, S node, ElementSubSCC<S> element ) {
        HistoryNode<S> copy = getCopy(element.getOutStates(), node, element.getInitial(), element.memory);
        if(element.getGlobalOutStates().contains(node)){
            addCopy(node, element.getCopies(), copy);
        }
        element.setLocalCopy(copy);
        Set<HistoryNode<S>> outsiders =  getOutsiders(original, element, node);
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
        return element.getScc().size()==1 || (element.getOutStates().size()==1 && element.getOutStates().contains(element.getInitial()));
    }

    public void addCopies(S node, Map<S,Set<HistoryNode<S>>> copies, Set<HistoryNode<S>> newCopies){
        if(!copies.containsKey(node)){
            copies.put(node,new HashSet<HistoryNode<S>>());
        }
        copies.get(node).addAll(newCopies);
    }

    private void addCopy(S node, Map<S,Set<HistoryNode<S>>> copies, HistoryNode<S> copy){
        if(!copies.containsKey(node)){
            copies.put(node,new HashSet<HistoryNode<S>>());
        }
        copies.get(node).add(copy);
    }
}
