'''
Created on Dec 14, 2016

@author: mariano
'''
import time
from __builtin__ import True
from xml.dom.minidom import parse, parseString
import re

class KripkeStructure:
    def __init__(self, name, variables):
        self._name = name
        self._valuations = {}
        self._variables = variables
        self._transitions = {}
        self._valuations_values = {}
        self._initial_valuations = []
        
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
    
    def get_initial_valuations(self):
        return self._initial_valuations
    
    def add_initial_valuation(self, valuation):
        self._initial_valuations.append(valuation)
    
    def add_valuation(self, valuation):
        if not self._valuations_values.has_key(valuation.get_values_string()):
            self._valuations[valuation.get_values_string()] = valuation
            self._valuations_values[valuation.get_values_string()] = valuation
    
    def get_variables(self):
        return self._variables
    
    def get_transitions(self):
        return self._transitions
    
    def add_transition(self, from_valuation, to_valuation):
        if not self._transitions.has_key(from_valuation.get_values_string()):
            self._transitions[from_valuation.get_values_string()] = []
        if not to_valuation.get_values_string() in self._transitions[from_valuation.get_values_string()]:
            self._transitions[from_valuation.get_values_string()].append(to_valuation.get_values_string())
    
    def get_transitions_for_valuation(self, valuation):
        return self._transitions[valuation.get_values_string()]
    
    def contains_valuation(self, valuation):
        for v in self._valuations:
            if v.get_values_string() == valuation.get_values_string():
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
        self._values = {}
        self._structure = structure
        self._variables = structure.get_variables()
        for v in structure.get_variables():
            self._values[v.name] = None

            
        self._values_str = None
    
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
            elif self._values[k] is None:
                values_str = values_str + "X"
            else:
                values_str = values_str + "0"
            
        return values_str
    
    def clone(self):
        new_valuation = KripkeValuation(self._structure)
        for v in self._variables:
            new_valuation.set_value(v, self.get_value(v))
        return new_valuation
    
    def __str__(self):
        return self.get_values_string()

            
            
