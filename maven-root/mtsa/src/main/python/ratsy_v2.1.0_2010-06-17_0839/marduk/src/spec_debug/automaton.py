'''
Created on Oct 14, 2016

@author: mariano
'''



class Action:

    def __init__(self, name, is_controllable):
        self.name = name
        self.is_controllable = is_controllable
        
    def clone(self):
        return Action(self.name, self.is_controllable)
    
    def __str__(self):
        return self.name + ", " + ("C" if self.is_controllable else "U" )
    
class Transition(object):
    
    def __init__(self, from_state, action, to_state):
        self.from_state = from_state
        self.action = action
        self.to_state = to_state
        
    def __eq__(self, other):
        """Override the default Equals behavior"""
        if isinstance(other, self.__class__):
            return self.from_state == other.from_state and self.action.name == other.action.name \
                and self.to_state == other.to_state
        return NotImplementedError

    def __ne__(self, other):
        """Define a non-equality test"""
        if isinstance(other, self.__class__):
            return not self.__eq__(other)
        return NotImplementedError

    def __hash__(self):
        """Override the default hash behavior (that returns the id or the object)"""
        return hash(str(self.from_state) + self.action.name + str(self.to_state))
    
    def __str__(self):
        return "(" + str(self.from_state) + ">" + str(self.action.name) + ">" + str(self.to_state) + ")"        
        
