from automaton_explorer import AutomatonExplorer
from automaton import Automaton
class AutomatonMinimizer:

    def __init__(self, target, fsp_destination, log_destination):
        self._target = target
        self._fsp_destination = fsp_destination
        self._log_destination = log_destination
        self._transitions_to_indexes = {}
        
        self._original_automaton = self.create_automaton_from_splitter(target._splitter)
        self._automaton_explorer = AutomatonExplorer(self._original_automaton)
        
    
    def create_automaton_from_splitter(self, spec_splitter):
        actions = spec_splitter.get_actions()
        automaton_name = spec_splitter.get_first_automaton_name()
        automaton_states = spec_splitter.get_states(automaton_name)
        automaton_transitions = spec_splitter.get_transitions_list(automaton_name)
        self._transitions_to_indexes = spec_splitter.get_transitions_indexes(automaton_name)
        automaton_actions = spec_splitter.get_actions(automaton_name)
        
        automaton = Automaton("A", automaton_actions, 0)
        
        for s in automaton_states:
            automaton.add_state(s)
            
        for t in automaton_transitions:
            automaton.add_transition(t.from_state, t.action, t.to_state)
        
        return automaton
    
    def start(self):
        #do stuff
        #habría que ir llamando al test de target con los subset que va armando el explorer
        
        