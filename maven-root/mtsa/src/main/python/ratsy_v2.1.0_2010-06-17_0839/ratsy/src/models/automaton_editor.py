##  ===========================================================================
##  Author: Richard Seeber <richard.seeber@student.tugraz.at>
##
##  Copyright (c) 2009, 2010 by Graz University of Technology 
##
##  This is free software; you can redistribute it and/or
##  modify it under the terms of the GNU Lesser General Public
##  License as published by the Free Software Foundation; either
##  version 2 of the License, or (at your option) any later version.
##
##  This software is distributed in the hope that it will be useful,
##  but WITHOUT ANY WARRANTY; without even the implied warranty of
##  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
##  Lesser General Public License for more details.
##
##  You should have received a copy of the GNU Lesser General Public
##  License along with this library; if not, write to the Free Software
##  Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA 02111-1307  USA.
##
##  For more information about this software see <http://rat.fbk.eu/ratsy>
##  or email to the RATSY Team <ratsy@list.fbk.eu>.
##  Please report bugs to <ratsy@list.fbk.eu>.
##
##  ===========================================================================


from gtkmvc.model import Model
from gtkmvc.model import TreeStoreModel
from bddwrap import BDD
from nusmv import dd

from models.entries import EntriesModel
from models.entry import EntryModel

import utils.globals
from utils.utilities import require_xml_attributes
from utils.mathutils import Vector2D
import math
import re

import gtk
import gobject

color_black = (0.0, 0.0, 0.0)
color_selected = (1.0, 0.0, 0.0)

class EditorDD(object):
    dd_mgr = dd.create_dd_manager(0,0,251,131071,0)  # Values from PerlDD
    

class AutomatonEditorModel (Model):
    """Model to store the entire state of the AutomatonEditor"""

    # -------------------------------------- #
    #      Set of observable properties      #
    # -------------------------------------- #    
    __properties__ = {
        'needs_redraw' : False,     # if anything changed
        'selection'    : [],        # a list of currently selected things
        'current_behaviour' : None, # the Behaviour class currently active
        'graphic_ctx' : None,       # the GraphicContext for drawing the automaton
        'exit_status' : None        # the result of the editing, True for OK, False for cancel
        }

    def __init__(self, automaton = None):
        Model.__init__(self)
        self._automaton = None
        if automaton is None:
            automaton = Automaton()
        self.automaton = automaton
        return

    def _getAutomaton(self):
        return self._automaton
    def _setAutomaton(self, value):
        if not self._automaton is None:
            self._automaton.unregisterObserver(self)
            pass
        value.registerObserver(self)
        self._automaton = value
        self.needs_redraw = True
        pass
    automaton = property(_getAutomaton, _setAutomaton)

    def property_changed_change_notification(self, model, old, new):
        # is called when the automaton is changed
        if new:
            self.needs_redraw = True
            pass
        pass
    
    pass # end of class
    

class Selectable (object):
    """This represents a selectable object (for example State, Edge, Waypoint).
    The color is stored as a tuple (red, green, blue) with float values 0 <= x <= 1.
    When no color is explicitely assigned, the color depends on whether
    the object is selected"""
    
    def __init__(self, stdcolor, select_color):
        self.stdcolor = stdcolor
        self.select_color = select_color
        self._selected = False
        self._color = None
        pass

    def select(self):
        """Change the state to selected, possibly changing the color"""
        self.selected = True
        pass

    def deSelect(self):
        """Make not selected, possibly changing the color"""
        self.selected = False
        pass

    def _setSelected(self, value):
        self._selected = bool(value)
        self.notifyRedraw()
        pass
    def _getSelected(self):
        return self._selected
    selected = property(_getSelected, _setSelected)
    
    def _setColor(self, color):
        self._color = color
        self.notifyRedraw()
        pass
    def _getColor(self):
        # see if the object is selected, otherwise return the set color
        # or the default color if no color is set
        if self.selected:
            return self.select_color
        elif not self._color is None:
            return self._color
        else:
            return self.stdcolor
        pass



        # otherwise return the stored color
        return self._color
    color = property(_getColor, _setColor)
    
    pass

class VariableEncoding (object):
    """
    Stores one minterm as a mapping from variable names to
    boolean values. Variable names unknown to this object are treated
    as "dont care". Using the special "false" attribute this
    object may also represent no minterm at all.
    """

    def __init__(self, base = None):
        """
        The encoding is initialized from base, which can either be a
        dict object, containing a mapping from variable names to bool values,
        or another VariableEncoding. The VariableEncoding supports getting and setting
        values using the [] operator, which returns 1 for true, 0 for false and -1 for dont care.
        Also entries may be deleted using del, which sets the variable to dont care.
        """
        self._is_false = False

        if base:
            if isinstance(base, VariableEncoding):
                self._dict = dict(base._dict)
                self._is_false = base._is_false
            else:
                self._dict = dict(base)
                pass
        else:
            self._dict = {}
            pass

        # sanitize input
        for k in self._dict.keys():
            self._dict[k] = bool(self._dict[k])
            pass
        
        pass

    def __delitem__(self, k):
        """
        Sets variable k to dont care
        """
        self.setDontCare(k)
        pass

    def __getitem__(self, k):
        return self.getValue(k)

    def __setitem__(self, k, v):
        self.setValue(k,v)
        pass

    def variables(self):
        return self._dict.keys()

    def setValue(self, variable_name, value):
        """
        Sets variable k to v. The value may either be 0, 1, -1 or
        "0", "1", "-" for false, true and dont care respectively. Also
        boolean values may be used for true and false.
        """

        mapping = { "0" : False,
                    0 : False,
                    False : False,
                    True : True,
                    1 : True,
                    "1" : True,
                    "-" : -1,
                    -1 : -1 }

        if not value in mapping:
            raise ValueError("VariableEncoding.setValue: invalid value passed in")

        value = mapping[value]
        
        if self._is_false:
            from traceback import print_stack
            print "WARNING: variable set to %d on 'false' VariableEncoding" % (value)
            print_stack()
            self._is_false = False
            pass

        if value == -1:
            if self._dict.has_key(variable_name):
                del self._dict[variable_name]
                pass
        else:
            self._dict[variable_name] = value
            pass

        return

    def setDontCare(self, variable_name):
        """
        Sets the given variable to dont care by deleting
        it from the internal dict
        """
        if self._is_false:
            from traceback import print_stack
            print "WARNING: variable set to dont care on 'false' VariableEncoding"
            print_stack()
            self._is_false = False
            pass
        
        if self._dict.has_key(variable_name):
            del self._dict[variable_name]
            pass
        return

    def getStrValue(self, variable_name):
        """
        Returns the stored value for variable k, returning
        "1" for true, "0" for false and "-" for dont care
        """
        mapping = { 0 : "0",
                    1 : "1",
                    -1 : "-" }
        return mapping[self.getIntValue(variable_name)]

    def getValue(self, variable_name):
        return self.getIntValue(variable_name)

    def getIntValue(self, variable_name):
        """
        Returns the stored value for variable k, returning
        1 for true, 0 for false and -1 for dont care
        """
        if self._is_false:
            from traceback import print_stack
            print "WARNING: getValue called on 'false' VariableEncoding -> check if it is false first!"
            print_stack()
            return 0
        
        if not self._dict.has_key(variable_name):
            return -1
        if self._dict[variable_name]:
            return 1
        return 0

    def generateFormula(self):
        """
        Generate a formula for the represented minterm.
        """
        
        if self.isFalse():
            return "FALSE"
        if self.isTrue():
            return "TRUE"
        
        formula_list = []

        # the value of the variable in the encoding is true or false
        # if a variable is not in the encoding it is dont care
        for var in self.variables():
            value = self.getIntValue(var)
            formula_list.append( "(%s = %d)" % (var, value) )
            pass
            
        # format the list of formulas
        formula = "( %s )" % ( " && ".join(formula_list) )
        
        return formula

    def isFalse(self):
        """
        Report if the internal false attribute is set.
        """
        return self._is_false

    def isTrue(self):
        """
        Check if all variables are set to dont care.
        """
        if not self._is_false and len(self.variables()) == 0:
            return True
        return False

    def setFalse(self, value = True):
        """
        Set the internal false attribute
        """
        self._is_false = bool(value)
        pass
    
    def isContained(self, other):
        """
        Compare this encoding to other, returning true if
        the set of variable-assignments allowed by this one is
        a subset of the set of variable-assignments allowed by the other one.
        This property is not symmetric.
        """
        
        if self.isFalse():
            # variable-assignments allowed is the empty set
            return True
        if other.isFalse():
            # the other set is empty and this one is not
            return False
        if other.isTrue():
            # other set is maximal
            return True
        if self.isTrue():
            # this set is maximal, but other set is not
            # -> there is an assignment contained in this but not in the other
            return False

        for var in other.variables():
            if other.getIntValue(var) != self.getIntValue(var):
                return False
            pass
        return True

    def matches(self, other):
        """
        Compare this variable encoding to other, returning true
        if there exists a variable assignment that satisfies both.
        This property is symmetric.
        """

        if self.isFalse() or other.isFalse():
            # itersection is empty for sure
            return False
        if other.isTrue() or self.isTrue():
            # intersection is not empty
            return True

        # all variables not in self.variables() may have any value
        
        # so check that a value that is consistent with other
        # can be assigned to all vars in self.variables()
        for var in self.variables():
            othervalue = other.getIntValue(var)
            if othervalue != -1 and othervalue != self.getIntValue(var):
                return False
            pass
        return True
    
    pass
        
    

