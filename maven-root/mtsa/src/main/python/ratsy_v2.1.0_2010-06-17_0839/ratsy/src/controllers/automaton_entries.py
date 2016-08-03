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

from controllers.entries import EntriesCtrl
from controllers.entry import EntryCtrl

import models
import views
import controllers

from models.automaton_entries import AutomatonEntryModel
from views.automaton_entries import AutomatonEntryView
from models.automaton_editor import Automaton

import utils.globals

class AutomataCtrl (EntriesCtrl):

    def __init__(self, model, parent_ctrl):
        EntriesCtrl.__init__(self, model, parent_ctrl)

        return

    def setup_treeview(self, view):
        EntriesCtrl.setup_treeview(self, view)

        tv = view['treeview']
        tv.get_selection().connect("changed", self.on_selection_changed)
        # no additional columns at the moment
        return

    def edit_entry_at(self, iter):
        m = self.model.get_value(iter, 0)
        if self.pending_dialogs.has_key(m):
            c,v,e = self.pending_dialogs[m]
            v.get_top_widget().present()
        else:
            c = AutomatonEntryCtrl(m, self)
            v = AutomatonEntryView(c, "Edit an existing automaton", m.get_name())
            self.pending_dialogs[m] = (c,v,False) # 3rd arg is "editing mode"
            pass

    def create_new(self):
        m = AutomatonEntryModel(self.model.get_new_instance_name("automaton"),
                                Automaton())
        c = AutomatonEntryCtrl(m, self)
        v = AutomatonEntryView(c, "Create a new automaton", m.get_name())
        self.pending_dialogs[m] = (c, v, True)
        return

    def delete(self):
        iters = self.get_selected_models()
        num = len(iters)
        if num == 0: return
        txt = "automata"
        if num == 1: txt = "automaton"
        res = utils.dialogs.open_warning_request_cancel_ok(
                 "You are going to delete %d %s" % (num, txt),  
                 "After deletion is performed, the %s will be not recoverable." % txt)
        if not res: return

        # remove it
        tv = self.view['treeview']
        sel = tv.get_selection()
        sel.unselect_all()

        for iter in iters:
            m = self.model.get_value(iter, 0)
            if self.pending_dialogs.has_key(m):
                c,v,e = self.pending_dialogs[m]
                v.destroy()
                del self.pending_dialogs[m]
                pass
            self.model.remove(iter)
            pass

        self.model.changed = True
        return
            

    def on_selection_changed(self, selection):
        self.parent_ctrl.enable_automata_editing(len(self.get_selected_models()) > 0)
        return
    
    pass


class AutomatonEntryCtrl (EntryCtrl):

    def __init__(self, model, parent_ctrl = None):
        EntryCtrl.__init__(self, model, parent_ctrl)
        self.editor_model = None
        self.editor_ctrl = None
        self.editor_view = None
        self.cloned_automaton = None

        return

    def registerView(self, view):
        EntryCtrl.registerView(self, view)
        self.updateFormula()
        self.view['button_ok'].set_sensitive(True)
        self.view['checkbutton_use_dead_state'].set_active(self.model.use_dead_state)
        return

    def on_button_ok_clicked(self, button):
        if not self.cloned_automaton is None:
            self.model.automaton = self.cloned_automaton.deepCopy()
            pass
        self.model.use_dead_state = self.view['checkbutton_use_dead_state'].get_active()
        
        if self.parent_ctrl: self.parent_ctrl.commit_entry(self.model)
        return

    def on_button_edit_clicked(self, button):
        self.editAutomaton()
        return

    def updateFormula(self):
        # update the formula of the view here
        automaton = self.model.automaton
        if not self.cloned_automaton is None:
            automaton = self.cloned_automaton
            pass
            
        self.view.set_formula(automaton.generateFormula("s",
                                                        self.view['checkbutton_use_dead_state'].get_active()))
        return

    def editAutomaton(self):
        if not self.editor_ctrl is None:
            self.editor_view.get_top_widget().present()
            return
        
        if not self.cloned_automaton is None:
            automaton = self.cloned_automaton.deepCopy()
        else:
            automaton = self.model.automaton.deepCopy()
        
        self.editor_model = models.automaton_editor.AutomatonEditorModel(automaton)
        self.editor_ctrl = controllers.automaton_editor.AutomatonEditorCtrl(self.editor_model)
        self.editor_view = views.automaton_editor.AutomatonEditorView(self.editor_ctrl)
        self.editor_model.registerObserver(self)
        self.editor_view.setTitle("Automaton Editor: %s" % (self.model.name))
        
        # TODO hide the window, until the automaton editor is closed
        self.view.get_top_widget().hide()
        
        return

    def on_destroy_automaton_editor(self, widget):
        self.view.get_top_widget().show()
        self.updateFormula()
        self.editor_model = None
        self.editor_ctrl = None
        self.editor_view = None
        return
    
    def on_textview_what_buffer_changed(self, buffer):
        pass

    def on_checkbutton_use_dead_state_toggled(self, widget):
        self.updateFormula()
        pass

    def on_entry_name_changed(self, entry):
        self.view.set_window_title()
        if self.editor_view is not None:
            self.editor_view.setTitle("Automaton Editor: %s" % (self.model.name))
        pass

    def property_exit_status_change_notification(self, model, old, new):
        if model != self.editor_model:
            return
        
        if new == True:
            self.cloned_automaton = model.automaton.deepCopy()
            self.updateFormula()
            pass

        self.view.get_top_widget().show()
        model.unregisterObserver(self)
        self.editor_model = None
        self.editor_ctrl = None
        self.editor_view = None
        pass

    pass


        
