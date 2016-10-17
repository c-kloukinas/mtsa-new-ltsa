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
    
    def __init__(self, actions, initial_state):
        self.actions = {}
        for a in actions:
            self.actions[a.name] = a.is_controllable
        
        self.states = []
        self.states.append(initial_state)
        
        self.initial_state = initial_state

        self.outgoing_edges = {}
        self.incoming_edges = {}        
        
        self.outgoing_controllable_edges = {}
        self.incoming_controllable_edges = {}
        
        self.outgoing_noncontrollable_edges = {}
        self.incoming_noncontrollable_edges = {}        
        
        self.transition_size = 0
        
        self.dirty = True
        self.distances = {}
        self.max_distance = -1
        
    def get_initial_state(self):
        return self.initial_state        
        
    def add_state(self, state):
        if self.states.index(state) < 0:
            self.states.append(state)
            self.dirty = True
            
    def remove_state(self, state):
        if self.states.index(state) >= 0:
            self.states.remove(state)
            
            transitions_to_remove = []
                
            for u in self.outgoing_edges.keys():
                for a in self.outgoing_edges[u].keys():
                    for v in self.outgoing_edges[u][a]:
                        if u == state or v == state:
                            transitions_to_remove.append(Transition(u, a, v))
            
            for t in transitions_to_remove:
                self.remove_transition(t.from_state, t.action, t.to_state)
                
            self.dirty  = True
            
    def has_state(self, state):
        return self.states.index(state) >= 0
    
    def get_states_count(self):
        return len(self.states)
    
    def get_states_copy(self):
        return (s for s in self.states)
    
    def has_action(self, action):
        return self.actions.has_key(action.name)
        
    def has_transition(self, from_state, action, to_state):
        if not self.outgoing_edges.has_key(from_state):
            return False
        if not self.outgoing_edges[from_state].has_key(action.name):
            return False
            
        return self.outgoing_edges[from_state][action.name].index(to_state) >= 0
    
    def add_transition(self, from_state, action, to_state):
        if not self.has_action(action):
            print 'automaton does not have action ' + action.name
            return        
        self.add_transition_by_action_name(self, from_state, action.name, to_state)
        
    def add_transition_by_action_name(self, from_state, action, to_state):
        
        if not self.ougoing_edges.has_key(from_state):
            self.ougoing_edges[from_state] = {}
        
        if not self.ougoing_edges[from_state].has_key(action):
            self.ougoing_edges[from_state][action] = []
            
        if not self.incoming_edges.has_key(to_state):
            self.incoming_edges[to_state] = {}

        if not self.incoming_edges[to_state].has_key(action):
            self.incoming_edges[to_state][action] = []
        
        self.ougoing_edges[from_state][action].append(to_state)
        self.incoming_edges[to_state][action].append(from_state)        
        
        if action.is_controllable:
            if not self.ougoing_controllable_edges.has_key(from_state):
                self.ougoing_controllable_edges[from_state] = {}
            
            if not self.ougoing_controllable_edges[from_state].has_key(action):
                self.ougoing_controllable_edges[from_state][action] = []
                
            if not self.incoming_controllable_edges.has_key(to_state):
                self.incoming_controllable_edges[to_state] = {}
    
            if not self.incoming_controllable_edges[to_state].has_key(action):
                self.incoming_controllable_edges[to_state][action] = []
            
            self.ougoing_controllable_edges[from_state][action].append(to_state)
            self.incoming_controllable_edges[to_state][action].append(from_state)
        else:
            if not self.ougoing_uncontrollable_edges.has_key(from_state):
                self.ougoing_uncontrollable_edges[from_state] = {}
            
            if not self.ougoing_uncontrollable_edges[from_state].has_key(action):
                self.ougoing_uncontrollable_edges[from_state][action] = []
                
            if not self.incoming_uncontrollable_edges.has_key(to_state):
                self.incoming_uncontrollable_edges[to_state] = {}
    
            if not self.incoming_uncontrollable_edges[to_state].has_key(action):
                self.incoming_uncontrollable_edges[to_state][action] = []
            
            self.ougoing_uncontrollable_edges[from_state][action].append(to_state)
            self.incoming_uncontrollable_edges[to_state][action].append(from_state)            
        
        self.transition_size += 1
        self.dirty = True
    
    def remove_transition(self, from_state, action, to_state):
        self.remove_transition_by_action_name(from_state, action.name, to_state)
        
    def remove_transition_by_action_name(self, from_state, action, to_state):
        if not self.has_transition(from_state, action, to_state):
            print 'automaton does not have transition ' + str(from_state) + " " + action \
            + " " + str(to_state)
            return
        
        self.outgoing_edges[from_state][action].remove(to_state)
        self.incoming_edges[to_state][action].remove(from_state)        
        
        if action.is_controllable:        
            self.outgoing_controllable_edges[from_state][action].remove(to_state)
            self.incoming_controllable_edges[to_state][action].remove(from_state)
        else:
            self.outgoing_uncontrollable_edges[from_state][action].remove(to_state)
            self.incoming_uncontrollable_edges[to_state][action].remove(from_state)
        
        self.transition_size -= 1
        self.dirty = True
        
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
        if not self.outgoing_edges.has_key(state):
            return 0
        
        d_out = 0
        
        for key in self.outgoing_edges[state].keys():
            d_out += len(self.outgoing_edges[state][key])
            
        return d_out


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
        
    def get_maximum_distance(self):
        if self.dirty == True:
            self.update()
            
        return self.max_distance
    
    def get_distances(self):
        if self.dirty == True:
            self.update()
            
        return self.distances
    
    def update(self):
        '''
        bellmann ford implementation
        '''
        self.max_distance = -1

        for s in self.states:
            self.distances[s] = -1
        
        self.distance[self.initial_state] = 0 
        
        for i in xrange(1, len(self.states) -1):
            for u in self.outgoing_edges.keys():
                for a in self.outgoing_edges[u].keys():
                    v = self.outgoing_edges[u][a]
                    if self.distances[u] + 1 < self.distances[v]:
                        self.distances[v] = self.distances[u] + 1
                        if self.max_distance < self.distances[v]:
                            self.max_distance = self.distances[v]
        
        self.dirty = False
        
        return
    
    def prune_at(self, k):
        if self.dirty == True:
            self.update()
            
        states_to_remove = []
        
        for s in self.states:
            if self.distances[s] > k:
                states_to_remove.append(s)
                
        for s in states_to_remove:
            self.remove_state(s)
        
        self.dirty = True
        
    def legal_nonrealizable_reduction(self, original_automaton):
        fixpoint_reached = False
        while not fixpoint_reached:
            fixpoint_reached = True
            for s in self.states:
                if self.get_out_degree(s) == 0 and not original_automaton.get_out_degree(s) == 0 or \
                self.get_noncontrollable_out_degree(s) == 0 and \
                not self.get_noncontrollable_out_degree(s) == original_automaton.get_noncontrollable_out_degree(s):
                    fixpoint_reached = False
                    self.remove_state(s) 
        
        
    def clone(self):
        new_instance = Automaton(self.actions, self.initial_state)
        
        for s in self.states:
            new_instance.add_state(s)
            
        for u in self.outgoing_edges.keys():
            for a in self.outgoing_edges[u].keys():
                for v in self.outgoing_edges[u][a]:
                    new_instance.add_transition(u, a, v)
                    
        return new_instance
    