class Automaton (Model):
    """This class stores all the information about the automaton"""

    __properties__ = {
        "changed" : False,
        }
    
    def __init__(self):
        Model.__init__(self)
        self._states = []
        self._edges = []

        self._autocomplete = True
        self._state_prefix = "astate_"
        self.variables_model = AutomatonVariablesModel()
        self.variables_model.registerObserver(self)
        pass

    # properties to get the lists of states, edges
    def _getStates(self):
        return tuple(self._states)

    def _getEdges(self):
        return tuple(self._edges)

    states = property(_getStates)
    edges = property(_getEdges)
    
    def createState(self, name, position, wp_offset):
        """
        Create a new state at position p with given name
        and return the created StateModel
        wp_offset is the default waypoint offset used for the state
        """
        newstate = StateModel(self, name, position, wp_offset)
        
        self._states.append(newstate)

        newstate.registerObserver(self)

        self.notifyRedraw()
        return newstate

    def createEdge(self, srcState, dstState):
        """
        Create a new edge from src to dst and
        return the created EdgeModel
        """
        newedge = EdgeModel(srcState, dstState)

        self._edges.append(newedge)

        newedge.registerObserver(self)

        self.notifyRedraw()
        return newedge

    def removeState(self, state):
        """
        Remove the given StateModel 'state' from
        the automaton (including all edges from/to it)
        """
        if not isinstance(state, StateModel):
            raise TypeError()

        if not state in self._states:
            return
        
        for edge in state.edges_in:
            self.removeEdge(edge)
            pass
        for edge in state.edges_out:
            self.removeEdge(edge)
            pass

        state.unregisterObserver(self)

        state.destroy()
        self._states.remove(state)
        
        self.notifyRedraw()
        pass

    def removeEdge(self, edge):
        """
        Remove the given EdgeModel edge from the Automaton
        """
        if not isinstance(edge, EdgeModel):
            raise TypeError()

        if not edge in self._edges:
            return

        edge.unregisterObserver(self)
        
        edge.destroy()
        self._edges.remove(edge)

        self.notifyRedraw()
        pass

    def registerEdge(self, edge):

        if edge in self._edges:
            return

        edge.registerObserver(self)
        self._edges.append(edge)

        self.notifyRedraw()
        return
    
    def notifyRedraw(self):
        """
        Notifies the AutomatonEditorModel that something was changed.
        """
        self.changed = True
        pass
    
    def addVariable(self, name = None):
        """
        Add a new variable with the specified name
        and return the AutomatonVariableModel conatining it
        """
        if name == None:
            name = self.variables_model.get_new_instance_name("var")
            pass

        var = self.findVariable(name)
        if var != None:
            return None

        var = TransitionVariableModel(name)
        # not necessary (plus would not be unregistered on deletion)
        #var.registerObserver(self)

        var_entry = AutomatonVariableEntryModel(var)
        
        self.variables_model.add_new_model(var_entry)

        self.notifyRedraw()
        return var

    def makeStateToIndexMap(self):
        """
        Create a mapping from states to index numbers
        """
        state_index_map = {}
        index = 0
        
        for state in self.states:
            state_index_map[state] = index
            index += 1
            pass
        return state_index_map
    
    def to_xml(self, root_doc, parent_node):
        """
        Save the entire automaton to an xml file
        """
        
        aut = root_doc.createElement("automaton")
        
        # create the state_index_map, save states
        # the indices are later used when saving the edges
        state_index_map = self.makeStateToIndexMap()
        for state in self.states:
            state.to_xml(root_doc, aut, state_index_map[state])
            pass
        
        # save the variables
        for var in self.variables:
            var.to_xml(root_doc, aut, None)
            pass
        
        
        # save the edges
        for edge in self.edges:
            edge.to_xml(root_doc, aut, state_index_map)
            pass

        # save the autocomplete setting
        aut.setAttribute("autocomplete", str(self.autocomplete))

        parent_node.appendChild(aut)
        
        pass

    def from_xml(self, root_doc, node):
        """
        Load the entire automaton from an xml file
        """
        assert(len(self.states) == 0)
        assert(len(self.edges) == 0)

        # the index table has to be restored here, to map
        # index numbers to states when restoring the edges
        
        # restore the states
        # FIXXME remove hardcoded default values for default_waypoint_offset
        index_state_map = {}
        for state_node in node.getElementsByTagName("state"):
            newstate = self.createState("", (0.0, 0.0), (40.0, -40.0))
            index = newstate.from_xml(root_doc, state_node)
            index_state_map[index] = newstate
            pass

        #restore the variables
        for var_node in node.getElementsByTagName("variable"):
            var = self.addVariable(None)
            var.from_xml(root_doc, var_node, None)
            pass

        # disable autocomplete while restoring edges
        oldval = self._autocomplete
        self._autocomplete = False
        
        #restore the edges
        dummy = StateModel(self, "", (0.0, 0.0), (0.0, 0.0))
        for edge_node in node.getElementsByTagName("edge"):
            newedge = self.createEdge(dummy, dummy)
            newedge.from_xml(root_doc, edge_node, index_state_map)
            pass
        dummy.destroy()

        # restore the autocomplete setting
        if node.hasAttribute("autocomplete"):
            if node.getAttribute("autocomplete") == "True":
                self.autocomplete = True
                pass
            pass
        else:
            self.autocomplete = oldval
            pass
        
        self.notifyRedraw()

        pass

    def substParams(self, param):
        """
        Substitute all parameters by specified values.
        param is a dict containing a mapping from parameter names
        to values (strings). Parameters have the form %s{name}.
        """
        # param is a dict containing parameter-value pairs

        # substitute parameters in all variable names
        for var in self.variables:
            var.substParams(param)
            pass

        # substitute parameters in all conditions
        for edge in self.edges:
            edge.condition.substParams(param)
            pass

        pass

    def getParams(self):
        """
        Returns the set of parameters used in the automaton.
        """

        # collect parameters from all parameterizable structures
        params = set()
        for var in self.variables:
            params.update(var.getParams())
            pass
        for edge in self.edges:
            params.update(edge.condition.getParams())
            pass

        return params
    
    def checkCompleteness(self):
        """
        Checks the automaton for completeness and returns a list of offending states
        To find out what the problem was with one particular state, call checkCompleteness on the
        StateModel
        """
        offending_states = []
        initial_state = None
        
        for state in self.states:
            union_ok, offending_edges = state.checkCompleteness()
            if not union_ok or len(offending_edges) > 0:
                offending_states.append(state)
                pass

            # check for multiple initial states
            if state.initial:
                if initial_state is None:
                    initial_state = state
                else:
                    offending_states.append(state)
                    pass
                pass
            pass

        return offending_states

    def findUnreachableStates(self):
        """
        Returns any states that are not reachable from
        an initial state
        """
        reachable = set()
        to_check = []

        # add any initial states to the stack
        for state in self.states:
            if state.initial:
                to_check.append(state)
                pass
            pass

        # depth-first search through the graph
        while len(to_check) > 0:
            state = to_check.pop()
            if not state in reachable:
                reachable.add(state)
                for edge in state.edges_out:
                    # TODO possibly check for edges with empty transition condition
                    to_check.append(edge.dst)
                    pass
                pass
            pass

        unreachable = []
        # find unreachable states
        for state in self.states:
            if not state in reachable:
                unreachable.append(state)
                pass
            pass
        return unreachable
        
    
    def findVariable(self, name):
        """
        Find a variable by name.
        Returns a AutomatonVariableModel
        """
        var_entry = self.variables_model.get_entry_by_name(name)
        if var_entry is None:
            return None
        return var_entry.variable

    def adjustInitialState(self, fixed_state):
        """
        If autocompleting, set the 'initial' attribute to
        False for all states except the specified fixed_state.
        If not autocompleting, do nothing. This is called internally,
        when a new state is set as initial one.
        """
        if not self.autocomplete:
            return
        
        for state in self.states:
            if state == fixed_state:
                continue
            if state.initial:
                state.initial = False
                pass
            pass
        pass
    
    def adjustConditionsOnVariableChange(self):
        """
        Write and reparse the minterm strings of all
        transition conditions to remove (ie set to dont care) all unused variables
        from them. This needs to be called when variables are removed
        to 'forget' about them properly
        """
        variables = self.variables

        for state in self.states:
            for edge in state.edges_out:
                # re-parse the minterms to remove any unused variables
                minterms = edge.condition.getMintermString(variables)
                edge.condition.setMintermString(minterms, variables)
                pass
            pass

        # just to be sure (this will be done automagically
        # when calling setMintermString above)
        if self.autocomplete:
            for state in self.states:
                state.adjustConditions()
                pass
            pass
        pass
    
    
    def _getVariables(self):
        # the variables have to be extracted from the model one by one
        # TODO: is there a more efficient solution (maybe cache them?)
        vars = []
        iter = self.variables_model.get_iter_first()
        while iter:
            vars.append(self.variables_model.get_value(iter, 0).variable)
            iter = self.variables_model.iter_next(iter)
            pass
        return vars
    variables = property(_getVariables)
    
    def _setAutocomplete(self, value):
        newvalue = bool(value)
        oldvalue = self._autocomplete
        self._autocomplete = newvalue
        
        if newvalue and not oldvalue:
            # turned on so adjust everything to be deterministic
            for state in self.states:
                if state.initial:
                    # all other states will not be initial
                    # any more after this call
                    self.adjustInitialState(state)
                    pass
                state.adjustConditions()
                pass
            pass    
        
        self.notifyRedraw()
        pass
    def _getAutocomplete(self):
        return self._autocomplete
    autocomplete = property(_getAutocomplete, _setAutocomplete)

    # the state_prefix is used when generating the formula
    def _getStatePrefix(self):
        return self._state_prefix
    def _setStatePrefix(self, value):
        self._state_prefix = value
        pass
    state_prefix = property(_getStatePrefix, _setStatePrefix)

    def getUsedSignals(self, state_prefix = None, use_dead_state = True):
        """
        Returns a set containing all the signal names used
        in this automaton.
        """
        if state_prefix is None:
            state_prefix = self.state_prefix
            pass

        num_states = len(self.states)
        sig = set()
        if use_dead_state:
            num_states += 1
        else:
            sig.add("dead")
            pass
        

        sig.update( set(self.makeStateVarList( num_states,
                                               state_prefix )))
        # these should not be created automatically, as we can't know the correct type
        # but they are included here for completeness
        #sig.update( set([ v.name for v in self.variables]) )
        return sig
    
    def makeStateVarList(self, num_states, state_prefix):
        """
        Generate a list of variable names necessary to encode
        the current state. Generates round_up(ld(num_states))
        variables whith names determined by state_prefix.
        Returns the empty list if num_states is zero.
        """
        
        if num_states == 0:
            return []

        # make round_up(ld(num_states)) of state variables to encode the state index
        num_variables = int(math.ceil(math.log(num_states, 2)))
        state_var_list = [ state_prefix + str(index) for index in range(num_variables) ]
        
        return state_var_list

    def generateStateEncoding(self, state_vars, index):
        """
        Generate a VariableEncoding representing the index-th
        state (counting starts at zero) using the variables in the
        state_vars list.
        """
        # encode the state index in binary using the state_variables
        # there must be at least round_up(ld(index+1)) state vars
        min_num_vars = int(math.ceil(math.log(index + 1, 2)))
        if len(state_vars) < min_num_vars:
            raise ValueError("There must be at least %d state vars, but there are only %d" % (min_num_vars, len(state_vars)))

        encoding = VariableEncoding()
        
        for var in state_vars:
            value = index % 2
            index /= 2
            encoding[var] = value
            pass

        return encoding

    def generateStateFormula(self, state_vars, index):
        return self.generateStateEncoding(state_vars, index).generateFormula()

    
    def generateTransitionFormula(self, variables, state_var_list,
                                  condition, src_index, dst_index = None):
        """
        Generate a formula for one transition from state number
        src_index to dst_index (which may be none for the dead state) using
        the TransitionCondition to generate the condition formula
        """
        
        # generate the formulas for condition, source state
        cond_formula = condition.generateFormula(variables)
        src_formula = self.generateStateFormula(state_var_list, src_index)

        # cond_formula may return None, when it is false
        if cond_formula is None:
            return None
        
        # generate the dest state formula
        if dst_index is None:
            dst_formula = "dead = 1"
        else:
            dst_formula = self.generateStateFormula(state_var_list, dst_index)
            pass

        # format the formula
        formula = "(G(( %s && %s ) -> (X(%s)) ))" % (src_formula, cond_formula, dst_formula)
        return formula

    
    def generateFormula(self, state_prefix = None, use_dead_state = True):
        """
        Generate a formula for the automaton, using the specified state_prefix to
        generate the state variables (defaults to the state_prefix attribute of the automaton).
        An additional state will be added as a dead state if use_dead_state is true (default)
        otherwise the signal 'dead' will be used, and G(dead = 0) will be added to the formula
        """
        if state_prefix is None:
            state_prefix = self.state_prefix
            pass
        
        # precalculate auxiliary data
        state_index_map = self.makeStateToIndexMap()
        num_states = len(self.states)

        if num_states == 0:
            return ""

        # lists to store the data to be formatted
        # contains tuples (condition, src_state_index, dst_state_index)
        # dst_state_index may be None for the "dead" state
        transition_list = []
        
        # contains the indices of the accepting states
        accepting_list = []

        # contains the indices of the initial states
        initial_list = []
        

        dead_state = None
        dead_safety_condition = None
        if use_dead_state:
            dead_state = num_states
            dead_safety_condition = ""
            transition_list.append( (TransitionConditionModel(BDD.ONE(EditorDD.dd_mgr)),
                                     dead_state,
                                     dead_state) )
            num_states += 1
        else:
            dead_safety_condition = "&& (G(dead = 0)) "
            dead_state = None
            pass

        state_index_map[None] = dead_state
        
        state_var_list = self.makeStateVarList(num_states, state_prefix)
        variables = self.variables


        # collect all transitions
        for edge in self.edges:
            transition_list.append( (edge.condition,
                                     state_index_map[edge.src],
                                     state_index_map[edge.dst]) )
            pass

        # collect default transitions, initial, accpeting states
        for state in self.states:
            if state.accepting:
                accepting_list.append(state_index_map[state])
                pass
            if state.initial:
                initial_list.append(state_index_map[state])
                pass
            
            pass

        # format the transition_list into a list of formulas
        transition_formulas = [self.generateTransitionFormula(variables, state_var_list,
                                                              c, si, di) for
                               (c, si, di) in transition_list]
        transition_formulas = [f for f in transition_formulas if f is not None]
        # same for the accepting formulas
        accepting_formulas = [self.generateStateFormula(state_var_list, idx) for
                              idx in accepting_list]
        accepting_formulas = [f for f in accepting_formulas if f is not None]
        # format the initial formulas (should be only one)
        initial_formulas = [ self.generateStateFormula(state_var_list, idx) for
                            idx in initial_list ]
        initial_formulas = [f for f in initial_formulas if f is not None]
        
        
        # build the formula
        formula = "%s && (G(F( %s ))) %s&& ( %s )" % (" && ".join(transition_formulas),
                                                      " || ".join(accepting_formulas),
                                                      dead_safety_condition,
                                                      " && ".join(initial_formulas))

        
        return formula
                
    def deepCopy(self):
        """
        Returns a true deep copy of the automaton and
        all states / edges / waypoints associated with it.
        """

        # we save to an internal xml tree and reload it
        from xml.dom import getDOMImplementation
        impl = getDOMImplementation()
        root = impl.createDocument(None, "automaton", None)

        self.to_xml(root, root.documentElement)

        new_automaton = Automaton()
        new_automaton.from_xml(root,
                               root.documentElement.firstChild)
        return new_automaton

    def findMatchingStates(self, dict):
        """
        Return a list of states that match the variable encoding specified
        by dict. See the constructor of VariableEncoding for the format of dict.
        """
        
        # dict is a mapping from variable names to boolean values
        # if a variable name is not present, it is interpreted as don't care
        
        num_states = len(self.states)
        state_var_list = self.makeStateVarList(num_states + 1, self.state_prefix)
        state_index_map = self.makeStateToIndexMap()

        encoding = VariableEncoding(dict)

        matching_states = []
        
        # TODO: this could possibly be done in O(n)
        # at the moment complexity is O(n log n)

        for state in self.states:
            index = state_index_map[state]
            state_encoding = self.generateStateEncoding(state_var_list, index)

            if state_encoding.matches(encoding):
                matching_states.append(state)
                pass
            pass
        return matching_states


    def findMatchingEdges(self, dict):
        """
        Return a list of edges that match the variable encoding specified by dict.
        See the constructor of VariableEncoding for the format of dict.
        Only edges from states already matching dict are considered.
        """
        
        # only edges from states that already match dict are considered
        # dict is a mapping from variable names to boolean values
        # if a variable name is not present, it is interpreted as don't care
        
        encoding = VariableEncoding(dict)
        matching_edges = []

        variables = self.variables

        states = self.findMatchingStates(dict)
        for state in states:
            for edge in state.edges_out + (state.default_edge,):
                encoding_list = edge.condition.generateEncodings(variables)
                for edge_enc in encoding_list:
                    if edge_enc.matches(encoding):
                        matching_edges.append(edge)
                        break
                    pass
                pass

            pass
        
        return matching_edges

    
    def markMatchingStates(self, list_of_dicts, color):
        """
        Mark all states matching one of the list_of_dicts with color.
        See findMatchingStates
        """
        # each dict is a mapping from variable names to boolean values
        # if a variable name is not present, it is interpreted as don't care
        
        for dict in list_of_dicts:
            for state in self.findMatchingStates(dict):
                state.color = color
                pass
            pass
        pass

    def markMatchingEdges(self, list_of_dicts, color):
        """
        Mark all edges matching one of the list_of_dicts with color.
        See findMatchingEdges
        """
        # same as above in markMatchingStates, see also findMatchingEdges

        for dict in list_of_dicts:
            for edge in self.findMatchingEdges(dict):
                edge.color = color
                pass
            pass
        pass

    def markStatesAndEdges(self, list_of_dicts, color):
        self.markMatchingStates(list_of_dicts, color)
        self.markMatchingEdges(list_of_dicts, color)
        pass

    def unmarkAll(self):
        """
        Reset the color of all states, edges and waypoints
        """
        for state in self.states:
            state.color = None
            pass
        for edge in self.edges:
            for wp in edge.waypoints:
                wp.color = None
                pass
            edge.color = None
            pass
        pass
    
    def property_changed_change_notification(self, model, old, new):
        # will be called whenever a State, Edge
        # or the variables_model changes

        if new == True:
            # redraw the whole thing!
            self.notifyRedraw()
            model.changed = False
            pass
        pass

    def property_entry_deleted_change_notification(self, model, old, new):
        # will be called when a variable is deleted
        if new:
            self.adjustConditionsOnVariableChange()
        pass
    
    pass

