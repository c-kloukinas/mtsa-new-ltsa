from automaton import Action, Automaton, Transition
import math

class AutomatonExplorationCriteria:

    def __init__(self, transitions_to_check, original_automaton):
        self.original_automaton = original_automaton
        self.original_automaton_transitions = self.original_automaton.get_transitions()
        self.original_automaton_non_controllable_state_transitions = self.original_automaton.get_noncontrollable_state_transitions()
        self.transitions_to_check = transitions_to_check

        
    def has_next(self):
        return False
        
    def get_next_automaton(self):
        return None
        
class DeltaDebuggingExplorationCriteria(AutomatonExplorationCriteria):
    def __init__(self, transitions_to_check, original_automaton, target):
        AutomatonExplorationCriteria.__init__(self, transitions_to_check, original_automaton)
        
        self._target = target
        self._transitions_to_indexes = target._splitter.get_transitions_indexes(target._splitter.get_first_automaton_name())
        self._conflict_found = False
    
    
    def has_next(self):
        return not self._conflict_found
    
    def get_next_automaton(self):        
        return self._ddmin2(self.transitions_to_check, [], 2)
    
    def _try_subsets(self, transitions_to_check, transitions_to_remove, n):
        step_size = int(math.floor(len(transitions_to_check) / n))
        reminder = len(transitions_to_check) % n
        first = 0
        last = -1
        # for all subsets:
        for i in range(0, n):
            # calculate the elements of the subset. The first remainder
            # subsets have step_size+1 elements, all other subsets have
            # step_size elements:
            first = last + 1
            last = first + step_size - 1
            if reminder > 0:
                last += 1
                reminder -= 1
            
            set_to_keep = transitions_to_check[first:last+1]       
            set_to_remove = transitions_to_remove + self._transitions_complement(transitions_to_check, set_to_keep)
            if not self._test_subset(set_to_remove):
                transitions_to_remove = set_to_remove
                return self._ddmin2(set_to_keep, transitions_to_remove,2)            
            
        return None
    
    def _try_complements(self, transitions_to_check, transitions_to_remove, n):
        step_size = int(math.floor(len(transitions_to_check) / n))
        reminder = len(transitions_to_check) % n
        first = 0
        last = -1
        # for all subsets:
        for i in range(0, n):
            # calculate the elements of the subset. The first remainder
            # subsets have step_size+1 elements, all other subsets have
            # step_size elements:
            first = last + 1
            last = first + step_size - 1
            if reminder > 0:
                last += 1
                reminder -= 1
            
            set_to_keep = transitions_to_check[:first]
            set_to_keep.extend(transitions_to_check[last+1:])
                   
            set_to_remove = transitions_to_remove + self._transitions_complement(transitions_to_check, set_to_keep)
            if not self._test_subset(set_to_remove):
                transitions_to_remove = set_to_remove
                new_n = max(2, n-1)
                return self._ddmin2(set_to_keep, transitions_to_remove,new_n)            
            
        return None      
    
    def _ddmin2(self, transitions_to_check, transitions_to_remove, n):
        if n <= len(transitions_to_check):
            #reduce to subset
            result = self._try_subsets(transitions_to_check, transitions_to_remove, n)
            if result:
                return result

            #reduce to complement
            if n > 2:
                result = self._try_complements(transitions_to_check, transitions_to_remove, n)
                if result:
                    return result

            if n < len(transitions_to_check):    
                return self._ddmin2(transitions_to_check, transitions_to_remove, min(len(transitions_to_check), 2 * n)) 
        
        new_automaton = self.original_automaton.clone()
          
        for t in transitions_to_remove:
            new_automaton.remove_transition(t.from_state, t.action, t.to_state)    
        
        new_automaton.legal_nonrealizable_reduction(self.original_automaton)
        new_automaton.remove_unreachable_states()                 
        
        self._conflict_found = True
        
        return new_automaton

    def _transitions_at(self, transitions_set, single_transition_index):
        new_transitions_set = []

        new_transitions_set.append(transitions_set[single_transition_index])

        return new_transitions_set
    
    def _transitions_complement(self, transitions_set, transitions_to_complement):
        new_transitions_set = []
        
        for t in transitions_set:
            if not t in transitions_to_complement:
                new_transitions_set.append(t)

        return new_transitions_set
        
    def _test_subset(self, transitions_to_remove):
        new_automaton = self.original_automaton.clone()
          
        for t in transitions_to_remove:
            new_automaton.remove_transition(t.from_state, t.action, t.to_state)    
        
        new_automaton.legal_nonrealizable_reduction(self.original_automaton)        
        new_automaton.remove_unreachable_states()        
        
        
        #if not new_automaton.is_legal_nonrealizable(self.original_automaton):
        #    return True

        if len(new_automaton.get_transitions()) > 0:
            original_elems_to_minimize = self._target.get_elements_to_minimize()
            
            candidate_automaton_transitions = new_automaton.get_transitions()
            
            indexes_to_remove = []
            
            
            for i in xrange(0, len(self.original_automaton_transitions)):
                t = self.original_automaton_transitions[i]
                if not t in candidate_automaton_transitions:
                    indexes_to_remove.append(self._transitions_to_indexes[t])
                    
            elems_to_minimize = []
                    
            for e in original_elems_to_minimize:
                if not e in indexes_to_remove:
                    elems_to_minimize.append(e) 
            
            return self._target.test(elems_to_minimize, 2)
                        
        
        return True
  
    
   
   
