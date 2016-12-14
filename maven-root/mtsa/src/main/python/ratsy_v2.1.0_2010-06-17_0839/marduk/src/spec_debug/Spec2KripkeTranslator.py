'''
Created on Dec 14, 2016

@author: mariano
'''
class KripkeStructure:
    def __init__(self, name, variables):
        self._name = name
        self._valuations = []
        self._variables = variables
        self._transitions = {}
        
    def get_name(self):
        return self._name
    
    def get_valuations(self):
        return self._valuations
    
    def add_valuation(self, valuation):
        self._valuations.append(valuation)
    
    def get_next_valuation_id(self):
        return len(self._valuations) + 1
    
    def get_variables(self):
        return self._variables
    
    def get_transitions(self):
        return self._transitions
    
    def add_transition(self, from_valuation, to_valuation):
        if not self._transitions.has_key(from_valuation.get_name()):
            self._transitions[from_valuation.get_name()] = []
        self._transitions[from_valuation.get_name()].append(to_valuation.get_name())
    
    def get_transitions_for_valuation(self, valuation):
        return self._transitions[valuation.get_name()]
    
    def contains_valuation(self, valuation):
        for v in self._valuations:
            if v.get_name() == valuation.get_name():
                return True
        return False

class KripkeValuation:
    def __init__(self, structure):
        self._name = structure.get_next_valuation_name()
        self._values = {}
        for v in structure.get_variables():
            self._values[v.name] = None
            
    def get_name(self):
        return self._name
    
    def get_values(self):
        return self._values
    
    def get_value(self, variable):
        return self._values[variable.name]
    
    def set_value(self, variable, value):
        self._values[variable.name] = value
    
class KripkeVariable:
    
    def __init__(self, name, isEnvironmental):
        self._name = name
        self._isEnvironmental = isEnvironmental
        
    def get_name(self):
        return self._name
    
    def get_is_environmental(self):
        return self._isEnvironmental

class KripkeObddState:
    def __init__(self, kripke_valuation, obdd):
        self._kripke_state = kripke_valuation
        self._obdd = obdd
        
    def get_kripke_valuation(self):
        return self._kripke_valuation
    
    def get_obdd(self):
        return self._obdd

class Spec2KripkeTranslator:
    def __init__(self, utils, kripke_name):
        self._utils = utils
        self._kripke = KripkeStructure(kripke_name, self._utils.get_in_out_vars())
        init_state = self._utils.get_init()
        valuation_obdd_pairs = self._get_valuation_obdd_pairs(init_state, self._kripke)
        for pair in valuation_obdd_pairs:
            valuation = pair.get_kripke_valuation()
            self._kripke.add_valuation(valuation)
            self._add_state_recursively(pair, self._kripke)
     
        
    def _get_valuation_obdd_pairs(self, bdd, kripke):
        if bdd.isZero():
            return []
        
        kripke_valuation = KripkeValuation(kripke)
        
        for var in self._utils.get_in_out_vars():
            (can_be_1, can_be_0) = self._utils.get_val(bdd, var, False)
            if can_be_1 and can_be_0:
                list_f = self._get_valuation_obdd_pairs(bdd * (~var.ps), kripke)
                
                list_t = self._get_valuation_obdd_pairs(bdd * (var.ps), kripke)
                
                list_f.extend(list_t)
                return list_f
            
            if can_be_1:
                kripke_valuation.set_value(var, True)
            else:
                kripke_valuation.set_value(var, False)
            
        return [KripkeObddState(kripke_valuation, bdd)]
    
    def get_Kripke(self):
        return self._kripke
    
    def _add_state_recursively(self, mixed_state, kripke):
        new_state = mixed_state.get_obdd() * self._utils.get_trans()
        valuation_obdd_pairs = self._get_valuation_obdd_pairs(new_state, kripke)
        for pair in valuation_obdd_pairs:
            valuation = pair.get_kripke_valuation()
            if not kripke.contains_valuation(valuation):
                kripke.add_valuation(valuation)
            kripke.add_transition(mixed_state.get_kripke_valuation(), valuation)
            self._add_state_recursively(pair, kripke)    
        