class StateModel(Model, Selectable):
    """
    Model to store a single state of the automaton
    """
    
    __properties__ = {
        "changed" : False,
        }
    
    def __init__(self, automaton, name, pos, default_wp_offset):
        Selectable.__init__(self, color_black, color_selected)
        Model.__init__(self)
        
        # the automaton can not be changed after construction
        self._automaton = automaton
        
        self._name = name
        
        self._x, self._y = pos

        self._edges_in = []
        self._edges_out = []
        self._accepting = False
        self._initial = False
        self._default_waypoint = None

        # remember this for later use when the state is restored from xml
        self._default_wp_offset = Vector2D(*default_wp_offset)

        self._adjustingEdges = False

        default_wp_pos = self.position + self._default_wp_offset
        default_waypoint = WaypointModel(self, default_wp_pos)

        self._adjustingEdges = True
        self._default_edge = DefaultEdgeModel(self, default_waypoint)
        automaton.registerEdge(self._default_edge)
        self._adjustingEdges = False

        pass

    def _getAutomaton(self):
        return self._automaton
    automaton = property(_getAutomaton)

    def _getDefaultEdge(self):
        return self._default_edge
    default_edge = property(_getDefaultEdge)
    
    def _getDefaultWaypoint(self):
        return self.default_edge.waypoints[0]
    def _setDefaultWaypoint(self, value):
        self.default_edge.setDefaultWaypoint(value)
        pass
    default_waypoint = property(_getDefaultWaypoint, _setDefaultWaypoint)
    
    def _getEdgesIn(self):
        return tuple(self._edges_in)

    def _getEdgesOut(self):
        return tuple(self._edges_out)

    edges_in = property(_getEdgesIn)
    edges_out = property(_getEdgesOut)

    
    def registerEdgeIn(self, edge):
        if not isinstance(edge, EdgeModel):
            raise TypeError()
        self._edges_in.append(edge)
        pass

    def registerEdgeOut(self, edge):
        if not isinstance(edge, EdgeModel):
            raise TypeError()

        self._edges_out.append(edge)
        
        self.adjustEdgeConditions(edge)
        pass

    def removeEdgeIn(self, edge):
        if not isinstance(edge, EdgeModel):
            raise TypeError()
        self._edges_in.remove(edge)
        pass

    def removeEdgeOut(self, edge):
        if not isinstance(edge, EdgeModel):
            raise TypeError()
        self._edges_out.remove(edge)
        self.adjustEdgeConditions(None)
        pass

    
    def _setPosition(self, p):
        # position can be set by
        # passing a 2-tuple of floats or
        # a Vector2D class (behaves the same way)
        self._x, self._y = p

        self.notifyRedraw()
        pass

    def _getPosition(self):
        return Vector2D(self._x, self._y)

    position = property(_getPosition, _setPosition)

    def _setName(self, name):
        if not isinstance(name, str):
            raise TypeError()
        self._name = name

        self.notifyRedraw()
        pass

    def _getName(self):
        return self._name

    name = property(_getName, _setName)

    def _setAccepting(self, value):
        self._accepting = bool(value)
        self.notifyRedraw()
        pass
    def _getAccepting(self):
        return self._accepting
    accepting = property(_getAccepting, _setAccepting)

    def _setInitial(self, value):
        self._initial = bool(value)
        if value:
            # unset the initial attribute of all other states (if autocomplete is enabled)
            self.automaton.adjustInitialState(self)
            pass
        self.notifyRedraw()
        pass
    def _getInitial(self):
        return self._initial
    initial = property(_getInitial, _setInitial)

    def calcDefaultTransitionCondition(self):
        """
        Calculates the TransitionConditionModel describing the default
        transition for this state, that is the condition that is not
        covered by any of the outgoing edges
        """
        bdd = BDD.ONE(EditorDD.dd_mgr)

        # start with a one and successively remove the edge conditions from it
        for edge in self.edges_out:
            assert edge.condition
            bdd *= ~ edge.condition.bdd
            pass

        return TransitionConditionModel(bdd)

    def checkCompleteness(self):
        """
        Checks that the union of all outgoing edges is ONE and
        the pairwise intersection of two edges is ZERO. mask should
        contain a BDD representing the sum of all variables (i.e.
        all variables ORed together)
        Returns: a pair (union_ok, edge_list) where union_ok is a boolean
        and edge_list is a list of (possibly) offending edges
        """

        union_ok = True

        # check if the union of all edge conditions is one
        # the standard transition accounts for this when autocompleting
        if not self.automaton.autocomplete:
            union = BDD.ZERO(EditorDD.dd_mgr)
            for edge in self.edges_out:
                union += edge.condition.bdd
                pass
            if not union.isOne():
                union_ok = False
                
            pass

        # check that the pairwise intersection of two distinct edge conditions yields zero
        offending_edges = []
        for edge1 in self.edges_out + (self.default_edge,):
            
            for edge2 in self.edges_out + (self.default_edge,):
                if edge1 == edge2:
                    continue

                if edge1 in offending_edges and edge2 in offending_edges:
                    continue

                inv_intersection = edge1.condition.bdd * edge2.condition.bdd
                if not inv_intersection.isZero():
                    offending_edges.append(edge1)
                    offending_edges.append(edge2)
                    pass
                pass
            pass
        return (union_ok, offending_edges)
    
    def destroy(self):
        self.automaton.removeEdge(self.default_edge)
        pass

    def notifyRedraw(self):
        self.changed = True
        pass

    def adjustConditions(self):
        """
        Make a possibly non-deterministic state deterministic
        again. Contrary to the method adjustEdgeConditions several edges
        with non-disjunct conditions are allowed when making this call.
        If only one edge condition changed and all the other edge condition are
        already disjunct, use adjustEdgeConditions.
        This method, while it tries to prefer the already strict conditions
        (many minterms) when it comes to making the conditions disjunct, may change
        any edge condition as suitable (even to false)
        i.e. only use on a non deterministic automaton if you don't care about the
        transition conditions
        """
        
        # NOTE: below not the real number of minterms is calculated, just some heuristic
        # this heuristic is used to sort the edges, to prefer edges with few
        # minterms later on, when it comes to making them disjunct


        # TODO: clean up, make this count the exact number of minterms (bignum??)
        edge_num_minterms = {}
        variables = self.automaton.variables
        for edge in self.edges_out:

            minterms = edge.condition.getMintermString(variables).split("\n")
            for minterm in minterms:
                edge_num_minterms[edge] = 0
                for c in minterm:
                    if c == '1' or c == '0':
                        edge_num_minterms[edge] += 1
                    elif c == '-':
                        edge_num_minterms[edge] += len(minterm)
                        pass
                    pass
            
            pass

        # sort by the 'number' of minterms calculated above now
        sorting_key = lambda x: edge_num_minterms[x]
        edge_list = list(self.edges_out)
        edge_list.sort(key=sorting_key)

        # adjust the EdgeConditions now for each edge
        for edge in edge_list:
            self.adjustEdgeConditions(edge)
            pass
        pass

    def adjustEdgeConditions(self, edge):
        """
        Adjust the conditions of all edges except the argument 'edge'
        to make them disjunct.
        Assumes, that only the one given edge changed (and should not be
        touched by this method) and everything else is already deterministic
        """

        if not self.automaton.autocomplete:
            return

        # prevent reentry from changed notification
        if self._adjustingEdges:
            return
        self._adjustingEdges = True

        if edge is None:
            # an edge was deleted, update the default transition
            self.default_edge.condition = self.calcDefaultTransitionCondition()
            self._adjustingEdges = False
            return

        # the method used may not work when the conditions
        # contain unused variables
        # therefore any unused variables must be guaranteed to be
        # set to 'don't care' before the call
        inverse = ~edge.condition.bdd
        for e in self.edges_out:
            if e == edge: continue

            # BUG
            # With this line we leak memory (lots of) and it takes
            # a long time to complete (only occurs after several calls)
            # time and memory consumption grow with the number of calls

            #e.condition.bdd = e.condition.bdd * inverse

            # this does not make any problems
            e.condition.bdd *= inverse
            
            pass

        if not e == self.default_edge:
            self.default_edge.condition = self.calcDefaultTransitionCondition()
            pass
        self._adjustingEdges = False
        pass

    def to_xml(self, root_doc, parent_node, index):
        
        st = root_doc.createElement("state")

        st.setAttribute("index", str(index))
        st.setAttribute("initial", str(self.initial))
        st.setAttribute("accepting", str(self.accepting))
        st.setAttribute("name", self.name)
        st.setAttribute("x", str(self._x))
        st.setAttribute("y", str(self._y))

        self.default_waypoint.to_xml(root_doc, st)
        
        parent_node.appendChild(st)

        pass

    
    def from_xml(self, root_doc, node):

        import xml.dom
        if not node.nodeType == xml.dom.Node.ELEMENT_NODE:
            raise ValueError("Trying to load StateModel from non element xml node")

        # we require x,y,name,index to be presend
        required_attr = ("name", "x", "y", "index");
        require_xml_attributes(node, required_attr)

        # the state should be unused
        assert(len(self._edges_out) == 0)
        assert(len(self._edges_in) == 0)
        
        
        self._x = float(node.getAttribute("x"))
        self._y = float(node.getAttribute("y"))

        # if either initial or accepting is not present, default is False
        if node.getAttribute("initial") == "True":
            self.initial = True
            pass
        if node.getAttribute("accepting") == "True":
            self.accepting = True
            pass
        
        self.name = str(node.getAttribute("name"))

        # restore the default waypoint
        wp_nodes =  node.getElementsByTagName("waypoint")
        if len(wp_nodes) == 1:
            self.default_waypoint.from_xml(root_doc, wp_nodes[0])
        else:
            default_wp_pos = self.position + self._default_wp_offset
            self.default_waypoint = WaypointModel(self, default_wp_pos)
            pass


        return int(node.getAttribute("index"))
        
    
    def property_changed_change_notification(self, model, old, new):
        # will be called when the default waypoint changes
        if new:
            self.notifyRedraw()
            model.changed = False
            pass
        pass
    
    pass

