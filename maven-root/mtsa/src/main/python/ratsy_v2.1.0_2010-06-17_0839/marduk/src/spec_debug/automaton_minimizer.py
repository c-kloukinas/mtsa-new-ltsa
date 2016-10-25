from automaton_explorer import AutomatonExplorer, SimpleAutomatonBinaryExplorer, DeltaDebuggingExplorer
from automaton import Automaton

class AutomatonMinimizer:

    def __init__(self, target, fsp_destination, log_destination):
        self._target = target
        self._fsp_destination = fsp_destination
        self._log_destination = log_destination
        self._transitions_to_indexes = target._splitter.get_transitions_indexes(target._splitter.get_first_automaton_name())
        
        self._original_automaton = self.create_automaton_from_splitter(target._splitter)
        self._original_automaton_transitions = self._original_automaton.get_transitions()
        self._automaton_explorer = SimpleAutomatonBinaryExplorer(self._original_automaton)
        self._secondary_explorer = DeltaDebuggingExplorer(self._original_automaton)
        self._explored_automata = {}

    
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
                print "remove" + str(indexes_to_remove)                
                        
                for e in original_elems_to_minimize:
                    if not e in indexes_to_remove:
                        elems_to_minimize.append(e) 
                
                if not self._target.test(elems_to_minimize, 2):
                    non_realizable_automata.append(candidate_automaton)
                    print "keep" + str(elems_to_minimize)

                    #print candidate_automaton.to_fsp()
                    #print "UNREALIZABLE"
                #else:
                    #print "REALIZABLE"
                    
                candidate_automata.append(candidate_automaton)

        #TODO: check this

        while self._secondary_explorer.has_next():
            candidate_automaton = self._secondary_explorer.get_next_automaton()
            checks += 1
            key = self._secondary_explorer.get_automaton_key(candidate_automaton)
            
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
                print "remove" + str(indexes_to_remove)                
                        
                for e in original_elems_to_minimize:
                    if not e in indexes_to_remove:
                        elems_to_minimize.append(e) 
                
                if not self._target.test(elems_to_minimize, 2):
                    non_realizable_automata.append(candidate_automaton)
                    print "keep" + str(elems_to_minimize)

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
            
        automata_str = ""
        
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
                   
        diagnoses_file = open(self._fsp_destination , 'w')
        diagnoses_file.write(automata_str)
        diagnoses_file.close()
        