class AutomatonDFSExplorationCriteria(AutomatonExplorationCriteria):
    def __init__(self, transitions_to_check, original_automaton, target):
        AutomatonExplorationCriteria.__init__(self, transitions_to_check, original_automaton)
        
        self.binary_key         = []
        self.explored_automata  = {}
        
        self._target = target
        self._transitions_to_indexes = target._splitter.get_transitions_indexes(target._splitter.get_first_automaton_name())
        self._conflict_found = False
        
    def get_binary_key(self, effective_subset):
        binary_str = ""
        for t in self.original_automaton_non_controllable_state_transitions:
            if t in effective_subset:
                binary_str += "1"
            else:
                binary_str += "0"
        return binary_str
    
    def has_next(self):
        return not self._conflict_found
    
    def get_next_automaton(self):
        return self._ddX(self.original_automaton_non_controllable_state_transitions, self.original_automaton_non_controllable_state_transitions, self.original_automaton)   
       
    def _ddX(self, subset, original_subset, last_automaton):
        for t in subset:
            new_automaton = last_automaton.clone()
            new_automaton.remove_transition(t.from_state, t.action, t.to_state)
                    
            new_automaton.legal_nonrealizable_reduction(self.original_automaton)
            new_automaton.remove_unreachable_states()
            
            effective_subset    = new_automaton.get_noncontrollable_state_transitions()
            
            current_key         = self.get_binary_key(effective_subset)
            
            realizable          = True
            
            if self.explored_automata.has_key(current_key):
                realizable      = self.explored_automata.get(current_key)
                if not realizable:
                    print "previously computed automaton was unrealizable, check this"
                    return new_automaton
            else:
                if len(new_automaton.get_transitions()) > 0:
                    original_elems_to_minimize = self._target.get_elements_to_minimize()
                    
                    candidate_automaton_transitions = new_automaton.get_transitions()
                    
                    indexes_to_remove = []
                    
                    for i in xrange(0, len(self.original_automaton_transitions)):
                        t2 = self.original_automaton_transitions[i]
                        if not t2 in candidate_automaton_transitions:
                            indexes_to_remove.append(self._transitions_to_indexes[t2])
                            
                    elems_to_minimize = []
                            
                    for e in original_elems_to_minimize:
                        if not e in indexes_to_remove:
                            elems_to_minimize.append(e) 
                    
                    realizable = self._target.test(elems_to_minimize, 2)
                    
                    print "." + current_key + "\n"
                    
                    self.explored_automata[current_key] = realizable
                    if not realizable:
                        return self._ddX(effective_subset, original_subset, new_automaton)
            
        #TODO: this is the part to correct if more conflicts are to be found
        self._conflict_found    = True
        
        return last_automaton          
            
            
        