class EdgeModel(Model, Selectable):
    """
    Model to store an edge, along with the transition condition
    associated
    """
    
    __properties__ = {
        "changed" : False
        }
    
    def __init__(self, src, dst, condition = None):
        Selectable.__init__(self, color_black, color_selected)
        Model.__init__(self)
        if not isinstance(src, StateModel) or not isinstance(dst, StateModel):
            raise TypeError()

        assert src.automaton == dst.automaton
        
        self._src = src
        self._dst = dst

        self._waypoints = []

        self._labelpos = 0.5

        self._condition = condition

        # by default we use any transition condition that is remaining at the src state
        if self._condition == None:
            self._condition = TransitionConditionModel(self.src.calcDefaultTransitionCondition().bdd)
            pass

        self._condition.registerObserver(self)

        # register with the states
        
        dst.registerEdgeIn(self)
        src.registerEdgeOut(self)
            
        pass

    def _getAutomaton(self):
        return self.src.automaton
    automaton = property(_getAutomaton)

    
    def _getCondition(self):
        return self._condition
    def _setCondition(self, condition):
        self._condition.unregisterObserver(self)
        self._condition = condition
        condition.registerObserver(self)

        self.src.adjustEdgeConditions(self)

        self.notifyRedraw()
        pass
    condition = property(_getCondition, _setCondition)
    

    def _setSrc(self, state):
        if not isinstance(state, StateModel):
            raise TypeError()

        assert state.automaton == self.automaton
        
        self._src.removeEdgeOut(self)
        self._src = state

        # adjust the condition
        self._condition.bdd = self._condition.bdd * self.src.calcDefaultTransitionCondition().bdd
        
        state.registerEdgeOut(self)

        self.checkWaypointValidity()

        self.notifyRedraw()
        pass

    def _getSrc(self):
        return self._src

    src = property(_getSrc, _setSrc)


    def _setDst(self, state):
        if not isinstance(state, StateModel):
            raise TypeError()

        assert state.automaton == self.automaton
        
        self._dst.removeEdgeIn(self)
        self._dst = state

        state.registerEdgeIn(self)

        self.checkWaypointValidity()

        self.notifyRedraw()
        pass

    def _getDst(self):
        return self._dst

    dst = property(_getDst, _setDst)


    def checkWaypointValidity(self):
        """
        Delete excessive waypoints if necessary
        """
        if self.src == self.dst:
            for wp in self._waypoints[1:]:
                self.removeWaypoint(wp)
                pass
            pass
        pass
    
    def addWaypoint(self, p, index = None):
        """
        Create a WaypointModel at position p (Vector2D) and as the index'th
        waypoint of this edge. If index is None it is appended to the end of
        the list. Otherwise the waypoint is inserted into the list at the specified position
        Returns the created WaypointModel
        """
        waypoint = WaypointModel(self, p)
        if index == None:
            index = len(self.waypoints)
            self._waypoints.append(waypoint)
        else:
            self._waypoints.insert(index, waypoint)
            pass

        waypoint.registerObserver(self)

        self.checkWaypointValidity()
        # if it was just deleted
        if not waypoint in self._waypoints:
            waypoint = None
            pass
        
        self.notifyRedraw()
        return waypoint

    def removeWaypoint(self, waypoint):
        """
        Remove the waypoint from the list of waypoints
        """
        if not isinstance(waypoint, WaypointModel):
            raise TypeError()
        
        index = self._waypoints.index(waypoint)
        del(self._waypoints[index])

        waypoint.unregisterObserver(self)
        waypoint.destroy()
        
        self.notifyRedraw()
        pass


    def _getWaypoints(self):
        return tuple(self._waypoints)

    waypoints = property(_getWaypoints)


    
    
    def _getLabelpos(self):
        return self._labelpos
    def _setLabelpos(self, value):
        # the labelpos stores where the label is positioned
        # the allowed interval for value is [0; num_waypoints+1)
        self._labelpos = value

        if self._labelpos >= float(len(self.waypoints)) + 0.999:
            self._labelpos = float(len(self.waypoints)) + 0.999
            pass
        if self._labelpos < 0.0:
            self._labelpos = 0.0
            pass
        
        self.notifyRedraw()
        pass
    labelpos = property(_getLabelpos, _setLabelpos)

    def destroy(self):
        # notify the states of our removal
        self.dst.removeEdgeIn(self)
        self.src.removeEdgeOut(self)
        pass

    def notifyRedraw(self):
        self.changed = True
        pass

    def to_xml(self, root_doc, parent_node, state_index_map):

        ed = root_doc.createElement("edge")

        ed.setAttribute("labelpos", str(self.labelpos))
        ed.setAttribute("src_state", str(state_index_map[self.src]))
        ed.setAttribute("dst_state", str(state_index_map[self.dst]))

        for wp in self.waypoints:
            wp.to_xml(root_doc, ed)
            pass

        self.condition.to_xml(root_doc, ed, self.automaton.variables)

        parent_node.appendChild(ed)
        pass

    def from_xml(self, root_doc, node, index_state_map):
        
        required_attr = ("labelpos", "src_state", "dst_state")
        require_xml_attributes(node, required_attr)

        assert(len(self.waypoints) == 0)


        self.src = index_state_map[int(node.getAttribute("src_state"))]
        self.dst = index_state_map[int(node.getAttribute("dst_state"))]

        for wp_node in node.getElementsByTagName("waypoint"):
            wp = self.addWaypoint((0.0, 0.0))
            wp.from_xml(root_doc, wp_node)
            pass

        self.labelpos = float(node.getAttribute("labelpos"))
        
        cond = node.getElementsByTagName("transitioncondition")
        # only one transition condition allowed
        assert(len(cond) == 1)
        self.condition.from_xml(root_doc, cond[0], self.automaton.variables)

        pass
        
        
    def findConflictingEdges(self):
        """
        Find any neighbour edge (with the same src state) that
        have a non zero intersection with this one
        """
        conflicting_edges = []
        for edge in self.src.edges_out:
            if edge is self:
                continue
            
            intersection = edge.condition.bdd * self.condition.bdd
            if not intersection.isZero():
                conflicting_edges.append(edge)
                pass
            pass

        return conflicting_edges
        
        

    def property_changed_change_notification(self, model, old, new):
        # called if a waypoint or the condition changes
        if new:
            # if a TransitionCondition changed, we have to adjust the conditons
            if isinstance(model, TransitionConditionModel):
                self.src.adjustEdgeConditions(self)
                pass
            
            self.notifyRedraw()
            model.changed = False
            pass
        pass


    pass

