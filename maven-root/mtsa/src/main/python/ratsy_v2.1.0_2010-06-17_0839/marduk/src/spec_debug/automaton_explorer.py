from automaton import Action, Automaton, Transition

class AutomatonExplorationCriteria:

    def __init__(self, transitions_to_check, original_automaton):
        self.original_automaton = original_automaton
        self.transitions_to_check = transitions_to_check
        
    def has_next(self):
        return False
        
    def get_next_automaton(self):
        return None
        
        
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
        self.explored_automata = {}
    
    def run(self):
        candidate_automata = []
        
        checks = 0
        
        if self.exploration_criteria == None:
            print 'Exploration criteria was not initialized'
            return
        while self.exploration_criteria.has_next():
            candidate_automaton = self.exploration_criteria.get_next_automaton()
            checks += 1
            key = self.get_automaton_key(candidate_automaton)
            
            if not self.explored_automata.has_key(key):
                self.explored_automata[key] = True
                print key + " added"
                candidate_automata.append(candidate_automaton)
            else: 
                print key + " already checked"
            
        print "\n---\ndone checking, printing " + str(len(candidate_automata)) +  \
        " candidates after " + str(checks) + " checks\n---\n"
            
        for automaton in candidate_automata:
            print automaton.to_fsp()
            
    def get_automaton_key(self, automaton):
        key = ""
        
        for t in self.original_transitions:
            if automaton.has_transition(t.from_state, t.action, t.to_state):
                key += "1"
            else:
                key += "0"
        
        return key
        
class SimpleAutomatonBinaryExplorer(AutomatonExplorer):
    
    def __init__(self, original_automaton):
        AutomatonExplorer.__init__(self, original_automaton)
        
        transitions_to_check = self.original_automaton.get_noncontrollable_transitions()
        self.exploration_criteria = AutomatonBinaryExplorationCriteria(transitions_to_check, original_automaton)
        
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
            