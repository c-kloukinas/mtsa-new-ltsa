'''
Created on Nov 21, 2016

@author: mariano
'''
from counterstrategy_computer import CounterstrategyComputer
from path_finder import PathFinder
from automaton import Automaton, Transition, Action
from bddwrap import BDD
from countertrace_finder import CountertraceFinder

class CounterStrategyAutomaton(object):



    def __init__(self, original_automaton, utils):
        self._original_automaton = original_automaton
        self._original_automaton_transitions = original_automaton.get_transitions()
        self._utils = utils
        self._tmp_nodes = []
        
        
    def get_counterstrategy_automaton2(self):
        
        counter = CounterstrategyComputer(self._utils)
        (Z, z_array, y_array, x_array) = counter.winm_env(True)
        #counterstrategy = counter.strategy_env_fast(z_array, y_array, x_array)
        counterstrategy = counter.strategy_env(z_array, y_array, x_array)

        good_env_init = ((~self._utils.sys_init) + Z).forall(self._utils.present_out_var_cube)

        self._utils.env_init *= good_env_init                
        

        # 100 means, that the computation is aborted if 100 states are
        # exceeded in the graph:
        #path_finder = PathFinder(self._utils, counterstrategy, z_array, trace, 100)
        # False means that the graph shoule not be deleted after it was written
        # to the file (we need it in the game).
        #success = path_finder.write_graphs("./game_data/graph", False)        
        
          
        counterstrategy_automaton   = Automaton("CounterStrategy", self._original_automaton.get_actions(), 0)      

        return counterstrategy_automaton
    
    def _get_action_signal(self, action_name):
        for state_signal in self._utils.output_vars:
            if state_signal.name == action_name:
                return state_signal
        for state_signal in self._utils.input_vars:
            if state_signal.name == action_name:
                return state_signal            
        return None    
          
    def compute_automaton(self):
        counter = CounterstrategyComputer(self._utils)
        (Z, z_array, y_array, x_array) = counter.winm_env(True)


        print "Calculating the counterstrategy ..."
        counterstrategy = counter.strategy_env_fast(z_array, y_array, x_array)

        self._utils.secure_transition_relations();

        countertracefinder = CountertraceFinder(self._utils)
        countertrace = countertracefinder.compute_countertrace(counterstrategy)
        #if not countertrace == None:
        #    countertracefinder.print_trace(countertrace)
        path_finder = PathFinder(self._utils, counterstrategy, z_array, countertrace)
        
        counterstrategy_automaton   = Automaton("CounterStrategy", self._original_automaton.get_actions(), 0)        
       
        # we start in the initial state:
        current_state = self._utils.init_ix_jx

        # The method _add_nodes_recursivly works recursively, so it also adds
        # the successors (and their successors) to the graph as well:
        step_count = 0
        self._add_nodes_recursivly(current_state, None, 0, counterstrategy, countertrace, counterstrategy_automaton)
        
        self._process_states(counterstrategy_automaton)
        
        return counterstrategy_automaton


    def _process_states(self, automaton):

        for i in xrange(0, len(self._tmp_nodes)):
            state = self._tmp_nodes[i]
            for action in self._original_automaton.get_actions():
                action_signal = self._get_action_signal(action.name).ps
                if(state.bdd * action_signal != BDD.ZERO(self._utils.dd_mgr)):
                    for succ in state.successors:
                        j = self._tmp_nodes.index(succ)
                        if not automaton.has_state(i):
                            automaton.add_state(i)
                        if not automaton.has_outgoing_label(i, action):
                            if not automaton.has_state(j):
                                automaton.add_state(j)
                            automaton.add_transition(i, action, j)


    def _add_nodes_recursivly(self, current_state, parent_node, step_count, counterstrategy, countertrace, automaton):

        # A concrete next input is chosen either according to the
        # counterstrategy or according to the countertrace:
        next_input = self._utils.get_next_inputs(current_state, \
                                                  step_count, \
                                                  counterstrategy, \
                                                  countertrace)

        # Choose the next jx variables (rho2 may allow more than one):
        for jx_var in self._utils.jx_variables:
            (v, next_input) = self._utils.choose_val(next_input, jx_var, True)

        # We also need to find out the next input value, since we store this
        # value in the graph node. This is necessary for the following
        # reason: If a graph is computed from a countertrace (and not just
        # from a counterstrategy) the next input might be different from the
        # same state depending on the step count. We have to draw different
        # graph nodes for equal states with different next inputs.
        input_only = self._utils.keep_only_next_inputs(next_input)

        # Adding the state as a node to the graph:
        # _add_state returns continue_recursion=0 if the state was already
        # added. We can abort the recursion in this case, since all
        # successors have already been added as well:
        (current_node, continue_recursion) = \
                    self._add_state(current_state, parent_node, automaton, input_only)
        if not continue_recursion:
            return True

        # computing all possible next outputs:
        possible_next_outputs = next_input * self._utils.sys_trans
        
        # compute all possibilities of output vars, where we have a choice:
        next_states = self._compute_possible_next_states(possible_next_outputs)

        # add all successor states recursively to the graph:
        for next in next_states:
            succ = self._add_nodes_recursivly(next, current_node, step_count+1, counterstrategy, countertrace, automaton)
            if not succ:
                return False
        return True        
    
    def _add_state(self, state_bdd, parent_node, automaton, next_input):
        if not parent_node:
            # This is the initial state, all other states have a parent
            state_node = CounterStrategyNode(state_bdd, next_input)
            self._tmp_nodes.append(state_node)
            return (state_node, True)        
        # Check if the state was already added to the graph
        for state_node in self._tmp_nodes:
            if state_bdd == state_node.bdd and \
               next_input == state_node.next_input:
                # If the state was already added to the graph, we just have to
                # add it as successor of the parent:
                state_node.add_predecessor(parent_node)
                parent_node.add_successor(state_node)
                return (state_node, False)

        # If we are here, the state was not already added to the graph. We
        # have to create a new graph node:
        state_node = CounterStrategyNode(state_bdd, next_input)
        state_node.add_predecessor(parent_node)
        parent_node.add_successor(state_node)
        self._tmp_nodes.append(state_node)
        return (state_node, True)    
    
    def _compute_possible_next_states(self, possible_next_states):
        """
        Computes all possible successor states.

        Given a bdd that contains all possible next states, this method
        returns a list of bdds, each representing one successor state.

        @param possible_next_states: A bdd where all present variables
               are fixed as well as all next input variables. The only
               choices are in the next output variables.
        @type possible_next_states: L{BDD}
        @return: A list of bdds representing all possible next states.
        @rtype: list<L{BDD}>
        """

        minterms = self._compute_output_minterms(possible_next_states)
        next_states = []
        for minterm in minterms:
            state = self._utils.swap_present_next(minterm)
            state = self._utils.keep_only_present(state)
            if (state * self._utils.sys_trans).isNotZero():
                next_states.append(state)
        return next_states
        

    def _compute_output_minterms(self, bdd):
        """
        Computes the minterms of a bdd with respect to relevant next outputs.

        This method computes and returns the minterms of a bdd with
        respect to the next output variables. It works recursively: All
        relevant outputs are examined. If a variable can be True and False
        the algorithm is called recursivly with the bdd where the variable
        is True and False respecitvely. The results are then merged.

        @param bdd: The bdd for which the minterms should be computed.
        @type bdd: L{BDD}
        @return: All minterms of the bdd with respect to relevant next
                 outputs.
        @rtype: list<L{BDD}>
        """

        if bdd.isZero():
            # One of the trivial cases where the recursion stops:
            return []

        for var in self._utils.relevant_out_vars:
            (can_be_1, can_be_0) = self._utils.get_val(bdd, var, True)
            if can_be_1 and can_be_0:
                # recursive call where the variable is False:
                list_f = self._compute_output_minterms(bdd * (~var.ns))

                # recursive call where the variable is True:
                list_t = self._compute_output_minterms(bdd * var.ns)
                list_f.extend(list_t)
                return list_f

        # The other trivial case where the recursion stops:
        return [bdd] 
    
    
class CounterStrategyNode:
    def __init__(self, bdd, next_input):
        self.bdd = bdd 
        self.next_input = next_input  
        self.successors = []
        self.predecessors = []
        
    def add_predecessor(self, state):
        self.predecessors.append(state)
        
    def add_successor(self, state):
        self.successors.append(state)
        