class DefaultEdgeModel (EdgeModel):

    def __init__(self, src, default_waypoint, condition = None):
        Selectable.__init__(self, color_black, color_selected)
        Model.__init__(self)
        if not isinstance(src, StateModel):
            raise TypeError()

        self._src = src
        self._dst = None

        self._waypoints = [default_waypoint]
        default_waypoint.registerObserver(self)

        self._labelpos = 0.5

        self._condition = condition

        # by default we use any transition condition that is remaining at the src state
        if self._condition == None:
            self._condition = TransitionConditionModel(self.src.calcDefaultTransitionCondition().bdd)
            pass

        self._condition.registerObserver(self)
        return
    
    def _setDst(self, value):
        raise ValueError("Default edge has not dest state")
    def _getDst(self):
        return None
    dst = property(_getDst, _setDst)

    def _setSrc(self, value):
        raise ValueError("Src state may not be reset")
    src = property(EdgeModel._getSrc, _setSrc)

    def to_xml(self, root_doc, parent_node, state_index_map):
        return

    def destroy(self):
        return


    def addWaypoint(self, p, index = None):
        return
    def removeWaypoint(self, waypoint):
        return

    def setDefaultWaypoint(self, waypoint):
        if self._waypoints[0]:
            self._waypoints[0].unregisterObserver(self)
        self._waypoints[0] = waypoint
        waypoint.registerObserver(self)
        return

    def _setLabelpos(self, value):
        self._labelpos = value

        if self._labelpos > 0.999:
            self.labelpos = 0.999
            pass
        if self._labelpos < 0.0:
            self._labelpos = 0.0
            pass
        self.notifyRedraw()
        pass
    labelpos = property(EdgeModel._getLabelpos, _setLabelpos)

    pass

