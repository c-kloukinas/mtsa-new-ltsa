'''
Created on Nov 21, 2016

@author: mariano
'''
from counterstrategy_computer import CounterstrategyComputer
from path_finder import PathFinder
from automaton import Automaton
from bddwrap import BDD
from countertrace_finder import CountertraceFinder

class CounterStrategyAutomaton(object):



    def __init__(self, original_automaton, utils):
        self._original_automaton = original_automaton
        self._original_automaton_transitions = original_automaton.get_transitions()
        self._utils = utils
        
        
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

    def _get_state_bdd2(self, state, current_state):
        n = (self._original_automaton.get_states_count() - 1).bit_length()
        bits = [int(digit) for digit in bin(state)[2:]]
        bits.reverse()
        l = len(bits)
        #d = n - len(bits)
        
        #offset = n -1 - d
        
        check_bdd =  BDD.ONE(self._utils.dd_mgr)
        
        for i in xrange(0, n):
            #j = offset - i
            if i < l and bits[i] == 1:
                if current_state:
                    check_bdd *= (self._get_action_signal("env_s" + str(i)).ps)
                else:
                    check_bdd *= (self._get_action_signal("env_s" + str(i)).ns)
            else:
                if current_state:
                    check_bdd *= ~(self._get_action_signal("env_s" + str(i)).ps)
                else:
                    check_bdd *= ~(self._get_action_signal("env_s" + str(i)).ns)
        
        return check_bdd

    def _get_zero_jx_bdd(self):
        #TODO: check this
        #will restrict jx variables to 0
        check_bdd =  BDD.ONE(self._utils.dd_mgr)
        
        for i in xrange(0, len(self._utils.get_jx_variables())):
            check_bdd *= (~(self._utils.get_jx_variables()[i].ps) * ~(self._utils.get_jx_variables()[i].ns))
            #check_bdd *= ((self._utils.get_jx_variables()[i].ps) * (self._utils.get_jx_variables()[i].ns)) + (~(self._utils.get_jx_variables()[i].ps) * ~(self._utils.get_jx_variables()[i].ns)) 
            
        return check_bdd
        

    def _get_state_bdd(self, state):
        return self._get_state_bdd2(state, True)

    def _get_next_state_bdd(self, state):
        return self._get_state_bdd2(state, False)

    def _get_jx_bdd2(self, value, guarantees_count, current_jx):
        bits = [int(digit) for digit in bin(value)[2:]]
        bits.reverse()
        check_bdd =  BDD.ONE(self._utils.dd_mgr)
        
        for i in xrange(0, len(bits)):
            if i < len(bits) and bits[i] == 1:
                if current_jx:#self._utils.get_jx_variables()[i]
                    check_bdd *= (self._utils.get_jx_variables()[i].ps)
                else:
                    check_bdd *= (self._utils.get_jx_variables()[i].ns)
            else:
                if current_jx:
                    check_bdd *= ~(self._utils.get_jx_variables()[i].ps)
                else:
                    check_bdd *= ~(self._utils.get_jx_variables()[i].ns)
        
        return check_bdd        

    def _get_jx_bdd(self, value, guarantees_count):
        return self._get_jx_bdd2(value, guarantees_count, True)

    def _get_next_jx_int(self, bdd, guarantees_count):
        
        max = -1
        
        for i in xrange(0, guarantees_count):
            next_jx_bdd = self._get_jx_bdd2(i, guarantees_count, False)
            if bdd * next_jx_bdd != BDD.ZERO(self._utils.dd_mgr):
                if i > max:
                    max = i
            
        return max

    def _get_ix_bdd2(self, value, assumptions_count, current_ix):
        bits = [int(digit) for digit in bin(value)[2:]]
        bits.reverse()
        check_bdd =  BDD.ONE(self._utils.dd_mgr)
        
        for i in xrange(0, len(bits)):
            if i < len(bits) and bits[i] == 1:
                if current_ix:#self._utils.get_jx_variables()[i]
                    check_bdd *= (self._utils.get_ix_variables()[i].ps)
                else:
                    check_bdd *= (self._utils.get_ix_variables()[i].ns)
            else:
                if current_ix:
                    check_bdd *= ~(self._utils.get_ix_variables()[i].ps)
                else:
                    check_bdd *= ~(self._utils.get_ix_variables()[i].ns)
        
        return check_bdd        

    def _get_ix_bdd(self, value, assumptions_count):
        return self._get_ix_bdd2(value, assumptions_count, True)

    def _get_next_ix_int(self, bdd, assumptions_count):
        
        max = -1
        
        for i in xrange(0, assumptions_count):
            next_ix_bdd = self._get_ix_bdd2(i, assumptions_count, False)
            if bdd * next_ix_bdd != BDD.ZERO(self._utils.dd_mgr):
                if i > max:
                    max = i
            
        return max
    

    def _compute_composed_state(self, a, b, b_max_size):
        if b == None:
            b = 0
        return (((a + 1) << (b_max_size - 1).bit_length()) + b)
    
    def _compute_composed_state2(self, a, b, c, b_max_size, c_max_size):
        state = self._compute_composed_state(a, b, b_max_size)
        return self._compute_composed_state(state, c, c_max_size)

    
    def get_counterstrategy_automaton(self):
            print "----------------- Counterstrategy ---------------"
            print "Calculating the winning region for the environment ..."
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
            #success = path_finder.write_graphs("./spec_debug_results/graph")
            path_finder.compute_graph()
            graph = path_finder.get_graph()

            #n =  len(self._utils.get_guarantees())


            
            '''
            counterstrategy_automaton   = Automaton("CounterStrategy", self._original_automaton.get_actions(), 0)
            n =  len(self._utils.get_assumptions())
            for t in self._original_automaton_transitions:
                print "checking " + str(t.from_state) + " " + t.action.name + " " + str(t.to_state)
                
                action_signal = self._get_action_signal(t.action.name)
                #jx_obdd = self._get_jx_bdd(i, n)                    
                s_i_obdd = self._get_state_bdd(t.from_state) * action_signal.ps
                s_next_j_obdd = self._get_next_state_bdd(t.to_state)
                s_j_obdd = self._get_state_bdd(t.to_state)
                #has_trans_bdd =  BDD.ONE(self._utils.dd_mgr)
                #has_trans_bdd *= ~(action_signal.ps * s_i_obdd * jx_obdd) * s_j_obdd
                #has_trans_bdd *= ~(action_signal.ps * s_i_obdd * jx_obdd) + s_j_obdd
                #has_trans_bdd2 = BDD.ONE(self._utils.dd_mgr)
                #has_trans_bdd2 *= (action_signal.ps * s_i_obdd * jx_obdd) * s_j_obdd
                #s_i_bdd = BDD.ONE(self._utils.dd_mgr)
                #s_i_bdd *= (action_signal.ps * s_i_obdd)

                #s_j_bdd = BDD.ONE(self._utils.dd_mgr)
                #s_j_bdd *= (action_signal.ps * s_i_obdd)
                added = False
                
                for node in graph:
                    if added:
                        break
                    if node.bdd * s_i_obdd == node.bdd:
                        for succ in node.successors:
                            if added:
                                break
                            if succ.bdd * s_j_obdd == succ.bdd:
                                added = True
                                counter_from_state = self._compute_composed_state(t.from_state, node.jx_val, n)
                                counter_to_state = self._compute_composed_state(t.to_state, succ.jx_val, n)
                                if not counterstrategy_automaton.has_state(counter_from_state):
                                    counterstrategy_automaton.add_state(counter_from_state)
                                if not counterstrategy_automaton.has_state(counter_to_state):
                                    counterstrategy_automaton.add_state(counter_to_state)
                                counterstrategy_automaton.add_transition(counter_from_state, t.action, counter_to_state)
                 
                if added:
                    print " KEPT\n"                    
                else:
                    print " MISSING\n" 
                    
            
            
                
            '''    
            if not (self._utils.init <= Z):
                self._utils.env_init *= Z
                self._utils.sys_init *= Z
                print "  The system is realizable from some of the initial states "
                print "   but not from all. I will start the countergame in one of "
                print "   the states from which the specification cannot be "
                print "   implemented."

            
            n =  len(self._utils.get_assumptions())
            #we are counting one more thatn the amount of guarantees since 0 is the special value for no commitment
            
            fix_jx_bdd = self._get_zero_jx_bdd()
            
            counterstrategy_automaton   = Automaton("CounterStrategy", self._original_automaton.get_actions(), self._compute_composed_state(0, 0, n))
            #TODO: 
            # why is (counterstrategy * has_trans_bdd2) leaving two successors with different jx values?
            for i in xrange(0, n):
                for t in self._original_automaton_transitions:
                    str_check = "checking " + str(t.from_state) + " " + t.action.name + " " + str(t.to_state) + " env_fairness " + str(i)
                    
                    action_signal = self._get_action_signal(t.action.name)
                    ix_obdd = self._get_ix_bdd(i, n)
                         
                    next_ix_obdd = self._get_ix_bdd2(i, n, False)
                         
                    s_i_obdd = self._get_state_bdd(t.from_state)
                    s_j_obdd = self._get_next_state_bdd(t.to_state)

                    #has_trans_bdd =  BDD.ONE(self._utils.dd_mgr)
                    #has_trans_bdd *= ~(action_signal.ps * s_i_obdd * jx_obdd) * s_j_obdd
                    #has_trans_bdd *= ~(action_signal.ps * s_i_obdd * ix_obdd * jx_obdd) + s_j_obdd
                    has_trans_bdd2 = BDD.ONE(self._utils.dd_mgr)
                    has_trans_bdd2 *= (action_signal.ps * s_i_obdd * ix_obdd) * s_j_obdd
                    has_trans_bdd2 *= fix_jx_bdd
                    #has_trans_bdd = counterstrategy * has_trans_bdd
                    
                    if (counterstrategy * has_trans_bdd2) != BDD.ZERO(self._utils.dd_mgr):
                        next_ix = self._get_next_ix_int(counterstrategy * has_trans_bdd2, n)
                        counter_from_state = self._compute_composed_state(t.from_state, i, n)
                        counter_to_state = self._compute_composed_state(t.to_state, next_ix, n)
                        if not counterstrategy_automaton.has_state(counter_from_state):
                            counterstrategy_automaton.add_state(counter_from_state)
                        if not counterstrategy_automaton.has_state(counter_to_state):
                            counterstrategy_automaton.add_state(counter_to_state)
                        counterstrategy_automaton.add_transition(counter_from_state, t.action, counter_to_state)
                        print str_check + " next ix " + str(next_ix) + "KEPT"                    
                    else:
                        print str_check + " MISSING"

            '''
                    action_signal = self._get_action_signal(t.action.name)
                    jx_obdd = self._get_jx_bdd(i, n)                    
                    
                    s_i_prime_obdd = self._get_next_state_bdd(t.from_state)
                    is_enabled_bdd =  BDD.ONE(self._utils.dd_mgr)
                    is_enabled_bdd *= action_signal.ns
                    is_enabled_bdd *= s_i_prime_obdd
                    
                    #check if s_j' && action' are enabled in the counterstrategy 
                    
                    if not ((counterstrategy * is_enabled_bdd) == counterstrategy):
                        continue            
                    
                    s_i_obdd = self._get_state_bdd(t.from_state)
                    s_j_obdd = self._get_next_state_bdd(t.to_state)

                    has_trans_bdd =  BDD.ONE(self._utils.dd_mgr)
                    has_trans_bdd *= action_signal.ps
                    has_trans_bdd *= s_i_obdd
                    has_trans_bdd *= jx_obdd

                    has_trans_bdd = counterstrategy // has_trans_bdd
                    
                    #check if s_j' is enabled in the counterstrategy restricted to s_i && action
                    
                    if has_trans_bdd * s_j_obdd == has_trans_bdd:
                        next_jx = self._get_next_jx_int(has_trans_bdd, n)
                        counter_from_state = self._compute_composed_state(t.from_state, i, n)
                        counter_to_state = self._compute_composed_state(t.to_state, next_jx, n)
                        if not counterstrategy_automaton.has_state(counter_from_state):
                            counterstrategy_automaton.add_state(counter_from_state)
                        if not counterstrategy_automaton.has_state(counter_to_state):
                            counterstrategy_automaton.add_state(counter_to_state)
                        counterstrategy_automaton.add_transition(counter_from_state, t.action, counter_to_state)
            '''                            
    
            return counterstrategy_automaton    
          