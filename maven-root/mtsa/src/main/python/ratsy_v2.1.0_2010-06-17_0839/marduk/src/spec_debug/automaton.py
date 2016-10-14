'''
Created on Oct 14, 2016

@author: mariano
'''

class Action:
    '''
    classdocs
    '''


    def __init__(self, name, is_controllable):
        '''
        Constructor
        '''
        self.name = name
        self.is_controllable = is_controllable
        
    def clone(self):
        return Action(self.name, self.is_controllable)
    
class Transition:
    
    def __init__(self, from_state, action, to_state):
        self.from_state = from_state
        self.action = action
        self.to_state = to_state
        
class Automaton:
    
    def __init__(self, actions):
        self.actions = {}
        for a in actions:
            self.actions[a.name] = a.is_controllable
        
        self.states = []
        self.outgoing_controllable_edges = {}
        self.incoming_controllable_edges = {}
        
        self.outgoing_noncontrollable_edges = {}
        self.incoming_noncontrollable_edges = {}        
        
        self.transition_size = 0
        
    def add_state(self, state):
        if self.states.index(state) < 0:
            self.states.append(state)
            
    def remove_state(self, state):
        if self.states.index(state) >= 0:
            self.states.remove(state)
            
    def has_state(self, state):
        return self.states.index(state) >= 0
    
    def get_states_count(self):
        return len(self.states)
    
    def get_states_copy(self):
        return (s for s in self.states)
    
    def has_action(self, action):
        return self.actions.has_key(action.name)
        
    def has_transition(self, from_state, action, to_state):
        if action.is_controllable:
            if not self.outgoing_controllable_edges.has_key(from_state):
                return False
            if not self.outgoing_controllable_edges[from_state].has_key(action.name):
                return False
            
            return self.outgoing_controllable_edges[from_state][action.name].index(to_state) >= 0
        else:
            if not self.outgoing_uncontrollable_edges.has_key(from_state):
                return False
            if not self.outgoing_uncontrollable_edges[from_state].has_key(action.name):
                return False
            
            return self.outgoing_uncontrollable_edges[from_state][action.name].index(to_state) >= 0
        
    def add_transition(self, from_state, action, to_state):
        if not self.has_action(action):
            print 'automaton does not have action ' + action.name
            return
        
        if action.is_controllable:
            if not self.ougoing_controllable_edges.has_key(from_state):
                self.ougoing_controllable_edges[from_state] = {}
            
            if not self.ougoing_controllable_edges[from_state].has_key(action):
                self.ougoing_controllable_edges[from_state][action.name] = []
                
            if not self.incoming_controllable_edges.has_key(to_state):
                self.incoming_controllable_edges[to_state] = {}
    
            if not self.incoming_controllable_edges[to_state].has_key(action):
                self.incoming_controllable_edges[to_state][action.name] = []
            
            self.ougoing_controllable_edges[from_state][action.name].append(to_state)
            self.incoming_controllable_edges[to_state][action.name].append(from_state)
        else:
            if not self.ougoing_uncontrollable_edges.has_key(from_state):
                self.ougoing_uncontrollable_edges[from_state] = {}
            
            if not self.ougoing_uncontrollable_edges[from_state].has_key(action):
                self.ougoing_uncontrollable_edges[from_state][action.name] = []
                
            if not self.incoming_uncontrollable_edges.has_key(to_state):
                self.incoming_uncontrollable_edges[to_state] = {}
    
            if not self.incoming_uncontrollable_edges[to_state].has_key(action):
                self.incoming_uncontrollable_edges[to_state][action.name] = []
            
            self.ougoing_uncontrollable_edges[from_state][action.name].append(to_state)
            self.incoming_uncontrollable_edges[to_state][action.name].append(from_state)            
        
        self.transition_size += 1
        
    def remove_transition(self, from_state, action, to_state):
        if not self.has_transition(from_state, action, to_state):
            print 'automaton does not have transition ' + str(from_state) + " " + action.name \
                + " " + str(to_state)
            return
        
        if action.is_controllable:        
            self.outgoing_controllable_edges[from_state][action.name].remove(to_state)
            self.incoming_controllable_edges[to_state][action.name].remove(from_state)
        else:
            self.outgoing_uncontrollable_edges[from_state][action.name].remove(to_state)
            self.incoming_uncontrollable_edges[to_state][action.name].remove(from_state)
        
        self.transition_size -= 1
        
    def get_transition_relation_size(self):
        return self.transition_size
    
    def get_controllable_out_degree(self, state):
        if not self.outgoing_controllable_edges.has_key(state):
            return 0
        
        d_out = 0
        
        for key in self.outgoing_controllable_edges[state].keys():
            d_out += len(self.outgoing_controllable_edges[state][key])
            
        return d_out
    
    def get_noncontrollable_out_degree(self, state):
        if not self.outgoing_noncontrollable_edges.has_key(state):
            return 0
        
        d_out = 0
        
        for key in self.outgoing_noncontrollable_edges[state].keys():
            d_out += len(self.outgoing_noncontrollable_edges[state][key])
            
        return d_out
        
    
    def get_out_degree(self, state):
        return self.get_controllable_out_degree(state) + self.get_noncontrollable_out_degree(state)

    def get_controllable_states(self):
        return [s for s in self.states if self.get_noncontrollable_out_degree(s) == 0]
        
    def get_noncontrollable_states(self):
        return [s for s in self.states if self.get_noncontrollable_out_degree(s) > 0]
        
    def get_controllable_transitions(self):
        controllable_transitions = []
        
        for from_state in self.outgoing_controllable_edges.keys():
            for action in self.outgoing_controllable_edges[from_state].keys():
                for to_state in self.outgoing_controllable_edges[from_state][action]:
                    controllable_transitions.append(Transition(from_state, action, to_state))
                    
        return controllable_transitions        
        
    def get_noncontrollable_transitions(self):
        noncontrollable_transitions = []
        
        for from_state in self.outgoing_noncontrollable_edges.keys():
            for action in self.outgoing_noncontrollable_edges[from_state].keys():
                for to_state in self.outgoing_noncontrollable_edges[from_state][action]:
                    noncontrollable_transitions.append(Transition(from_state, action, to_state))
                    
        return noncontrollable_transitions
        
        