class WaypointModel (Model, Selectable):
    """
    Model to store the a waypoint. It needs to be
    attached to an edge on construction and cannot be reassigned
    to another edge later on
    """
    
    __properties__ = {
        "changed" : False
        }
    
    def __init__(self, parent, p):
        Selectable.__init__(self, color_black, color_selected)
        Model.__init__(self)

        
        self._parent = parent
        self._x, self._y = p
        pass

    def _getParent(self):
        return self._parent
    parent = property(_getParent)

    def _setPosition(self, p):
        self._x, self._y = p
        self.notifyRedraw()
        pass

    def _getPosition(self):
        return Vector2D(self._x, self._y)

    position = property(_getPosition, _setPosition)

    def destroy(self):
        self._edge = None
        pass

    def notifyRedraw(self):
        self.changed = True
        pass

    def to_xml(self, root_doc, parent_node):
        wp = root_doc.createElement("waypoint")

        wp.setAttribute("x", str(self._x))
        wp.setAttribute("y", str(self._y))
        
        parent_node.appendChild(wp)
        pass

    def from_xml(self, root_doc, node):

        import xml.dom

        if not (node.nodeType == xml.dom.Node.ELEMENT_NODE and
                node.hasAttribute("x") and
                node.hasAttribute("y")):
            raise ValueError("tried to load waypoint from non-waypoint xml node")

        self._x = float(node.getAttribute("x"))
        self._y = float(node.getAttribute("y"))

        pass
            

    pass



