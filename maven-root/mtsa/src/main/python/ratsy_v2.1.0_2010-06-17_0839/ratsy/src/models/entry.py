##  ===========================================================================
##  Author: Roberto Cavada <cavada@fbk.eu>
##
##  Copyright (c) 2005 by FBK-irst 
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
import xml.dom

# ----------------------------------------------------------------------
class EntryModel (Model):

    """This class represents a general entry, like a signal, a requirement, etc.
    Associated information is:
    name: the entry's name
    notes: textual information about the entry"""

    # observable properties:
    __properties__ = {
        "name" : None,
        }

    def __init__(self, name):
        Model.__init__(self)

        self.name = name
        self.notes = ""
        return

    def get_name(self): return self.name
    def get_notes(self): return self.notes


    def to_xml(self, root_doc, parent_node):
        n = root_doc.createElement("name")        
        n.appendChild(root_doc.createTextNode(self.name))
        parent_node.appendChild(n)

        n = root_doc.createElement("notes")        
        n.appendChild(root_doc.createTextNode(self.notes))
        parent_node.appendChild(n)
        return

    def from_xml(self, root_doc, node):
        for child in node.childNodes:
            if child.nodeType == xml.dom.Node.ELEMENT_NODE and hasattr(self, child.tagName):
                data = ""
                for text_child in child.childNodes:
                    if text_child.nodeType == xml.dom.Node.TEXT_NODE:
                        data += text_child.data
                        pass
                    pass

                data = data.strip()
                if data == "None": data = None
                setattr(self, child.tagName, data)
                pass
            pass
        
        return
    
    pass # end of class


# ----------------------------------------------------------------------
class SignalModel (EntryModel):

    """This class represents a single signal. Associated information are:
    name: the signal's name
    type: the type of the variable holding the signal
    notes: textual information about the signal"""

    # observable properties:
    __properties__ = {
        "type" : None,
        "kind" : None, 
        }

    def __init__(self, name, kind="", type="", auto = False):
        EntryModel.__init__(self, name)
        self.kind = kind
        self.type = type
        self._auto = auto
        return

    def get_type(self): return self.type
    def get_kind(self):
        if self._auto:
            return self.kind + "(A)"
        return self.kind

    def is_auto(self): return self._auto
    def set_auto(self, value):
        self._auto = bool(value)
        pass

    def to_xml(self, root_doc, parent_node):
        sgn = root_doc.createElement("signal")
        
        EntryModel.to_xml(self, root_doc, sgn)

        n = root_doc.createElement("kind")        
        n.appendChild(root_doc.createTextNode(self.kind))
        sgn.insertBefore(n, sgn.lastChild)

        n = root_doc.createElement("type")        
        n.appendChild(root_doc.createTextNode(self.type))
        sgn.insertBefore(n, sgn.lastChild)

        n = root_doc.createElement("auto_signal")
        n.setAttribute("value", str(self._auto))
        sgn.insertBefore(n, sgn.lastChild)

        parent_node.appendChild(sgn)
        return

    def from_xml(self, root_doc, node):
        EntryModel.from_xml(self, root_doc, node)
        for n in node.getElementsByTagName("auto_signal"):
            if n.getAttribute("value") == "True":
                self._auto = True
            else:
                self._auto = False
                pass
            pass
        return
        

    pass # end of class


# ----------------------------------------------------------------------
class PropertyModel (EntryModel):

    """This class represents a single property, like a requirement, an
    assertion, etc.  Associated information are:
    * name: the property's name. 
    * property: the property's specification
    * notes: textual information about the signal"""

    # observable properties:
    __properties__ = {
        "property" : None
        }

    conj_symbol = "&"

    def __init__(self, name):
        EntryModel.__init__(self, name)
        self.property = ""
        self.toggled = "0" # this is used only when read from file
        return

    def get_property(self): return self.property

    def to_xml(self, root_doc, parent_node):
        EntryModel.to_xml(self, root_doc, parent_node)
        
        n = root_doc.createElement("property")        
        n.appendChild(root_doc.createTextNode(self.property))
        parent_node.insertBefore(n, parent_node.lastChild)
        return

    pass # end of class


