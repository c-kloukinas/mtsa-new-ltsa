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

from models.entries import EntriesModel
from models.entry import EntryModel
from models.automaton_editor import Automaton

import gtk
import gobject

class AutomatonEntryModel (EntryModel):

    """Wrapper class for the Automaton class"""

    __properties__ = {
        "automaton" : None,
        "use_dead_state" : True,
        }
    
    def __init__(self, name, automaton = None):
        EntryModel.__init__(self, name)
        self.automaton = automaton
        return

    def to_xml(self, root_doc, parent_node):
        assert not self.automaton is None
        aut = root_doc.createElement("automaton_entry")
        
        EntryModel.to_xml(self, root_doc, aut)
        self.automaton.to_xml(root_doc, aut)

        aut.setAttribute("use_dead_state", str((self.use_dead_state)))
        
        parent_node.appendChild(aut)
        return

    def from_xml(self, root_doc, node):
        EntryModel.from_xml(self, root_doc, node)

        for automaton_node in node.getElementsByTagName("automaton"):
            self.automaton = Automaton()
            self.automaton.from_xml(root_doc,node)
            pass

        if node.hasAttribute("use_dead_state"):
            if node.getAttribute("use_dead_state") == "True":
                self.use_dead_state = True
            else:
                self.use_dead_state = False
                pass
            pass
                

        return

    pass # end of class

class AutomataModel(EntriesModel):
    """The model of the Automata frame"""

    __counter = 0
    __single = None

    def __init__(self):
        EntriesModel.__init__(self, (gobject.TYPE_PYOBJECT,))

        # FIXME: there should be a better way to make
        # PropertyModel know about the automata
        if AutomataModel.__single is not None:
            #print "Automata Model singleton constructed, overriding previous singleton"
            pass
        AutomataModel.__single = self
            
        return

    def clear(self):
        """Cleans up the content"""
        EntriesModel.clear(self)
        self.__counter = 0
        return

    def get_counter(self): return self.__counter
    def inc_counter(self): self.__counter += 1

    @staticmethod
    def get_singleton():
        return AutomataModel.__single
    
    def to_xml(self, root_doc, parent_node):
        autom = root_doc.createElement("automata")
        EntriesModel.to_xml(self, root_doc, autom)
        parent_node.appendChild(autom)
        return

    def from_xml(self, root_doc, node):
        signals = node.getElementsByTagName("automaton_entry")
        for child in signals:
            model = AutomatonEntryModel("")
            model.from_xml(root_doc, child)
            self.add_new_model(model)
            pass

        return

    pass