class AutomatonVariablesModel (EntriesModel):
    """
    Model to store the list of Automaton variables
    """
    
    __properties__ = {
        "entries" : 0,
        "entry_deleted" : False
        }
    
    def __init__(self):
        EntriesModel.__init__(self, (gobject.TYPE_PYOBJECT,))
        
        return

    def getVariableIter(self, var):
        """
        Finds the iterator pointing to the AutomatonVariableEntryModel containing the
        specified AutomatonVariableModel var
        """
        
        iter = self.get_iter_first()
        while iter:
            elem = self.get_value(iter, 0)
            if elem.variable == var: return iter
            iter = self.iter_next(iter)
            pass
        return None

    def inc_counter(self):
        self.entries += 1
        pass

    def get_counter(self):
        return self.entries

    def remove(self, iter):
        ret = EntriesModel.remove(self, iter)
        self.entry_deleted = True
        return ret

    def property_name_change_notification(self, model, old, new):
        model.changed = True
    
    pass

class AutomatonVariableEntryModel (EntryModel):
    """
    Wrapper model around an AutomatonVariableModel
    We need this class derived from EntryModel to use the
    EntriesModel/View to store/display the variables
    """
    
    __properties__ = {
        "changed" : False
        }
    
    def __init__(self, variable):
        self._var = variable
        EntryModel.__init__(self, variable.name)
        # register as an observer to know when the variable changed
        variable.registerObserver(self)
        pass

    def _getName(self):
        return self.variable.name
    def _setName(self, value):
        self.variable.name = value
        pass
    name = property(_getName, _setName)

    def _getVariable(self):
        return self._var
    variable = property(_getVariable)
    
    def get_name(self):
        return self.name

    def property_changed_change_notify(self, model, old, new):
        self.changed = True
        pass
    pass