# ----------------------------------------------------------------------
class RequirementModel (PropertyModel):

    # observable properties:
    __properties__ = {
        "kind" : None,
        "automaton" : None,
        }
    
    def __init__(self, name, kind=""):
        PropertyModel.__init__(self, name)

        # automaton related properties
        self._base_automaton_entry = None
        self._automaton_state_prefix = None
        self._automaton_parameters = {}
        
        self.kind = kind
        return

    def get_kind(self): return self.kind

    def get_automaton(self): return self.automaton

    def updateAutomaton(self):
        if self.base_automaton_entry is None:
            self._automaton_parameters = {}
            if self.automaton:
                self.property = self.automaton.generateFormula(self.automaton_state_prefix)
            return

        self.updateParameters()
        
        self.automaton = self.base_automaton_entry.automaton.deepCopy()
        # change the local copy if necessary (replace template parameters)
        self.automaton.substParams(self.automaton_parameters)
        self.property = self.automaton.generateFormula(self.automaton_state_prefix,
                                                       self.base_automaton_entry.use_dead_state)
        return

    def updateParameters(self):
        params = self.base_automaton_entry.automaton.getParams()

        # ensure that all necessary parameters are in the list
        # otherwise add them with default values
        # TODO is this necessary
        for param in params:
            if not param in self._automaton_parameters:
                self._automaton_parameters[param] = ""
                pass
            pass

        return

    def hasAutomatonParams(self):
        return ( self.base_automaton_entry is not None and
                 len(self.base_automaton_entry.automaton.getParams()) > 0 )
    
    def _getAutomatonParameters(self):
        return self._automaton_parameters
    def _setAutomatonParameters(self, value):
        self._automaton_parameters = value
        self.updateAutomaton()
        pass
    automaton_parameters = property(_getAutomatonParameters,
                                    _setAutomatonParameters)

    def set_custom_automaton(self, automaton, state_prefix):
        self.base_automaton_entry = None
        self.automaton = automaton
        self._automaton_state_prefix = state_prefix
        self.updateAutomaton()
        return
    
    def _getBaseAutomatonEntry(self):
        return self._base_automaton_entry
    def _setBaseAutomatonEntry(self,value):
        if self._base_automaton_entry != value:

            if self._base_automaton_entry is not None:
                self._base_automaton_entry.unregisterObserver(self)
                pass
            self._base_automaton_entry = value

            if value is not None:
                value.registerObserver(self)
                self.updateAutomaton()
                pass
                
            pass
        return
    base_automaton_entry = property(_getBaseAutomatonEntry, _setBaseAutomatonEntry)

    def _getAutomatonStatePrefix(self):
        if self._automaton_state_prefix is None:
            return "%s_state" % (self.name)
        return self._automaton_state_prefix
    def _setAutomatonStatePrefix(self,value):
        if self._automaton_state_prefix != value:
            self._automaton_state_prefix = value
            self.updateAutomaton()
            pass
        return
    automaton_state_prefix = property(_getAutomatonStatePrefix,
                                      _setAutomatonStatePrefix)

    def _getBaseAutomatonName(self):
        if self.base_automaton_entry is None:
            return ""
        return self.base_automaton_entry.get_name()

    def _setBaseAutomatonName(self, value):
        if value == "" or value is None:
            self.base_automaton_entry = None
            return

        from automaton_entries import AutomataModel
        automata = AutomataModel.get_singleton()
        automaton_entry = automata.get_entry_by_name(value)

        if automaton_entry is None:
            return
        self.base_automaton_entry = automaton_entry
        pass
    base_automaton_name = property(_getBaseAutomatonName,
                                   _setBaseAutomatonName)

    def to_xml(self, root_doc, parent_node):
        prop = root_doc.createElement("requirement")
        PropertyModel.to_xml(self, root_doc, prop)

        n = root_doc.createElement("kind")
        n.appendChild(root_doc.createTextNode(self.kind))
        prop.insertBefore(n, prop.lastChild)

        n = root_doc.createElement("base_automaton_name")
        n.appendChild(root_doc.createTextNode(self.base_automaton_name))
        prop.insertBefore(n, prop.lastChild)

        for param in self.automaton_parameters:
            n = root_doc.createElement("automaton_parameter")
            n.setAttribute("name", param)
            n.setAttribute("value", self.automaton_parameters[param])
            prop.insertBefore(n, prop.lastChild)
            pass
        
        if self._automaton_state_prefix is not None:
            n = root_doc.createElement("automaton_state_prefix")
            n.appendChild(root_doc.createTextNode(self.automaton_state_prefix))
            prop.insertBefore(n, prop.lastChild)
            pass
        
        parent_node.appendChild(prop)
        return

    def from_xml(self, root_doc, node):
        ret = PropertyModel.from_xml(self, root_doc, node)
        self._automaton_parameters = {}
        for param_node in node.getElementsByTagName("automaton_parameter"):
            param = param_node.getAttribute("name")
            value = param_node.getAttribute("value")
            self._automaton_parameters[param] = value
            pass
        
        
        self.updateAutomaton()
        return ret

    def property_automaton_change_notification(self, model, old, new):
        if model == self.base_automaton_entry and new != old:
            self.updateAutomaton()
            pass
        return

    def property_use_dead_state_change_notification(self, model, old, new):
        if model == self.base_automaton_entry and new != old:
            self.updateAutomaton()
            pass
        return

    def property_name_change_notification(self, model, old, new):
        if model == self.base_automaton_entry and new != old:
            self.updateAutomaton()
            pass
        return
    
    pass # end of class



# ----------------------------------------------------------------------
class PA_PropertyModel (PropertyModel):
    __properties__ = {
        "status" : None
        }
    
    def __init__(self, name):
        PropertyModel.__init__(self, name)
        return

    def to_xml(self, root_doc, parent_node):
        PropertyModel.to_xml(self, root_doc, parent_node)

        n = root_doc.createElement("status")
        n.appendChild(root_doc.createTextNode(str(self.status)))
        parent_node.insertBefore(n, parent_node.lastChild)
        return
    

    pass # end of class
        

# ----------------------------------------------------------------------
class PossibilityModel (PA_PropertyModel):
    def __init__(self, name):
        PA_PropertyModel.__init__(self, name)
        return

    def to_xml(self, root_doc, parent_node):
        prop = root_doc.createElement("possibility")
        PA_PropertyModel.to_xml(self, root_doc, prop)
        parent_node.appendChild(prop)
        return
    
    pass # end of class


# ----------------------------------------------------------------------
class AssertionModel (PA_PropertyModel):
    def __init__(self, name):
        PA_PropertyModel.__init__(self, name)
        return

    def to_xml(self, root_doc, parent_node):
        prop = root_doc.createElement("assertion")
        PA_PropertyModel.to_xml(self, root_doc, prop)
        parent_node.appendChild(prop)
        return
    
    pass # end of class

