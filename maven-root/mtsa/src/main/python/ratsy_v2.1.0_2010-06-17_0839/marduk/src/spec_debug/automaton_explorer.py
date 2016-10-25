from automaton import Action, Automaton, Transition

class AutomatonExplorationCriteria:

    def __init__(self, transitions_to_check, original_automaton):
        self.original_automaton = original_automaton
        self.transitions_to_check = transitions_to_check
        
    def has_next(self):
        return False
        
    def get_next_automaton(self):
        return None
        
class DeltaDebuggingExplorationCriteria(AutomatonExplorationCriteria):
    def __init__(self, transitions_to_check, original_automaton):
        AutomatonExplorationCriteria.__init__(self, transitions_to_check, original_automaton)
        
        self._conflict_found = False
    
    
    def has_next(self):
        return not self._conflict_found
    
    def get_next_automaton(self):        
        return self._ddmin2(self.transitions_to_check, [], 2)
    
    def _ddmin2(self, transitions_to_check, transitions_to_remove, n):
        for i in xrange(0, len(transitions_to_check)):
            new_set = self._transitions_complement(transitions_to_check, i)
            if not self._test_subset(new_set):
                transitions_to_remove.append(transitions_to_check[i])
                return self._ddmin2(new_set, transitions_to_remove,2)
        
        for i in xrange(0, len(transitions_to_check)):
            new_set = self._transitions_at(transitions_to_check, i)
            if not self._test_subset(new_set):
                for j in xrange(0, len(transitions_to_check)):
                    if not i == j:
                        transitions_to_remove.append(transitions_to_check[j])
                return self._ddmin2(new_set, transitions_to_remove, max(n - 1, 2))
            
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
    
    def _transitions_complement(self, transitions_set, single_transition_index):
        new_transitions_set = []
        
        for i in xrange(0, len(transitions_set)):
            if not i == single_transition_index:
                new_transitions_set.append(transitions_set[i])

        return new_transitions_set
        
    def _test_subset(self, transitions_to_remove):
        new_automaton = self.original_automaton.clone()
          
        for t in transitions_to_remove:
            new_automaton.remove_transition(t.from_state, t.action, t.to_state)    
        
        new_automaton.legal_nonrealizable_reduction(self.original_automaton)
        new_automaton.remove_unreachable_states()        
        
        return new_automaton
        
            
        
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
    
    def has_next(self):
        for i in xrange(len(self.binary_key) -1, -1, -1):
            if self.binary_key[i] == True:
                return True
        return False
    
    def get_next_automaton(self):
        if not self.decrement():
            print 'No other automaton could be produced'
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
    
    def __init__(self, original_automaton):
        self.original_automaton = original_automaton
        self.original_transitions = original_automaton.get_transitions()
        
        self.exploration_criteria = None

            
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
        
class SimpleAutomatonBinaryExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton):
        AutomatonExplorer.__init__(self, original_automaton)
        
        transitions_to_check = self.original_automaton.get_noncontrollable_transitions()
        self.exploration_criteria = AutomatonBinaryExplorationCriteria(transitions_to_check, original_automaton)
        
class DeltaDebuggingExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton):
        AutomatonExplorer.__init__(self, original_automaton)
        
        transitions_to_check = self.original_automaton.get_noncontrollable_transitions()
        self.exploration_criteria = DeltaDebuggingExplorationCriteria(transitions_to_check, original_automaton)        
        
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
            