class KripkeEnvironmentValuation(KripkeValuation):
    def __init__(self, structure):
        #call super constructor
        KripkeValuation.__init__(self, structure)
        self._input_vars = []
        for v in structure.get_variables():
            if v.type == 1:
                self._input_vars.append(v)
                self._values[v.name + "'"] = None        

    def get_next_input_value(self, variable):
        return self._values[variable.name + "'"]

    def set_next_input_value(self, variable, value):
        self._values[variable.name + "'"] = value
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
        
        for v in self._input_vars:
            k = v.name + "'"
            if self._values[k]:
                values_str = values_str + "1"
            else:
                values_str = values_str + "0"
            
        return values_str  
    
    def clone(self):      
        new_valuation = KripkeEnvironmentValuation(self._structure)
        for v in self._variables:
            new_valuation.set_value(v, self.get_value(v))
        for v in self._input_vars:
            new_valuation.set_next_input_value(v, self.get_nex_input_value(v))
        return new_valuation         
    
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
    def __init__(self, utils, kripke_name,):
        self._utils = utils
        self._kripke = KripkeStructure(kripke_name, self._utils.get_in_out_vars())
        init_state_bdd = self._utils.get_init()
        valuation_obdd_pairs = self._get_valuation_obdd_pairs(init_state_bdd)
        
        self._processing_counter = 0
        self._starttime = time.clock()
        self._deltatime = time.clock()
        self._pending = []
        self._pending_is_environmental = []
                
        
        print "getting explicit representation of the specification"
        print "there will be at most " + str(2**len(self._kripke.get_variables())) + " states"
        
        for pair in valuation_obdd_pairs:
            valuation = pair.get_kripke_valuation()
            self._kripke.add_valuation(valuation)
            self._kripke.add_initial_valuation(valuation)
            self._pending.append(pair)
            self._pending_is_environmental.append(True)
            
        self._add_states()
            
        
            
        self._assumptions = self._utils.get_assumptions()
        self._guarantees = self._utils.get_guarantees()
        
        self._lts_initial_transitions = {}
        self._lts_transitions = {}
        
        
        self._ass_strings = []
        self._guarantees_strings = []
        
        self._alphabet = []
        self._controllable_alphabet = []
        self._fluents = []
        self._asserts = []
        
        self._automaton_content = ""
        
        self._process_alphabet()
        self._process_fluents()
        
        dom = parse(self._utils.input_file)

        # self.__non_deadlock_nodes = []
        # self.__controllable_blocks = []
        # self.__states_to_transitions = {}
        # self.__transitions_to_states = {}
        
        
        print "Processing assumptions"
        
        self._processing_counter = 0
        self._starttime = time.clock()
        self._deltatime = time.clock()        
        self._process_assumptions(dom)
        
        print "Processing guarantees"
        self._processing_counter = 0
        self._starttime = time.clock()
        self._deltatime = time.clock()        
        self._process_guarantees(dom)
        
        self._process_automaton()
        
        self._process_content(kripke_name)
        

    def _process_alphabet(self):
        self._alphabet.append("__tick__")
        for var in self._utils.get_output_vars():
            var_up_name = var.name + "_up"
            var_down_name = var.name + "_down"
            self._alphabet.append(var_up_name)
            self._alphabet.append(var_down_name)
            self._controllable_alphabet.append(var_up_name)
            self._controllable_alphabet.append(var_down_name)
        
        for var in self._utils.get_input_vars():
            var_up_name = var.name + "_up"
            var_down_name = var.name + "_down"
            self._alphabet.append(var_up_name)
            self._alphabet.append(var_down_name)            
            
            
    def _process_fluents(self):
        for var in self._utils.get_in_out_vars():
            fluent_name = "F_" + var.name
            assert_name = "A_F_" + var.name
            self._fluents.append("fluent " + fluent_name + " =<" + var.name + "_up, " + var.name + "_down>")
            self._asserts.append("assert " + assert_name + " =" + fluent_name)

    def _replace_signals_with_fluents(self, property_string):
        p_zeroed_name = re.compile('(\\w*)=0')
        p_oneed_name = re.compile('(\\w*)=1')
        p_implied_names = re.compile('(\\w*)->(\\w*)')
        property_string = p_zeroed_name.sub('!A_F_\\1', property_string)
        property_string = p_oneed_name.sub('A_F_\\1', property_string)
        property_string = p_implied_names.sub('A_F_\\1->A_F_\\2', property_string)
        return property_string

    def _process_assumptions(self, dom):
        
        
        processed_valuations = {}
        index = 0
        
        for req in dom.getElementsByTagName("requirement"):
            toggled = req.getElementsByTagName("toggled")[0].firstChild
            if toggled.nodeValue.count("0") > 0:
                # The requirement is not enabled.
                continue
            kind = req.getElementsByTagName("kind")[0].firstChild
            if kind.nodeValue.count("G") > 0:
                continue

            property = req.getElementsByTagName("property")[0].firstChild
            property_string = property.nodeValue.lstrip().rstrip().replace(" ", "")
            
            if property_string.find("G(F(") < 0:
                continue
            
            if property_string.find("TRUE") > 0:
                continue            
            
            property_string = property_string.replace("G(F(", "((")
            current_assumption_string = self._replace_signals_with_fluents(property_string)
            if len(current_assumption_string) > 0:
                self._asserts.append("assert ASS_" + str(index) + "= (" + current_assumption_string + ")")
                self._ass_strings.append("ASS_" + str(index))
                index += 1

        '''
        for ass in self._assumptions:

           
            valuation_obdd_pairs = self._get_valuation_obdd_pairs(ass)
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
                    current_assumption_string += "||"
                current_assumption_string += "(" + element + ")"
        '''
        '''
        for ass in self._assumptions:            
            current_assumption_string = self._get_shannon_expression(ass, True)
            if len(current_assumption_string) > 0:
                self._asserts.append("assert ASS_" + str(index) + "= (" + current_assumption_string + ")")
                self._ass_strings.append("ASS_" + str(index))
                index += 1
        '''
                
    def _process_guarantees(self, dom):
        processed_valuations = {}
        index = 0
        
        processed_valuations = {}
        index = 0
        
        for req in dom.getElementsByTagName("requirement"):
            toggled = req.getElementsByTagName("toggled")[0].firstChild
            if toggled.nodeValue.count("0") > 0:
                # The requirement is not enabled.
                continue
            kind = req.getElementsByTagName("kind")[0].firstChild
            if kind.nodeValue.count("A") > 0:
                continue

            property = req.getElementsByTagName("property")[0].firstChild
            property_string = property.nodeValue.lstrip().rstrip().replace(" ", "")
            
            if property_string.find("G(F(") < 0:
                continue
            
            if property_string.find("FALSE") > 0:
                continue
            
            property_string = property_string.replace("G(F(", "((")
            current_guarantee_string = self._replace_signals_with_fluents(property_string)
            if len(current_guarantee_string) > 0:
                self._asserts.append("assert GOAL_" + str(index) + "= (" + current_guarantee_string + ")")
                self._guarantees_strings.append("GOAL_" + str(index))
                index += 1  
                        
        #for guarantee in self._guarantees:
            '''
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
                    current_guarantee_string += "||"
                current_guarantee_string += "(" + element + ")"
            '''
            '''
            current_guarantee_string = self._get_shannon_expression(guarantee, True)
            if len(current_guarantee_string) > 0:
                self._asserts.append("assert GOAL_" + str(index) + "= (" + current_guarantee_string + ")")
                self._guarantees_strings.append("GOAL_" + str(index))
                index += 1  
            '''              
                
    def _get_shannon_expression(self, bdd, current_valuation):
        return self._get_shannon_expression_recursively(self._utils.get_in_out_vars(), bdd, current_valuation)
                    
    def _get_shannon_expression_recursively(self, vars_to_check, bdd, current_valuation):
        if bdd.isZero():
            return ""
        
        self._processing_counter += 1
                
        
        if self._processing_counter % 100000 == 0:
            total_time = time.clock() - self._starttime
            partial_time = time.clock() - self._deltatime
            self._deltatime = time.clock()
            print "processed " + str(self._processing_counter) + " steps of shannon valuation"
            print "%.4f s since process started %.4f since last block" % (total_time, partial_time)        
        
        
        vars_to_check_copy = [v for v in vars_to_check]
        
        shannon_expression = ""
        
        for var in vars_to_check_copy:
            (can_be_1, can_be_0) = self._utils.get_val(bdd, var, True)
            if can_be_1 and can_be_0:
                
                false_bdd = bdd * (~var.ns)
                true_bdd = bdd * (var.ns)

                bdd = None
                
                vars_to_check_copy.remove(var)
                
                if len(vars_to_check_copy) > 0:
                    true_side = self._get_shannon_expression_recursively(vars_to_check_copy, true_bdd, current_valuation)
                    false_side = self._get_shannon_expression_recursively(vars_to_check_copy, false_bdd, current_valuation)
                else:
                    true_side = ""
                    false_side = ""
                
                if len(true_side) == 0 and len(false_side) == 0:
                    return shannon_expression
                
                if len(true_side) > 0:
                    shannon_expression += "(" + self._get_fluent_value(var, True) +"&&"+ true_side + ")"
                else:
                    shannon_expression += self._get_fluent_value(var, True)
                shannon_expression += "||"
                if len(false_side) > 0:
                    shannon_expression += "(" + self._get_fluent_value(var, False) +"&&" +  + ")"
                else:
                    shannon_expression += self._get_fluent_value(var, False)
                return shannon_expression
            
            if can_be_1:
                vars_to_check_copy.remove(var)
                if len(vars_to_check_copy) > 0:
                    inner_expression = self._get_shannon_expression_recursively(vars_to_check_copy, bdd, current_valuation)
                else:
                    inner_expression = ""
                    print "1"
                if len(inner_expression) > 0: 
                    shannon_expression += "(" + self._get_fluent_value(var, True) +"&&"+ inner_expression + ")"
                else:
                    shannon_expression += self._get_fluent_value(var, True)
                return shannon_expression
            else:
                vars_to_check_copy.remove(var)
                if len(vars_to_check_copy) > 0:
                    inner_expression = self._get_shannon_expression(vars_to_check_copy, bdd, current_valuation)
                else:
                    inner_expression = ""   
                    print "0"             
                if len(inner_expression) > 0:
                    shannon_expression += "(" + self._get_fluent_value(var, False) +"&&"+ inner_expression + ")"
                else:
                    shannon_expression += self._get_fluent_value(var, False)
                return shannon_expression
        return shannon_expression
        
    def _get_fluent_value(self, var, value):
        fluent_value = ""
        if not value:
            fluent_value += "!"
        return fluent_value + "F_" + var.name
                    

        
    def _fluent_parse_valuation(self, valuation):
        first_value = True
        fluent_string = ""
        for var in self._kripke.get_variables():
            value = valuation.get_value(var)
            if first_value:
                first_value = False
            else:
                fluent_string += " && "
                
            fluent_string += self._get_fluent_value(var, value)
        return fluent_string

    def _process_automaton(self):
        first_element = True
        
        kripke = self._kripke
        

        for elem in kripke.get_initial_valuations():
            single_valuation = KripkeValuation(self._kripke)
            for v in self._kripke.get_variables():
                single_valuation.set_value(v, elem.get_value(v))
            self._decompose_single_state(single_valuation)


        first_transition = True
        automaton_string = "Automaton=("
        for l in self._lts_initial_transitions["Automaton"]:
            if first_element:
                first_element = False
            else:
                automaton_string += "|"
            automaton_string += l
        automaton_string += "),\n"    
        
        first_transition = True        
        for k in self._lts_initial_transitions.keys():
            if k == "Automaton":
                continue
            if first_transition:
                first_transition = False
            else:
                automaton_string += ",\n"
            automaton_string += "S_0_" + k +"="
            
            if len(self._lts_initial_transitions.get(k))<=0:
                automaton_string += "ERROR"
            else:
                first_element = True
                automaton_string += "("
                for l in self._lts_initial_transitions.get(k):
                    if first_element:
                        first_element = False
                    else:
                        automaton_string += "|"
                    automaton_string += l
                automaton_string += ")"
            
        transitions = kripke.get_transitions()
            
        if len(transitions.keys()) <= 0:
            automaton_string +=".\n"
            self._automaton_content = automaton_string
            return
        else:
            automaton_string += ",\n"
        
        for k in transitions.keys():
            if len(transitions.get(k))>0:
                for l in transitions.get(k):
                    s_i_valuation = kripke.get_valuations()[k]
                    s_j_valuation = kripke.get_valuations()[l]
                    name_j = s_j_valuation.get_values_string()
                    if isinstance(s_j_valuation, KripkeEnvironmentValuation):
                        s_j_valuation = self._compress_environment_valuation(s_j_valuation)
                        self._decompose_state_delta(s_i_valuation, s_j_valuation, True, name_j)
                    elif isinstance(s_i_valuation, KripkeEnvironmentValuation):
                        s_i_valuation = self._compress_environment_valuation(s_i_valuation)
                        self._decompose_state_delta(s_i_valuation, s_j_valuation, False, name_j)
                    else:
                        self._decompose_state_delta(s_i_valuation, s_j_valuation, True, name_j)
                        self._decompose_state_delta(s_i_valuation, s_j_valuation, False, name_j)
        
        first_transition = True
        for k in self._lts_transitions.keys():
            if first_transition:
                first_transition = False
            else:
                automaton_string += ",\n"
            automaton_string += "S_" + k +"="
            
            if len(self._lts_transitions.get(k))<=0:
                automaton_string += "ERROR"
            else:
                first_element = True
                automaton_string += "("
                for l in self._lts_transitions.get(k):
                    if first_element:
                        first_element = False
                    else:
                        automaton_string += "|"
                    automaton_string += l
                automaton_string += ")"
        automaton_string += ".\n"
        self._automaton_content = automaton_string
        return
    
    def _compress_environment_valuation(self, valuation):
        new_valuation = KripkeValuation(self._kripke)
        
        for var in self._kripke.get_variables():
            if var.type == 1:
                new_valuation.set_value(var, valuation.get_next_input_value(var))
            else:
                new_valuation.set_value(var, valuation.get_value(var))
                
        return new_valuation


    #tengo que poner nombre de valuacion a los estados intermedios!!!!
    def _decompose_state_delta(self, s_i, s_j, is_input, name_j):
        delta_string = ""
        if is_input:
            new_valuation = KripkeEnvironmentValuation(self._kripke)
            for v in self._kripke.get_variables():
                new_valuation.set_value(v, s_i.get_value(v))
                if v.type == 1:
                    new_valuation.set_next_input_value(v, s_i.get_value(v))
            
        else:
            new_valuation = s_i.clone()
        
        current_key = new_valuation.get_values_string()
        

        for v in self._kripke.get_variables():
            if not self._lts_transitions.has_key(current_key):
                self._lts_transitions[current_key] = []
            if is_input and not v.type == 1:
                continue
            if not is_input and v.type == 1:
                continue            
            if s_i.get_value(v) == s_j.get_value(v):
                continue
            if is_input:
                new_valuation.set_next_input_value(v, s_j.get_value(v))
            else:            
                new_valuation.set_value(v, s_j.get_value(v))
            if s_i.get_value(v):
                delta_string += v.name + "_down"
            else:
                delta_string += v.name + "_up"
            delta_string += "->S_" + new_valuation.get_values_string()
            if not delta_string in self._lts_transitions[current_key]:
                self._lts_transitions[current_key].append(delta_string)
            delta_string = ""
            current_key = new_valuation.get_values_string()
            
        

    def _decompose_single_state(self, s_i):
        delta_string = ""
        new_valuation = KripkeValuation(self._kripke)
        current_key = "Automaton"
        count_vars = 0
        for v in self._kripke.get_variables():
            count_vars += 1
            if not self._lts_initial_transitions.has_key(current_key):
                self._lts_initial_transitions[current_key] = []
            new_valuation.set_value(v, s_i.get_value(v))         
            if s_i.get_value(v):
                delta_string += v.name + "_up"
            else:
                delta_string += v.name + "_down"
            if count_vars < len(self._kripke.get_variables()):
                delta_string += "->S_0_" + new_valuation.get_values_string()
            else:
                delta_string += "->S_" + new_valuation.get_values_string()
            if not delta_string in self._lts_initial_transitions[current_key]:
                self._lts_initial_transitions[current_key].append(delta_string)
            delta_string = ""
            current_key = new_valuation.get_values_string()                
                

            
        
    def _process_content(self, kripke_name):
        self._lts_content = "//Automatic GS->LTS Translation for " + kripke_name + "\n"
        
        self._lts_content += "//Alphabets\n"
        alphabet = ""
        first_element = True
        
        for elem in self._alphabet: 
            if first_element:
                first_element = False
            else:
                alphabet += ","
            alphabet += elem
            
        self._lts_content += "set Alphabet = {" + alphabet + "}\n"
        
        controllable_alphabet = ""
        first_element = True
        
        for elem in self._controllable_alphabet: 
            if first_element:
                first_element = False
            else:
                controllable_alphabet += ","
            controllable_alphabet += elem
            
        self._lts_content += "set Controllable_Alphabet = {" + controllable_alphabet + "}\n"
        
        self._lts_content += "//Fluents\n"
        
        for elem in self._fluents:
            self._lts_content += elem + "\n"
            
        self._lts_content += "//Asserts\n"
        
        for elem in self._asserts:
            self._lts_content += elem + "\n"                     
        
        self._lts_content += "//Automaton\n" + self._automaton_content + "\n"
        
        self._lts_content += "//Controller\ncontroller ||C = (Automaton)~{G1}.\n"
        
        assumptions = ""
        first_element = True
        for elem in self._ass_strings: 
            if first_element:
                first_element = False
            else:
                assumptions += ","
            assumptions += elem
            
        guarantees = ""
        first_element = True
        for elem in self._guarantees_strings: 
            if first_element:
                first_element = False
            else:
                guarantees += ","
            guarantees += elem            
        
        self._lts_content += "//Goal\ncontrollerSpec G1 = {\n\tassumption = {" + assumptions + "}\n\tliveness = {" + guarantees + "}\n\tcontrollable={Controllable_Alphabet}\n}\n"
        
        self._lts_content += "//Automatic GS->LTS Translation for " + kripke_name + "\n"        

    def _get_input_valuation_obdd_pairs(self, bdd, current_valuation):
        if bdd.isZero():
            return []
        
        kripke_valuation = KripkeEnvironmentValuation(self._kripke)
        
        for var in self._utils.get_in_out_vars():
            kripke_valuation.set_value(var, current_valuation.get_value(var))
        
        for var in self._utils.get_input_vars():
            (can_be_1, can_be_0) = self._utils.get_val(bdd, var, True)
            if can_be_1 and can_be_0:
                
                false_bdd = bdd * (~var.ns)
                true_bdd = bdd * (var.ns)

                kripke_valuation = None
                bdd = None
                
                list_f = self._get_input_valuation_obdd_pairs(false_bdd, current_valuation)
                
                list_t = self._get_input_valuation_obdd_pairs(true_bdd, current_valuation)
                
                list_f.extend(list_t)
                return list_f
            
            if can_be_1:
                kripke_valuation.set_next_input_value(var, True)
            else:
                kripke_valuation.set_next_input_value(var, False)
            
        return [KripkeObddState(kripke_valuation, bdd)]
        
    def _get_output_valuation_obdd_pairs(self, bdd, current_valuation):
        if bdd.isZero():
            return []
        
        kripke_valuation = KripkeValuation(self._kripke)
        
        for var in self._utils.get_input_vars():
            if current_valuation.get_next_input_value(var):
                bdd = bdd * var.ps
                kripke_valuation.set_value(var, True)
            else:
                bdd = bdd * ~var.ps
                kripke_valuation.set_value(var, False)                
                
        for var in self._utils.get_output_vars():
            (can_be_1, can_be_0) = self._utils.get_val(bdd, var, False)
            if can_be_1 and can_be_0:
                list_f = self._get_output_valuation_obdd_pairs(bdd * (~var.ps), current_valuation)
                
                list_t = self._get_output_valuation_obdd_pairs(bdd * (var.ps), current_valuation)
                
                list_f.extend(list_t)
                return list_f
            
            if can_be_1:
                kripke_valuation.set_value(var, True)
            else:
                kripke_valuation.set_value(var, False)
            
     
            
        return [KripkeObddState(kripke_valuation, bdd)]
    
    def _get_valuation_obdd_pairs(self, bdd):
        if bdd.isZero():
            return []
        
        kripke_valuation = KripkeValuation(self._kripke)
        
        for var in self._utils.get_in_out_vars():
            (can_be_1, can_be_0) = self._utils.get_val(bdd, var, False)
            if can_be_1 and can_be_0:
                list_f = self._get_valuation_obdd_pairs(bdd * (~var.ps))
                
                list_t = self._get_valuation_obdd_pairs(bdd * (var.ps))
                
                list_f.extend(list_t)
                return list_f
            
            if can_be_1:
                kripke_valuation.set_value(var, True)
            else:
                kripke_valuation.set_value(var, False)
            
     
            
        return [KripkeObddState(kripke_valuation, bdd)]    
    
    def get_kripke(self):
        return self._kripke
    
    def get_content(self):
        return self._lts_content
    
    def _add_states(self):
        
        while len(self._pending) > 0:
            mixed_state = self._pending.pop()
            is_environmental = self._pending_is_environmental.pop()
            self._processing_counter += 1
                    
            
            if self._processing_counter % 1000 == 0:
                total_time = time.clock() - self._starttime
                partial_time = time.clock() - self._deltatime
                self._deltatime = time.clock()
                print "processed " + str(self._processing_counter) + " states"
                print "%.4f s since process started %.4f since last block" % (total_time, partial_time)
            
            previous_valuation = mixed_state.get_kripke_valuation()
            if is_environmental:
                new_state = mixed_state.get_obdd() * self._utils.get_env_trans()
            else:
                new_state = mixed_state.get_obdd() * self._utils.get_sys_trans()
                new_state = self._utils.swap_present_next(new_state)
                new_state = self._utils.keep_only_present(new_state)
                
            mixed_state = None
            
            if (new_state * self._utils.sys_trans).isZero():
                return                
            
            if is_environmental:
                valuation_obdd_pairs = self._get_input_valuation_obdd_pairs(new_state, previous_valuation)
            else:
                valuation_obdd_pairs = self._get_output_valuation_obdd_pairs(new_state, previous_valuation)
    
            new_state = None
                
            for pair in valuation_obdd_pairs:
                valuation = pair.get_kripke_valuation()
                
                had_valuation = self._kripke.has_valuation_values(valuation) 
                if not had_valuation:
                    self._kripke.add_valuation(valuation)
                else:
                    valuation = self._kripke.get_valuation_by_values(valuation)
                self._kripke.add_transition(previous_valuation, valuation)
                
                
                if not had_valuation:
                    self._pending.append(pair)
                    self._pending_is_environmental.append(not is_environmental)
                
    def print_kripke(self):
        info_file = open(self._kripke.get_name() + ".kripke", 'w')
        info_file.write(str(self._kripke))
        info_file.close()        
        
    
    def print_lts(self):
        info_file = open(self._kripke.get_name() + ".lts", 'w')
        info_file.write(str(self._lts_content))
        info_file.close()        
         
        