class AutomatonBinaryExplorationCriteria(AutomatonExplorationCriteria):
    def __init__(self, transitions_to_check, original_automaton):
        AutomatonExplorationCriteria.__init__(self, transitions_to_check, original_automaton)
        
        
        self.binary_key = []
        
        for i in xrange(0, len(self.transitions_to_check)):
            self.binary_key.append(True)
            
    def decrement(self):
        for i in xrange(len(self.binary_key) - 1, -1, -1):
            if self.binary_key[i] == True:
                self.binary_key[i] = False
                if i < (len(self.binary_key) -1):
                    for j in xrange(i + 1, len(self.binary_key)):
                        self.binary_key[j] = True
                return True
        return False
    
    def print_binary_key(self):
        binary_str = ""
        for i in self.binary_key:
            if i:
                binary_str += "1"
            else:
                binary_str += "0"
        print binary_str + "\n"
    
    def has_next(self):
        for i in xrange(len(self.binary_key) -1, -1, -1):
            if self.binary_key[i] == True:
                self.print_binary_key()
                return True
        return False
    
    def get_next_automaton(self):
        if not self.decrement():
            #print 'No other automaton could be produced'
            return self.original_automaton
        
        new_automaton = self.original_automaton.clone()
        
        transitions_to_remove = []
        
        for i in xrange(len(self.binary_key) - 1, -1, -1):
            if self.binary_key[i] == False:
                transitions_to_remove.append(self.transitions_to_check[i])
          
        for t in transitions_to_remove:
            new_automaton.remove_transition(t.from_state, t.action, t.to_state)    
        
        new_automaton.legal_nonrealizable_reduction(self.original_automaton)
        new_automaton.remove_unreachable_states()
        
        return new_automaton
    
class AutomatonExplorer:
    
    def __init__(self, original_automaton, use_strips):
        self.original_automaton = original_automaton
        self.original_transitions = original_automaton.get_transitions()
        
        self.exploration_criteria = None
        
        if use_strips:
            self.transitions_to_check = self.original_automaton.get_noncontrollable_state_transitions_strip_representatives()
        else:
            self.transitions_to_check = self.original_automaton.get_noncontrollable_state_transitions()

            
    def has_next(self):
        return self.exploration_criteria.has_next()
    
    def get_next_automaton(self):
        return self.exploration_criteria.get_next_automaton()
            
    def get_automaton_key(self, automaton):
        key = ""
        
        for t in self.original_transitions:
            if automaton.has_transition(t.from_state, t.action, t.to_state):
                key += "1"
            else:
                key += "0"
        
        return key
    
    def get_automaton_bit_string(self, automaton):
        bit_string = []
        
        for t in self.original_transitions:
            if automaton.has_transition(t.from_state, t.action, t.to_state):
                bit_string.append(True)
            else:
                bit_string.append(False)
        
        return bit_string
    
    def is_less_than(self, automaton_1, automaton_2):
        bit_string_1 = self.get_automaton_bit_string(automaton_1)
        bit_string_2 = self.get_automaton_bit_string(automaton_2)
        
        not_bit_1 = self.__logic_neg(bit_string_1)
        and_bits = self.__logic_and(bit_string_1, bit_string_2)
        
        left_side = self.__logic_is_zero(self.__logic_and(not_bit_1, bit_string_2))
        right_side = not self.__logic_eq(and_bits, bit_string_1)
        
        return left_side and right_side
        
    def __logic_neg(self, bit_string):
        new_bit_string = []
        
        for bit in bit_string:
            if bit == True:
                new_bit_string.append(False)
            else:
                new_bit_string.append(True)
                
        return new_bit_string
    
    def __logic_is_zero(self, bit_string):
        for bit in bit_string:
            if bit == True:
                return False
            
        return True
    
    def __logic_and(self, bit_string_1, bit_string_2):
        if not len(bit_string_1) == len(bit_string_2):
            print 'ERROR: bit_strings of different size'
            return bit_string_1
        
        new_bit_string = []
        
        for i in xrange(0, len(bit_string_1)):
            new_bit_string.append(bit_string_1[i] and bit_string_2[i])
            
        return new_bit_string
    
    def __logic_eq(self, bit_string_1, bit_string_2):
        if not len(bit_string_1) == len(bit_string_2):
            print 'ERROR: bit_strings of different size'
            return False
        
        for i in xrange(0, len(bit_string_1)):
            if not bit_string_1[i] == bit_string_2[i]:
                return False
            
        return True


class AutomatonDFSExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton, target, use_strips):
        AutomatonExplorer.__init__(self, original_automaton, use_strips)
        
        
        self.exploration_criteria = AutomatonDFSExplorationCriteria(self.transitions_to_check, original_automaton, target)
        
class SimpleAutomatonBinaryExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton,use_strips):
        AutomatonExplorer.__init__(self, original_automaton, use_strips)
        
        self.exploration_criteria = AutomatonBinaryExplorationCriteria(self.transitions_to_check, original_automaton)
        
class DeltaDebuggingExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton, target, use_strips):
        AutomatonExplorer.__init__(self, original_automaton, use_strips)

        
        self.exploration_criteria = DeltaDebuggingExplorationCriteria(self.transitions_to_check, original_automaton, target)        

class PruningDeltaDebuggingExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton, target, use_strips):
        AutomatonExplorer.__init__(self, original_automaton, use_strips)

        self._target = target

        if original_automaton.get_maximum_distance() > 4:
            new_automaton = self._binary_smallest_non_realizable_approximation(original_automaton)
        else:
            new_automaton = original_automaton
        
        self.original_automaton = new_automaton
        self.original_transitions = new_automaton.get_transitions()
        
        if use_strips:
            self.transitions_to_check = self.original_automaton.get_noncontrollable_state_transitions_strip_representatives()
        else:
            self.transitions_to_check = self.original_automaton.get_noncontrollable_state_transitions()
        self.exploration_criteria = DeltaDebuggingExplorationCriteria(self.transitions_to_check, self.original_automaton, target)
        
    def _binary_smallest_non_realizable_approximation(self, automaton):
        max_dist = automaton.get_maximum_distance()
        lower_bound = 0
        upper_bound = max_dist
        k = math.floor(upper_bound / 2)        
        current_automaton = automaton
        last_non_realizable_automaton = automaton
        
        transitions_indexes = self._target._splitter.get_transitions_indexes(self._target._splitter.get_first_automaton_name())
        
        while not k == -1:
            if (upper_bound - lower_bound) <= 1:
                print 'we got an approximation of ' +  str(k) + ' from max dist ' + str(max_dist)
                return last_non_realizable_automaton
            
            current_automaton = automaton.clone()
            current_automaton.prune_at(k)
            current_automaton.legal_nonrealizable_reduction(automaton)
            transitions_to_check = current_automaton.get_noncontrollable_state_transitions_strip_representatives()
            
            subset = [transitions_indexes[t] for t in transitions_to_check]
            realizable = self._target.test(subset, 2)
            if realizable:
                lower_bound = k
            else:
                upper_bound = k
                last_non_realizable_automaton = current_automaton
                
            k = lower_bound + math.floor((upper_bound - lower_bound) / 2)
            if k <= 1:
                return last_non_realizable_automaton
            print 'trying to approximate automaton with bound ' +  str(k) + ' from max dist ' + str(max_dist)    
            
        
        return last_non_realizable_automaton
        
def main():
    c1 = Action("c1", True)
    c2 = Action("c2", True)
    g = Action("g", True)
    u1 = Action("u1", False)
    u2 = Action("u2", False)
    
    actions_1 = [c1, c2, g, u1, u2] 
    
    automaton_1 = Automaton("Automaton_1", actions_1, 0)
    
    automaton_1.add_state(1)
    automaton_1.add_state(2)
    automaton_1.add_state(3)
    automaton_1.add_state(4)
    automaton_1.add_state(5)
    automaton_1.add_state(6)
    automaton_1.add_state(7)
    
    automaton_1.add_transition(0, c1, 1)
    automaton_1.add_transition(1, u1, 1)
    automaton_1.add_transition(0, c2, 2)
    automaton_1.add_transition(2, g, 2)
    automaton_1.add_transition(1, u2, 3)
    automaton_1.add_transition(3, g, 3)
    automaton_1.add_transition(2, u1, 4)
    automaton_1.add_transition(4, u1, 4)
    automaton_1.add_transition(4, u2, 5)
    automaton_1.add_transition(5, c1, 6)
    automaton_1.add_transition(5, c2, 7)
    automaton_1.add_transition(7, u1, 7)
    automaton_1.add_transition(6, g, 6)
    
    explorer = SimpleAutomatonBinaryExplorer(automaton_1)
    
    explorer.run()
    

if __name__ == "__main__": main()
            