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
        self._valuations_values = {}
        
    def get_name(self):
        return self._name
    
    def get_valuations(self):
        return self._valuations
    
    def has_valuation_values(self, valuation):
        return self._valuations_values.has_key(valuation.get_values_string())
    
    def add_valuation(self, valuation):
        self._valuations.append(valuation)
        self._valuations_values[valuation.get_values_string()] = True
    
    def get_next_valuation_name(self):
        return str(len(self._valuations) + 1)
    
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
            
        self._values_str = None
            
    def get_name(self):
        return self._name
    
    def get_values(self):
        return self._values
    
    def get_value(self, variable):
        return self._values[variable.name]
    
    def set_value(self, variable, value):
        self._values[variable.name] = value
        self._values_str = None
        
    def get_values_string(self):
        if not self._values_str == None:
            return self._values_str
        values_str = ""
        for k in self._values.keys():
            values_str = values_str + str(self._values[k])
            
        return values_str
        
    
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
        self._kripke_valuation = kripke_valuation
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
    
    def get_kripke(self):
        return self._kripke
    
    #TODO: doesnt seem to be checking properly the already added states it cuts prematurely add_state_recursively calls
    def _add_state_recursively(self, mixed_state, kripke):
        new_state = mixed_state.get_obdd() * self._utils.get_trans()
        valuation_obdd_pairs = self._get_valuation_obdd_pairs(new_state, kripke)
        for pair in valuation_obdd_pairs:
            valuation = pair.get_kripke_valuation()
            had_valuation = kripke.has_valuation_values(valuation) 
            if not had_valuation:
                kripke.add_valuation(valuation)
            kripke.add_transition(mixed_state.get_kripke_valuation(), valuation)
            if not had_valuation:
                self._add_state_recursively(pair, kripke)    
        