package MTSExploration.Strategy;

import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

import javax.websocket.Decoder;
import java.util.*;

public class NewActionStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;
    private String[] trace;
    private int traceIdx;

    public NewActionStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal)
    {
        this.knowledge = knowledge;
    }

    public Set<String> chooseControllableActions(Set<String> availableControllableActions, ArrayList<String> currentTrace) {
        Set<String> executedActions = this.knowledge.getExecutedActionsFromCurrentState();

        Set<String> notYetExecuted = new HashSet<>(availableControllableActions);
        notYetExecuted.removeIf(a -> executedActions.contains(a));
        //If there is an available action that hasn't been executed before, choose that one. If not, choose the first available one
        if(!notYetExecuted.isEmpty())
            return notYetExecuted;
        else {
            //Hago BFS hasta encontrar un estado con una accion no ejecutada

            //a FIFO open_set
            Queue<Long> open_set = new LinkedList<>();
            //an empty set to maintain visited nodes
            Set<Long> closed_set = new HashSet<>();
            //a dictionary to maintain meta information (used for path formation)
            Map<Long, Pair<Long, String>> meta = new HashMap<>(); //state -> (parent state, action to reach child)

            MTS<Long, String> mts = knowledge.composeFromInitialState();
            //Llegar al estado actual
            int i = 0;
            Long state = mts.getInitialState();
            while (i < currentTrace.size()) {
                String action = currentTrace.get(i);
                BinaryRelation<String, Long> transitions = mts.getTransitions(state, MTS.TransitionType.REQUIRED);
                Set<Long> states = transitions.getImage(action);
                for (Iterator<Long> iterator = states.iterator(); iterator.hasNext(); ) {
                    state = iterator.next();
                    i++;
                }
            }

            //initialize
            Long root = state;
            meta.put(root, null);
            open_set.add(root);
            //For each node on the current level expand and process, if no children (leaf, then unwind)
            while (!open_set.isEmpty()) {
                Long subtree_root = open_set.poll();
                //Si llegue a un estado de la nube, no tiene sentido seguir.
                //Como a esta altura la respuesta es SOME, tiene que haber alguna accion no explorada
                if(isCloudState(subtree_root))
                    continue;
                //We found the node we wanted so stop and emit a path.
                if(hasNewAction(subtree_root)) {
                    String returnAction = getFirstActionInPath(subtree_root, meta);
                    Set<String> set = new HashSet<>();
                    set.add(returnAction);
                    return set;
                }
                //For each child of the current tree process
                BinaryRelation<String, Long> transitions = mts.getTransitions(subtree_root, MTS.TransitionType.REQUIRED);
                for(Iterator<Pair<String, Long>> it = transitions.iterator(); it.hasNext();)
                {
                    Pair<String, Long> transition = it.next();
                    //The node has already been processed, so skip over it
                    if(closed_set.contains(transition.getSecond()))
                        continue;
                    else
                    {
                        //The child is not enqueued to be processed, so enqueue this level of children to be expanded
                        if(!open_set.contains(transition.getSecond()))
                        {
                            //create metadata for these nodes
                            meta.put(transition.getSecond(), new Pair(subtree_root, transition.getFirst()) );
                            //enqueue these nodes
                            open_set.add(transition.getSecond());
                        }
                    }
                }
                //We finished processing the root of this subtree, so add it to the closed set
                closed_set.add(subtree_root);
            }
        }

        throw new RuntimeException("No hay acciones que no hayan sido ejecutadas pero el paso de exploracion me dio SOME");
    }


    private boolean hasNewAction(Long state)
    {

        return false;
    }

    private String getFirstActionInPath(Long state, Map<Long, Pair<Long, String>> meta)
    {
                /*
                #Produce a backtrace of the actions taken to find the goal node, using the recorded meta dictionary
        def construct_path(state, meta):
          action_list = list()

          while True:
            row = meta[state]
            if len(row) == 2:
              state = row[0]
              action = row[1]
              action_list.append(action)
            else:
              break

          action_list.reverse()
          return action_list
             */

        return "";
    }

    private boolean isCloudState(Long state)
    {
        //TODO: ver como hacer esto, porque como estoy tomando un estado de la composicion, no es tan facil
        return false;
    }



}