class TransitionConditionModel (Model):
    """
    Model to store the transition condition for an edge.
    Stores a BDD and a name, as well as provides means to print/parse
    minterm strings
    """
    
    __properties__ = {
        "changed" : False
        }
    
    def __init__(self, bdd = None, name = None):
        Model.__init__(self)
        self._bdd = bdd
        self._name = name
        pass

    def _getName(self):
        return self._name
    def _setName(self, name):
        self._name = name
        self.notifyRedraw()
        pass
    name = property(_getName, _setName)

    def _getBDD(self):
        return self._bdd
    def _setBDD(self, bdd):
        self._bdd = bdd
        self.notifyRedraw()
        pass
    bdd = property(_getBDD, _setBDD)


    def getMintermString(self, variables):
        """
        Return the minterm string for the condition,
        with respect to the variable ordering the given list
        of AutomatonVariableModels.
        Variables not in the list will not be considered (but
        may result in the same minterm occuring multiple times
        if they are not all set to 'dont care' in the condition)
        """

        # split the minterms we get from cudd into lines (=individual minterms)
        # and for each variable check what its status if (1,0,-) is in each term
        minterm_string = ""

        first = True
        for minterm in self.bdd.minterm_string.split("\n"):
            if minterm == "": continue

            single_minterm = "\n"
            if first:
                single_minterm = ""
                first = False
                pass
            
            for var in variables:
                single_minterm += minterm[var.index]
                pass

            minterm_string += single_minterm
            pass
        
        return minterm_string

    def makeLabels(self, variables):
        """
        Create a list of labels describing the condition. Use makeLabel to
        to get one label string.
        Each minterm will be represented by one string in the ouput list.
        Only variables present in the given list will be considered,
        as with getMintermString
        """

        # this is disabled when we find the first minterm
        isZero = True

        labels = []

        # works almost the same as in getMintermString, except
        # we print [var_name] (without []) for 1, ![var_name] for 0
        # and leave the variable out if its -
        minterms = self.bdd.minterm_string.split("\n")

        for minterm in minterms:
            if minterm == "":
                continue

            isZero = False
            label = ""

            for var in variables:
                if minterm[var.index] == "1":
                    label += "  " + var.name
                if minterm[var.index] == "0":
                    label += " !" + var.name
                    pass
                pass

            if label != "":
                labels.append(label.strip())
            pass
        
        # if we generated no labels from existing minterms
        # then everything of interest was set to -
        # (minterms contains "" at least, so has len 1 when empty)
        if len(labels) == 0 and len(minterms) > 1:
            return [ "true" ]
        if isZero:
            return [ "false" ]
        return labels

    def makeLabel(self, variables):
        """
        Make a label suitable for printing/viewing
        """
        return "\n".join(self.makeLabels(variables))
    
    def setMintermString(self, minterm_string, variables):
        """
        Parse the given minterm string and set the bdd to the result
        """
        self.bdd = self.parseMintermString(minterm_string, variables)

    @staticmethod
    def parseMintermString(minterms, variables):
        """
        Parse the minterm string with variable ordering given by
        the list 'variables' and return the resulting BDD
        """

        # TODO: check for correct format
        sum_bdd = BDD.ZERO(EditorDD.dd_mgr)

        # sum up all the minterms
        for minterm in minterms.split("\n"):
            if minterm == "": continue

            # for each variable we determine its status (1,0,-) and AND
            # the appropriate value of the variable into product_bdd
            
            product_bdd = BDD.ONE(EditorDD.dd_mgr)
            index = 0
            for var in variables:

                if len(minterm) <= index:
                    print "WARNING: more variables than minterms during parsing of minterm string"
                    break
                
                if minterm[index] == "1":
                    product_bdd *= var.bdd
                elif minterm[index] == "0":
                    product_bdd *= ~var.bdd
                    pass
                index += 1
                pass

            if len(minterm) > index:
                print "WARNING: less variables than minterms during parsing of minterm string"

            sum_bdd += product_bdd
            pass

        return sum_bdd

    def generateEncodings(self, variables):
        """
        Creates a formula representing the condition
        """
        
        # weed out the cases true and false
        # FIXME: dont rely on labels here!!
        label = self.makeLabel(variables)
        if label == "true":
            encoding = VariableEncoding()
            return [ encoding ]
        if label == "false":
            encoding = VariableEncoding()
            encoding.setFalse()
            return [ encoding ]

        # works like makeLabel, just formats the information differently
        formula = []
        encoding_list = []
        for minterm in self.bdd.minterm_string.split("\n"):
            if minterm == "": continue

            clause = []
            encoding = VariableEncoding()

            for var in variables:
                encoding[var.name] = minterm[var.index]
                pass

            encoding_list.append(encoding)
            pass


        return encoding_list

    def substParams(self, param):
        # param is a dict containing parameter-value pairs
        for key in param:
            self.substParam(key, param[key])
            pass
        pass

    def substParam(self, pname, value):
        # nothing to do here, parameters have to be substituted in the
        # variable list
        pass

    def getParams(self):
        # no params here
        return set()
    
    def generateFormula(self, variables):

        encoding_list = self.generateEncodings(variables)

        # return none when the transition is False
        if encoding_list[0].isFalse():
            return None
        
        formula = [ enc.generateFormula() for enc in encoding_list ]
        
        return "( %s )" % ( " || ".join(formula) )

    def to_xml(self, root_doc, parent_node, variables):
        """
        Creates a new element node and returns it.
        variables should be a list of variables that can be given
        to getMintermString
        """
        # returns the newly created element node
        
        n = root_doc.createElement("transitioncondition")

        minterm = root_doc.createTextNode(self.getMintermString(variables))
        n.appendChild(minterm)

        parent_node.appendChild(n)
        return n

    def from_xml(self, root_doc, node, variables):
        """
        Read the condition from an xml file.
        Give the same list of variables as used on saving
        (same order, len and meaning)
        """
        
        import xml.dom
        
        text_node = None
        for child in node.childNodes:
            if child.nodeType == xml.dom.Node.TEXT_NODE:
                text_node = child
                break
            pass

        assert(text_node != None)

        # pre-process the text found in the document
        # TODO: check if this is needed (parseMinterm should do the
        # error checking)
        minterms = ""
        for line in text_node.data.split("\n"):
            line = line.lstrip()
            if line == "": continue

            minterms += line.lstrip()
            minterms += "\n"
            pass
        
        self.setMintermString(minterms, variables)
        pass
    
    def notifyRedraw(self):
        self.changed = True
        pass
    
    pass

class TransitionVariableModel ( TransitionConditionModel ):
    """
    Model to store a single Variable (name and bdd). The bdd is
    created by the constructor and cannot (should not) be changed afterwards
    """
    
    def __init__(self, name):
        ptr = dd.bdd_new_var(EditorDD.dd_mgr)
        var = BDD(ptr, EditorDD.dd_mgr)
        dd.bdd_free(EditorDD.dd_mgr, ptr)
        TransitionConditionModel.__init__(self, var, name)

        pass

    # bdd is read-only
    bdd = property(TransitionConditionModel._getBDD)

    def to_xml(self, root_doc, parent_node, variables):
        
        var_node = root_doc.createElement("variable")
        var_node.setAttribute("name", str(self.name))

        parent_node.appendChild(var_node)
        pass
    
    def from_xml(self, root_doc, node, variables):

        require_xml_attributes(node, ["name"])
        self.name = node.getAttribute("name")

        pass

    def substParam(self, pname, value):
        """
        Substitute parameter pname with value.
        pname must match the regex "[A-Za-z_][A-Za-z0-9_]*"
        """
        
        # check that the parameter name consists only of alphanum characters
        pattern = "\A[A-Za-z_][A-Za-z0-9_]*\Z"
        pattern = re.compile(pattern)
        if not re.match(pattern, pname):
            raise ValueError("invalid parameter name")
        
        # if the parameter occurs in the name it will be substituted
        pattern = "%{" +  re.escape(pname) + "}"
        pattern = re.compile(pattern)
        self.name = re.sub(pattern, str(value), self.name)
        pass

    def getParams(self):
        """
        Get a set of all parameter names used in this transition variable
        """
        params = set()
        pattern = "%{([A-Za-z_][A-Za-z0-9_]*)}"
        pattern = re.compile(pattern)

        for match in re.finditer(pattern, self.name):
            params.add(match.group(1))
            pass

        return params
    
    def _getIndex(self):
        return self.bdd.get_index()
    index = property(_getIndex)

    pass    










#---------------------------------------------------
class MultiAutomatonEditorModel (Model):

    __properties__ = {
        'title' : "Automata"
        }

    def __init__(self, automaton_editors):
        Model.__init__(self)
        self.automata_list =  AutomataListModel(automaton_editors.keys())
        self.automaton_editors = automaton_editors


class AutomataListModel (EntriesModel):

    def __init__(self, automata_names):
        EntriesModel.__init__(self, (gobject.TYPE_PYOBJECT,))
        self.entries = 0
        for name in automata_names:
            self.add_new_model(EntryModel(name))
        return

    def inc_counter(self):
        self.entries += 1
        pass

    def get_counter(self):
        return self.entries

