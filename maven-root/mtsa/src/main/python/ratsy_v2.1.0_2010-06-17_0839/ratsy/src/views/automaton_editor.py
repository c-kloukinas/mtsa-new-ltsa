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

import os.path
import utils.globals
from gtkmvc.view import View 

from views.entries import EntriesView
from automaton_graphic import AutomatonGraphic

import gtk

## ----------------------------------------------------------------------
class AutomatonEditorView (View):

    """View class for the automaton editor,
    the automaton is drawn inside the DrawingArea widget
    using cairo (see AutomatonGraphic)"""

    GLADE_FILE = os.path.join(utils.globals.GLADE_DIR, "automaton_editor.glade")

    def __init__(self, ctrl, is_subview = False):
        # setGraphicContext has to be called to initialize the automaton
        # graphic properly
        self.graphic = None
        top_element = "mainwindow"
        if is_subview:
            top_element = "vbox1"
        View.__init__(self, ctrl, self.GLADE_FILE, top_element)
        return

    def redrawAutomaton(self, automaton, x, y, width, height, crop = False):
        """
        Draw the automaton, updating only the specified rectangle.
        """
        area = self['drawingarea']
        ctx = area.window.cairo_create()

        # set the AutomatonGraphic to use the created context
        self.graphic.setup_context(ctx, x, y, width, height)
        self.graphic.gc.resetSize()
        self.graphic.drawAutomaton(automaton)
        self.graphic.release_context()

        self.updateSize(crop)
        
        pass

    def updateSize(self, crop):
        # set the size request of the drawingarea
        area = self['drawingarea']
        cmw, cmh = area.get_size_request()
        mw, mh = (self.graphic.gc.getMinWidth(),
                  self.graphic.gc.getMinHeight())
        if not crop:
            if cmw > mw:
                mw = cmw
                pass
            if cmh > mh:
                mh = cmh
                pass
            pass
            
        area.set_size_request(mw, mh)
        return
        

    def setTitle(self, title):
        """
        Set window title.
        """
        self.get_top_widget().set_title(title)
        pass
    
    def setGraphicContext(self, graphic_ctx):
        """
        Set the GraphicContext used for drawing the automaton
        """
        self.graphic = AutomatonGraphic(graphic_ctx)
        pass
    
    def destroy(self):
        self.get_top_widget().destroy()
        pass

    def create_variables_view(self, ctrl):
        """
        Create the sub view for the variables
        """
        self.variables = AutomatonVariablesView(ctrl)
        wid = self.variables.get_top_widget()
        self['vbox_variables'].pack_end(wid)
        return

    pass # end of class


class StateView (View):

    """Editor for State attributes"""

    GLADE_FILE = os.path.join(utils.globals.GLADE_DIR, "automaton_editor.glade")

    def __init__(self, ctrl):
        View.__init__(self, ctrl, self.GLADE_FILE, "state_editor")
        return

    def getName(self):
        return self['state_name'].get_text()
    def setName(self, value):
        name = self['state_name']
        name.set_text(str(value))
        name.set_position(-1)
        name.select_region(0,-1)
        return

    def getInitial(self):
        return self['cb_initial'].get_active()
    def setInitial(self, value):
        self['cb_initial'].set_active(bool(value))
        return

    def getAccepting(self):
        return self['cb_accepting'].get_active()
    def setAccepting(self, value):
        self['cb_accepting'].set_active(bool(value))
        return
    
    def destroy(self):
        self.get_top_widget().destroy()
        pass        

    pass # end of class
    


class AutomatonVariablesView (EntriesView):

    def __init__(self, ctrl):
        EntriesView.__init__(self, ctrl)
        return

    pass


class AutomatonVariableEntryView (View):

    # just a proxy for TransitionConditionView
    # it is there to have a corresponding view class
    # for AutomatonVariableEntryCtrl
    
    # TODO there should be nicer solution
    
    def __init__(self, ctrl):
        View.__init__(self, ctrl)
        self.cond_view = TransitionConditionView(ctrl.cond_ctrl)
        return

    def get_name(self):
        return self.cond_view.get_name()
    def get_notes(self):
        return ""

    def destroy(self):
        self.cond_view.destroy()
        pass

    def __getitem__(self, name):
        return self.cond_view[name]
    pass

class TransitionConditionView (View):

    GLADE_FILE = os.path.join(utils.globals.GLADE_DIR, "automaton_editor.glade")
    
    def __init__(self, ctrl):
        View.__init__(self, ctrl, self.GLADE_FILE, "condition_editor")
        return

    def get_name(self):
        return self['entry_name'].get_text()
    def set_name(self, value):
        name = self['entry_name']
        name.set_text(str(value))
        name.set_position(-1)
        name.select_region(0,-1)
        return
    
    def set_name_sensitive(self, value):
        self['entry_name'].set_sensitive(bool(value))
        return

    def destroy(self):
        self.get_top_widget().destroy()
        pass
    
    pass








#---------------------------------------------------------------------
class MultiAutomatonEditorView (View):

    GLADE_FILE = os.path.join(utils.globals.GLADE_DIR, "automaton_editor.glade")

    def __init__(self, ctrl, editor_views):
        View.__init__(self, ctrl, self.GLADE_FILE, "multi_automaton_editor")
        self.editors = editor_views
        return

    def destroy(self):
        self.get_top_widget().destroy()
        pass

    def show_editor(self, name):
        for child in self['vp_editor'].get_children():
            self['vp_editor'].remove(child)
        self['vp_editor'].add(self.editors[name].get_top_widget())

    def create_automata_view(self, ctrl):
        self.automata = EntriesView(ctrl)
        wid = self.automata.get_top_widget()
        self['sw_select'].add_with_viewport(wid)
        return

    pass # end of class