class Automaton:
    
    def __init__(self, name, actions, initial_state):
        self.actions = {}
        for a in actions:
            self.actions[a.name] = a.is_controllable
        
        self.states = []
        self.states.append(initial_state)
        
        self.name = name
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
        if not state in self.states:
            self.states.append(state)
            self.dirty = True
            
    def remove_state(self, state):
        if state in self.states:
            self.states.remove(state)
            
            transitions_to_remove = []
                
            for u in self.outgoing_edges.keys():
                for a in self.outgoing_edges[u].keys():
                    for v in self.outgoing_edges[u][a]:
                        if u == state or v == state:
                            transitions_to_remove.append(Transition(u, Action(a, self.actions[a]), v))
            
            for t in transitions_to_remove:
                self.remove_transition(t.from_state, t.action, t.to_state)
                
            if self.outgoing_edges.has_key(state):
                self.outgoing_edges.pop(state)
            if self.outgoing_controllable_edges.has_key(state):
                self.outgoing_controllable_edges.pop(state)
            if self.outgoing_noncontrollable_edges.has_key(state):
                self.outgoing_noncontrollable_edges.pop(state)
            if self.incoming_edges.has_key(state):
                self.incoming_edges.pop(state)
            if self.incoming_controllable_edges.has_key(state):
                self.incoming_controllable_edges.pop(state)
            if self.incoming_noncontrollable_edges.has_key(state):
                self.incoming_noncontrollable_edges.pop(state)
                
            self.dirty  = True
            
    def has_state(self, state):
        return state in self.states
    
    def get_states_count(self):
        return len(self.states)
    
    def get_states_copy(self):
        return (s for s in self.states)
    
    def has_action(self, action):
        return self.actions.has_key(action.name)

    def has_action_by_name(self, action):
        return self.actions.has_key(action)
     
    def has_outgoing_label(self, from_state, action):
        if not self.outgoing_edges.has_key(from_state):
            return False
        if not self.outgoing_edges[from_state].has_key(action.name):
            return False
            
        return True     
        
    def has_transition(self, from_state, action, to_state):
        if not self.outgoing_edges.has_key(from_state):
            return False
        if not self.outgoing_edges[from_state].has_key(action.name):
            return False
            
        return to_state in self.outgoing_edges[from_state][action.name]
    
    def has_transition_by_action_name(self, from_state, action, to_state):
        if not self.outgoing_edges.has_key(from_state):
            return False
        if not self.outgoing_edges[from_state].has_key(action):
            return False
            
        return to_state in self.outgoing_edges[from_state][action]    
    
    def add_transition(self, from_state, action, to_state):
        if not self.has_action(action):
            #print 'automaton does not have action ' + action.name
            return        
        self.add_transition_by_action_name(from_state, action.name, action.is_controllable, to_state)
        
    def add_transition_by_action_name(self, from_state, action, is_controllable, to_state):
        
        if not self.outgoing_edges.has_key(from_state):
            self.outgoing_edges[from_state] = {}
        
        if not self.outgoing_edges[from_state].has_key(action):
            self.outgoing_edges[from_state][action] = []
            
        if not self.incoming_edges.has_key(to_state):
            self.incoming_edges[to_state] = {}

        if not self.incoming_edges[to_state].has_key(action):
            self.incoming_edges[to_state][action] = []
        
        self.outgoing_edges[from_state][action].append(to_state)
        self.incoming_edges[to_state][action].append(from_state)        
        
        if is_controllable:
            if not self.outgoing_controllable_edges.has_key(from_state):
                self.outgoing_controllable_edges[from_state] = {}
            
            if not self.outgoing_controllable_edges[from_state].has_key(action):
                self.outgoing_controllable_edges[from_state][action] = []
                
            if not self.incoming_controllable_edges.has_key(to_state):
                self.incoming_controllable_edges[to_state] = {}
    
            if not self.incoming_controllable_edges[to_state].has_key(action):
                self.incoming_controllable_edges[to_state][action] = []
            
            self.outgoing_controllable_edges[from_state][action].append(to_state)
            self.incoming_controllable_edges[to_state][action].append(from_state)
        else:
            if not self.outgoing_noncontrollable_edges.has_key(from_state):
                self.outgoing_noncontrollable_edges[from_state] = {}
            
            if not self.outgoing_noncontrollable_edges[from_state].has_key(action):
                self.outgoing_noncontrollable_edges[from_state][action] = []
                
            if not self.incoming_noncontrollable_edges.has_key(to_state):
                self.incoming_noncontrollable_edges[to_state] = {}
    
            if not self.incoming_noncontrollable_edges[to_state].has_key(action):
                self.incoming_noncontrollable_edges[to_state][action] = []
            
            self.outgoing_noncontrollable_edges[from_state][action].append(to_state)
            self.incoming_noncontrollable_edges[to_state][action].append(from_state)            
        
        self.transition_size += 1
        self.dirty = True
    
    def remove_transition(self, from_state, action, to_state):
        if not self.has_transition(from_state, action, to_state):
            #print 'automaton does not have transition ' + str(from_state) + " " + action.name \
            #+ " " + str(to_state)
            return
        self.remove_transition_by_action_name(from_state, action.name, action.is_controllable, to_state)
        
    def remove_transition_by_action_name(self, from_state, action, is_controllable, to_state):

        
        self.outgoing_edges[from_state][action].remove(to_state)
        self.incoming_edges[to_state][action].remove(from_state)        
        
        if is_controllable:        
            self.outgoing_controllable_edges[from_state][action].remove(to_state)
            self.incoming_controllable_edges[to_state][action].remove(from_state)
        else:
            self.outgoing_noncontrollable_edges[from_state][action].remove(to_state)
            self.incoming_noncontrollable_edges[to_state][action].remove(from_state)
        
        self.transition_size -= 1
        self.dirty = True
        
    def get_actions(self):
        return [Action(key, self.actions[key]) for key in self.actions.keys()]
        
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


    def get_mean_degree(self):
        n = self.get_states_count()
        d_out_count = 0
        for state in self.states:
            if not self.outgoing_edges.has_key(state):
                continue
            for key in self.outgoing_edges[state].keys():
                d_out_count += len(self.outgoing_edges[state][key])
            
        return (d_out_count / n)
    
    def get_mean_non_controllable_degree(self):
        n = 0
        d_out_count = 0
        for state in self.states:
            if not self.outgoing_noncontrollable_edges.has_key(state):
                continue
            n += 1
            for key in self.outgoing_noncontrollable_edges[state].keys():
                d_out_count += len(self.outgoing_noncontrollable_edges[state][key])
            
        return (d_out_count / n)        

    def get_controllable_states(self):
        return [s for s in self.states if self.get_noncontrollable_out_degree(s) == 0]
        
    def get_noncontrollable_states(self):
        return [s for s in self.states if self.get_noncontrollable_out_degree(s) > 0]
    
    def get_transitions(self):
        return self.get_controllable_transitions() + self.get_noncontrollable_transitions()
        
    def get_controllable_transitions(self):
        controllable_transitions = []
        
        for from_state in self.outgoing_controllable_edges.keys():
            for action in self.outgoing_controllable_edges[from_state].keys():
                for to_state in self.outgoing_controllable_edges[from_state][action]:
                    controllable_transitions.append(Transition(from_state, Action(action, self.actions[action]), to_state))
                    
        return controllable_transitions        
        
    def get_noncontrollable_transitions(self):
        noncontrollable_transitions = []
        
        for from_state in self.outgoing_noncontrollable_edges.keys():
            for action in self.outgoing_noncontrollable_edges[from_state].keys():
                for to_state in self.outgoing_noncontrollable_edges[from_state][action]:
                    noncontrollable_transitions.append(Transition(from_state, Action(action, self.actions[action]), to_state))
                    
        return noncontrollable_transitions
    
    def get_noncontrollable_state_transitions(self):
        noncontrollable_state_transitions = []
        
        for from_state in self.get_noncontrollable_states():
            for action in self.outgoing_edges[from_state].keys():
                for to_state in self.outgoing_edges[from_state][action]:
                    noncontrollable_state_transitions.append(Transition(from_state, Action(action, self.actions[action]), to_state))
                    
        return noncontrollable_state_transitions        
    
    def get_noncontrollable_state_transitions_strip_representatives(self):
        processed = []
        
        initial_strips_set = [[]]
        
        pending = [self.initial_state]
        strip_indexes = [0]
        
        
        while not len(pending) == 0:
            current_state = pending.pop()
            current_index = strip_indexes.pop()
            
            processed.append(current_state)
            
            out_degree = self.get_out_degree(current_state)
            
            if out_degree == 1:
                current_transitions = self.outgoing_edges[current_state]
                action_name = current_transitions.keys()[0]
                action = Action(action_name, self.actions[action_name])
                for to_state in current_transitions[action_name]:
                    current_transition = Transition(current_state, action, to_state)
                    initial_strips_set[current_index].append(current_transition)
                    if not to_state in processed:
                        pending.append(to_state)
                        strip_indexes.append(current_index)
            elif out_degree > 1:
                current_transitions = self.outgoing_edges[current_state]
                for action_name in current_transitions.keys():
                    for to_state in current_transitions[action_name]:                    
                        current_transition = Transition(current_state, Action(action_name, self.actions[action_name]), to_state)
                        new_strip = [current_transition]
                        initial_strips_set.append(new_strip)
                        if not to_state in processed:                        
                            pending.append(to_state)
                            strip_indexes.append(len(initial_strips_set) - 1)
        
        representatives = []
        
        for strip in initial_strips_set:
            for trans in strip:
                if not self.actions[trans.action.name]:
                    representatives.append(trans)
                    break
                
        return representatives
        
            
        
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
        
        self.distances[self.initial_state] = 0 
        
        for i in xrange(1, len(self.states)):
            for u in self.outgoing_edges.keys():
                if not self.distances[u] == -1:
                    for a in self.outgoing_edges[u].keys():
                        l = self.outgoing_edges[u][a]
                        for v in l:
                            if (self.distances[u] + 1) < self.distances[v] or self.distances[v] == -1:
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
   
    def is_legal_nonrealizable(self, original_automaton):
        for s in self.states:
            if self.get_out_degree(s) == 0 and not original_automaton.get_out_degree(s) == 0 or \
            self.get_noncontrollable_out_degree(s) == 0 and \
            not self.get_controllable_out_degree(s) == original_automaton.get_controllable_out_degree(s):
                return False
        return True
        
    def legal_nonrealizable_reduction(self, original_automaton):
        fixpoint_reached = False
        while not fixpoint_reached:
            fixpoint_reached = True
            for s in self.states:
                if self.get_out_degree(s) == 0 and not original_automaton.get_out_degree(s) == 0 or \
                self.get_noncontrollable_out_degree(s) == 0 and \
                not self.get_controllable_out_degree(s) == original_automaton.get_controllable_out_degree(s):
                    fixpoint_reached = False
                    self.remove_state(s) 
        
    def remove_unreachable_states(self):
        if self.dirty:
            self.update()
            
        states_to_remove = []
            
        for s in self.states:
            if self.distances[s] == -1:
                states_to_remove.append(s)
        
        for s in states_to_remove:
            self.remove_state(s)
        
        self.dirty = True
        
    def clone(self):
        actions_copy = []
        for name in self.actions.keys():
            actions_copy.append(Action(name, self.actions[name]))
            
        new_instance = Automaton(self.name, actions_copy, self.initial_state)
        
        for s in self.states:
            new_instance.add_state(s)
            
        for u in self.outgoing_edges.keys():
            for a in self.outgoing_edges[u].keys():
                for v in self.outgoing_edges[u][a]:
                    new_instance.add_transition(u, Action(a, self.actions[a]), v)
                    
        return new_instance
    
    
    def to_fsp(self, print_alphabet = False):
        if self.dirty:
            self.update()
        
        controllable_alphabet = ""
        alphabet = ""
        for a in self.actions:
            if len(alphabet) > 0:
                alphabet += ", "
            alphabet += a
            if self.actions[a]:
                if len(controllable_alphabet) > 0:
                    controllable_alphabet += ", "
                controllable_alphabet += a
                
        automaton_fsp = "/***\n\tAutomatically generated Automaton for: " + self.name +"  \n*/\n\n"
        if print_alphabet:
            automaton_fsp += "set Alphabet = {" + alphabet + "}\n"
            automaton_fsp += "set Controllable = {" + controllable_alphabet + "}\n\n"
             
        automaton_fsp += self.name + " = " + self.name + "_" +  str(self.initial_state)
        
        for u in self.outgoing_edges.keys():
            
            state_trans_string = ""
            
            for a in self.outgoing_edges[u].keys():
                for v in self.outgoing_edges[u][a]:
                    if len(state_trans_string) > 0:
                        state_trans_string += " | "
                    state_trans_string += a + " -> " + self.name + "_" + str(v).replace("-","M")
                    
            if len(state_trans_string) > 0:
                automaton_fsp += ",\n" + self.name + "_" + str(u).replace("-","M") + "= (" + state_trans_string + ")"
            
        automaton_fsp += ".\n\n"
        
        return automaton_fsp
    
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
    
    automaton_1.add_transition(0, c1, 1)
    automaton_1.add_transition(1, u1, 1)
    automaton_1.add_transition(0, c2, 2)
    automaton_1.add_transition(2, g, 2)
    
    print automaton_1.to_fsp()

    automaton_2 = automaton_1.clone()
    
    automaton_2.name = "Automaton_2"
    
    print automaton_2.to_fsp()
    
    print "max dist: " + str(automaton_2.get_maximum_distance())

    automaton_3 = automaton_1.clone()
    
    automaton_3.name = "Extended_Automaton"

    automaton_3.add_state(3)
    automaton_3.add_state(4)

    automaton_3.add_transition(1, u2, 3)
    automaton_3.add_transition(3, g, 3)
    automaton_3.add_transition(2, u1, 4)
    automaton_3.add_transition(4, u1, 4)
    
    print automaton_3.to_fsp()
    
    print "max dist: " + str(automaton_3.get_maximum_distance())
    
    automaton_4 = automaton_3.clone()
    
    automaton_4.prune_at(1)
    
    automaton_4.name = "Extended_Automaton_Pruned"
    
    print automaton_4.to_fsp()
    
    print "max dist: " + str(automaton_4.get_maximum_distance())
    
    automaton_5 = automaton_3.clone()
    
    automaton_5.name = "Extended_Automaton_Legal"
    
    automaton_5.add_state(5)
    automaton_5.add_state(6)
    automaton_5.add_state(7)
    
    automaton_5.add_transition(4, u2, 5)
    automaton_5.add_transition(5, c1, 6)
    automaton_5.add_transition(5, c2, 7)
    automaton_5.add_transition(7, u1, 7)
    automaton_5.add_transition(6, g, 6)
    
    print automaton_5.to_fsp()
    
    original_automaton = automaton_5.clone()
    
    automaton_5.remove_state(6)
    automaton_5.legal_nonrealizable_reduction(original_automaton)
    automaton_5.remove_unreachable_states()
    
    print automaton_5.to_fsp()    

if __name__ == "__main__": main()
              