'''
Created on Dec 14, 2016

@author: mariano
'''
from __builtin__ import True
class KripkeStructure:
    def __init__(self, name, variables):
        self._name = name
        self._valuations = {}
        self._is_initial_valuation = {}
        self._variables = variables
        self._transitions = {}
        self._valuations_values = {}
        
    def get_name(self):
        return self._name
    
    def get_valuations(self):
        return self._valuations
    
    def has_valuation_values(self, valuation):
        return self._valuations_values.has_key(valuation.get_values_string())
    
    def get_valuation_by_values(self, valuation):
        if not self.has_valuation_values(valuation):
            return None
        return self._valuations_values[valuation.get_values_string()]
    
    def add_valuation(self, valuation, is_initial):
        if not self._valuations_values.has_key(valuation.get_values_string()):
            self._valuations[valuation.get_name()] = valuation
            self._is_initial_valuation[valuation.get_name()] = is_initial
            self._valuations_values[valuation.get_values_string()] = valuation
    
    def get_next_valuation_name(self):
        return str(len(self._valuations) + 1)
    
    def get_variables(self):
        return self._variables
    
    def get_transitions(self):
        return self._transitions
    
    def add_transition(self, from_valuation, to_valuation):
        if not self._transitions.has_key(from_valuation.get_name()):
            self._transitions[from_valuation.get_name()] = []
        if not to_valuation.get_name() in self._transitions[from_valuation.get_name()]:
            self._transitions[from_valuation.get_name()].append(to_valuation.get_name())
    
    def get_transitions_for_valuation(self, valuation):
        return self._transitions[valuation.get_name()]
    
    def contains_valuation(self, valuation):
        for v in self._valuations:
            if v.get_name() == valuation.get_name():
                return True
        return False
    
    def __str__(self):
        kripke_str = "***" + self._name + "***\nvariables:\n"
        for var in self._variables:
            if var.type == 1:
                kripke_str += var.name + "(E)\n"
            else:
                kripke_str += var.name + "(S)\n"
            
        kripke_str += "\ntransitions:\n"
        for from_key in self._transitions.keys():
            if self._is_initial_valuation[from_key]:
                kripke_str += "(i)"            
            kripke_str  += self._valuations[from_key].get_values_string() + "->("
            first_target = True
            for to_key in self._transitions[from_key]:
                if first_target:
                    first_target = False
                else:
                    kripke_str += ","
                kripke_str += self._valuations[to_key].get_values_string()
            kripke_str += ")\n"
        return kripke_str
            
            
        

class KripkeValuation:
    def __init__(self, structure):
        self._name = structure.get_next_valuation_name()
        self._values = {}
        self._variables = structure.get_variables()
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
        for v in self._variables:
            k = v.name
            if self._values[k]:
                values_str = values_str + "1"
            else:
                values_str = values_str + "0"
            
        return values_str
    
    def __str__(self):
        return self.get_values_string()
        
    
class KripkeVariable:
    
    def __init__(self, name, isEnvironmental):
        self._name = name
        self._isEnvironmental = isEnvironmental
        
    def get_name(self):
        return self._name
    
    def get_is_environmental(self):
        return self._isEnvironmental
    
    def __str__(self):
        if self._isEnvironmental:
            return self._name + "(E)"
        else:
            return self._name + "(S)"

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
            self._kripke.add_valuation(valuation, True)
            self._add_state_recursively(pair, self._kripke)
            
        self._assumptions = self._utils.get_assumptions()
        self._guarantees = self._utils.get_guarantees()
        
        
        
        self._lts_content = "//Automatic GS->LTS Translation for " + kripke_name + "\n"
        
        self._ass_strings = []
        self._guarantees_strings = []
        
        self._process_assumptions()
        self._process_guarantees()
        
        self._lts_content += "//Automatic GS->LTS Translation for " + kripke_name + "\n"
        
     
    def _process_assumptions(self):
        processed_valuations = {}
        for ass in self._assumptions:
            valuation_obdd_pairs = self._get_valuation_obdd_pairs(ass, self._kripke)
            current_assumption = []
            for pair in valuation_obdd_pairs:
                valuation = pair.get_kripke_valuation()
                if not processed_valuations.has_key(valuation.get_values_string()):
                    processed_valuations[valuation.get_values_string()] = valuation
                    current_assumption.append(self._fluent_parse_valuation(valuation))
            current_assumption_string = ""
            first_element = True
            for element in current_assumption:
                if first_element:
                    first_element = False
                else:
                    current_assumption_string += " || "
                current_assumption_string += "(" + element + ")"
            self._ass_strings.append(current_assumption_string)
                
    def _process_guarantees(self):
        processed_valuations = {}
        for guarantee in self._guarantees:
            valuation_obdd_pairs = self._get_valuation_obdd_pairs(guarantee, self._kripke)
            current_guarantee = []
            for pair in valuation_obdd_pairs:
                valuation = pair.get_kripke_valuation()
                if not processed_valuations.has_key(valuation.get_values_string()):
                    processed_valuations[valuation.get_values_string()] = valuation
                    current_guarantee.append(self._fluent_parse_valuation(valuation))
            current_guarantee_string = ""
            first_element = True
            for element in current_guarantee:
                if first_element:
                    first_element = False
                else:
                    current_guarantee_string += " || "
                current_guarantee_string += "(" + element + ")"
            self._guarantees_strings.append(current_guarantee_string)        
        
    def _fluent_parse_valuation(self, valuation):
        first_value = True
        fluent_string = ""
        for var in self._kripke.get_variables():
            value = valuation.get_value(var)
            if first_value:
                first_value = False
            else:
                fluent_string += " && "
                
            if not value:
                fluent_string += "!"
            fluent_string += "f_" + var.name
        return fluent_string
        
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
        new_state = self._utils.swap_present_next(new_state)
        new_state = self._utils.keep_only_present(new_state)
        if (new_state * self._utils.sys_trans).isZero():
            return                
        
        valuation_obdd_pairs = self._get_valuation_obdd_pairs(new_state, kripke)
        for pair in valuation_obdd_pairs:
            valuation = pair.get_kripke_valuation()
            
            had_valuation = kripke.has_valuation_values(valuation) 
            if not had_valuation:
                kripke.add_valuation(valuation, False)
            else:
                valuation = kripke.get_valuation_by_values(valuation)
            kripke.add_transition(mixed_state.get_kripke_valuation(), valuation)
            if not had_valuation:
                self._add_state_recursively(pair, kripke)    
        