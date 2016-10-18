class AutomatonExplorationCriteria:

    def __init__(self, original_automaton):
        self.original_automaton = original_automaton
        
    def has_next(self):
        return False
        
    def get_next_automaton(self):
        return None
        