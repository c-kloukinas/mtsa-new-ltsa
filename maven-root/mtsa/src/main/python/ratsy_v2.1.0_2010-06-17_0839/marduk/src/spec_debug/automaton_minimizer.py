from automaton_explorer import AutomatonExplorer, AutomatonDFSExplorer, SimpleAutomatonBinaryExplorer, DeltaDebuggingExplorer
from automaton import Automaton
from counterstrategy_computer import CounterstrategyComputer
from bddwrap import BDD
from nusmv import game
from nusmv import cmd
from nusmv import prop
from nusmv.game import bddfsm
from nusmv import dd
from nusmv.enc import bdd
from nusmv import node
from nusmv import enc

class AutomatonMinimizer:

    def __init__(self, target, utils, fsp_destination, log_destination, use_DD_only):
        self._target = target
        self._utils = utils
        self._fsp_destination = fsp_destination
        self._log_destination = log_destination
        self._use_DD_only = use_DD_only
        self._transitions_to_indexes = target._splitter.get_transitions_indexes(target._splitter.get_first_automaton_name())
        
        self._original_automaton = self.create_automaton_from_splitter(target._splitter)
        self._original_automaton_transitions = self._original_automaton.get_transitions()
        self._automaton_explorer = SimpleAutomatonBinaryExplorer(self._original_automaton)
        self._dd_explorer = DeltaDebuggingExplorer(self._original_automaton.clone(), target)
        
        self._explored_automata = {}
    
    def _get_action_signal(self, action_name):
        for state_signal in self._utils.output_vars:
            if state_signal.name == action_name:
                return state_signal
        for state_signal in self._utils.input_vars:
            if state_signal.name == action_name:
                return state_signal            
        return None    

    def _get_state_bdd(self, bdd):
        #shhould return the values of the s_x .ps as an obdd
        return None

    def _get_next_state_bdd(self, bdd):
        #shhould return the values of the s_x .ns as an obdd
        return None

    def _get_jx_bdd(self, bdd):
        #shhould return the values of the jx.ps as an obdd
        return None

    def _get_next_jx_int(self, bdd):
        #shhould return the values of the jx.ns as an int
        return -1

    def _compute_composed_state(self, a, b, b_max_size):
        return (a << b_max_size.bit_length() + b)
    
    def _get_counterstrategy_automaton(self):
            print "----------------- Counterstrategy ---------------"
            print "Calculating the winning region for the environment ..."
            counter = CounterstrategyComputer(self._utils)
            (Z, z_array, y_array, x_array) = counter.winm_env(True)
    
    
            print "Calculating the counterstrategy ..."
            counterstrategy = counter.strategy_env_fast(z_array, y_array, x_array)
    
            if not (self._utils.init <= Z):
                self._utils.env_init *= Z
                self._utils.sys_init *= Z
                print "  The system is realizable from some of the initial states "
                print "   but not from all. I will start the countergame in one of "
                print "   the states from which the specification cannot be "
                print "   implemented."

            counterstrategy_automaton   = Automaton("CounterStrategy", self._original_automaton.get_actions(), 0)
            
            n = len(z_array)
            
            for i in xrange(0, n):
                for t in self._original_automaton_transitions:
                    s_i_obdd = self._get_state_obdd(t.from_state)
                    s_j_obdd = self._get_state_obdd(t.to_state)
                    jx_obdd = self._get_jx_obdd(i)
                    action_signal = self._get_action_signal(t.action.name)
                    check_bdd =  BDD.ONE(self._utils.dd_mgr)
                    check_bdd *= action_signal.ps
                    check_bdd *= s_i_obdd
                    check_bdd *= jx_obdd
                    
                    base_bdd = counterstrategy.copy()
                    base_bdd //= check_bdd
                    
                    next_state = self._get_next_state_bdd(base_bdd)
                    
                    if next_state == t.to_state:
                        next_jx = self._get_next_jx_int(base_bdd)
                        counter_from_state = self._compute_composed_state(t.from_state, i, n)
                        counter_to_state = self._compute_composed_state(t.to_state, next_jx, n)
                        if not counterstrategy_automaton.contains_state(counter_from_state):
                            counterstrategy_automaton.add_state(counter_from_state)
                        if not counterstrategy_automaton.contains_state(counter_to_state):
                            counterstrategy_automaton.add_state(counter_to_state)
                        counterstrategy_automaton.add_transition(counter_from_state, t.action, counter_to_state)                            
    
            return counterstrategy_automaton    
  
    
    def get_next_automaton(self):
        if not self.decrement():
            print 'No other automaton could be produced'
            return self._original_automaton
        
        new_automaton = self._original_automaton.clone()
        
        transitions_to_remove = []
        
        for i in xrange(len(self.binary_key) - 1, -1, -1):
            if self.binary_key[i] == False:
                transitions_to_remove.append(self.transitions_to_check[i])
          
        for t in transitions_to_remove:
            new_automaton.remove_transition(t.from_state, t.action, t.to_state)
            
        new_automaton.legal_nonrealizable_reduction(self._original_automaton)
        new_automaton.remove_unreachable_states()
        
        return new_automaton    
    
    def create_automaton_from_splitter(self, spec_splitter):
        actions = spec_splitter.get_actions()
        automaton_name = spec_splitter.get_first_automaton_name()
        automaton_states = spec_splitter.get_all_states(automaton_name)
        automaton_transitions = spec_splitter.get_transitions_list(automaton_name)
        self._transitions_to_indexes = spec_splitter.get_transitions_indexes(automaton_name)
        automaton_actions = spec_splitter.get_actions()
        
        automaton = Automaton("A", automaton_actions, 0)
        
        for s in automaton_states:
            automaton.add_state(s)
            
        for t in automaton_transitions:
            automaton.add_transition(t.from_state, t.action, t.to_state)
        
        return automaton
    
    def start(self):
        candidate_automata = []
        non_realizable_automata = []
        
        #append the original automaton just in case there's no possible reduction
        non_realizable_automata.append(self._original_automaton)
        
        checks = 0
        
        automata_str = ""        
        
        if not self._use_DD_only:
            while self._automaton_explorer.has_next():
                candidate_automaton = self._automaton_explorer.get_next_automaton()
                checks += 1
                key = self._automaton_explorer.get_automaton_key(candidate_automaton)
                
                if not self._explored_automata.has_key(key) and len(candidate_automaton.get_transitions()) > 0:
                    self._explored_automata[key] = True
    
                    original_elems_to_minimize = self._target.get_elements_to_minimize()
                    
                    candidate_automaton_transitions = candidate_automaton.get_transitions()
                    
                    indexes_to_remove = []
                    
                    
                    for i in xrange(0, len(self._original_automaton_transitions)):
                        t = self._original_automaton_transitions[i]
                        if not t in candidate_automaton_transitions:
                            indexes_to_remove.append(self._transitions_to_indexes[t])
                            
                    elems_to_minimize = []
    
                                      
                    to_remove_str = "Indexes to remove : "
                    for e in indexes_to_remove:
                        to_remove_str += str(e) + ","
                    
                    #print candidate_automaton.to_fsp()
                    #print "remove" + str(indexes_to_remove)                
                            
                    for e in original_elems_to_minimize:
                        if not e in indexes_to_remove:
                            elems_to_minimize.append(e) 
                    
                    if not self._target.test(elems_to_minimize, 2):
                        non_realizable_automata.append(candidate_automaton)
                        #print "keep" + str(elems_to_minimize)
    
                        #print candidate_automaton.to_fsp()
                        #print "UNREALIZABLE"
                    #else:
                        #print "REALIZABLE"
                        
                    candidate_automata.append(candidate_automaton)
    
    
    
            candidates_to_remove = []
            
            for i in xrange(0, len(non_realizable_automata)):
                for j in xrange(0, len(non_realizable_automata)):
                    if not i == j:
                        if self._automaton_explorer.is_less_than(non_realizable_automata[i], non_realizable_automata[j]):
                            candidates_to_remove.append(non_realizable_automata[i])
                            break
                            
            for candidate_to_remove in candidates_to_remove:
                non_realizable_automata.remove(candidate_to_remove)
                        
                
            print "\n---\ndone checking, printing " + str(len(candidate_automata)) +  \
            " candidates after " + str(checks) + " checks\n---\n"
                
                
            #for automaton in candidate_automata:
            #    print automaton.to_fsp()        
            
            #print "\n---\n non realizable automata\n---\n"
            
            first_automaton = True
            i = 1
                
    
            for automaton in non_realizable_automata:
                automaton.name = "Conflict_" + str(i)
                i+= 1
                if first_automaton:
                    automata_str += automaton.to_fsp(True)
                    first_automaton = False
                else:
                    automata_str += automaton.to_fsp(False)
                
                
        #Delta Debugging single check

        candidate_automaton = self._dd_explorer.get_next_automaton()
        candidate_automaton.name = "DD_result"
        automata_str += candidate_automaton.to_fsp(False)            
                   
        self._dfs_explorer = AutomatonDFSExplorer(candidate_automaton.clone(), self._target)                   
        candidate_automaton = self._dfs_explorer.get_next_automaton()
        candidate_automaton.name = "DD_DFS_result"
        automata_str += candidate_automaton.to_fsp(False)            


        #TODO: implement this
        #candidate_automaton = self._get_counterstrategy_automaton()
        #candidate_automaton.name = "CounterStrategy"
        #automata_str += candidate_automaton.to_fsp(False)                

        diagnoses_file = open(self._fsp_destination , 'w')
        diagnoses_file.write(automata_str)
        diagnoses_file.close()    
        