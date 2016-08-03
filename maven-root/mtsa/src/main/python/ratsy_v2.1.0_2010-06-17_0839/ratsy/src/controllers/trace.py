##  ===========================================================================
##  Authors: Roberto Cavada <cavada@fbk.eu>
##           Ingo Pill <ipill@ist.tugraz.at>
##
##  Copyright (c) 2005 by FBK-irst
##  Copyright (c) 2005, 2009, 2010 by Graz University of Technology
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

from gtkmvc.controller import Controller
from models.game import ValueCause
import views.trace

import gtk

# ----------------------------------------------------------------------
class TraceCtrl (Controller):
    """This is the controller for a single trace."""

    def __init__(self, model):
        Controller.__init__(self, model)

        # colours for cell background
        self.bg = "#F0F0F0"
        self.bg_loop = "#D0D0D0"
        self.bg_sel = "#E0E0E0"
        self.bg_loop_sel = "#2020F0"
        self.tips = gtk.Tooltips()
        self.tips.enable()
        return

    def cell_name_func(self, col, cell, model, iter):
        stripe = model.get_value(iter, 0)
        cell.set_property("text", stripe.get_name())
        return

    def cell_data_func(self, col, cell, model, iter, args):
        """@param args is (treeview, step_num)"""
        
        tv, step = args
        stripe = model.get_value(iter, 0)

        cell.set_property("is-boolean", stripe.is_boolean())
        cell.set_property("value", stripe.get_value_at_step(step))
        
        if step > 0: cell.set_property("prev-value", stripe.get_value_at_step(step-1))
        else: cell.set_property("prev-value", None)
        
        if step < stripe.get_steps()-1:
            cell.set_property("next-value", stripe.get_value_at_step(step+1))
        else: cell.set_property("next-value", None)

        # background colours:
        if tv.get_selection().iter_is_selected(iter):
            if model.is_step_in_loop(step+1): cell.set_property("cell-background", self.bg_loop_sel)
            else: cell.set_property("cell-background", self.bg_sel)
        elif model.is_step_in_loop(step+1): cell.set_property("cell-background", self.bg_loop)
        else: cell.set_property("cell-background", self.bg)
        return
                      

    def registerView(self, view):
        Controller.registerView(self, view)

        self.setup_view(view)
        return

    def setup_view(self, view):        
        tv = view['treeview']

        tv.set_model(self.model)

        rend = gtk.CellRendererText()
        col = gtk.TreeViewColumn("Name", rend)
        col.set_cell_data_func(rend, self.cell_name_func)
        col.set_resizable(True)
        tv.append_column(col)

        for i in range(self.model.get_max_steps()):
            rend = views.trace.CellRendererTrace()

            rend.set_property("cell-background", self.bg)
            rend.set_property("waveform-fg-color", "dark green")
            rend.set_property("waveform-sel-fg-color", "light green")
            rend.set_property("bool-waveform-width", 3)
            
            lbl = gtk.Label("Step%d" % (i+1))
            if self.model.is_step_a_loop(i+1):
                # shows an arrow to explicitate that loop begins at that step:
                wid = gtk.HBox()
                ar = gtk.Arrow(gtk.ARROW_DOWN, gtk.SHADOW_IN); ar.show()
                print "IS window:", ar.flags() & gtk.NO_WINDOW
                self.tips.set_tip(ar, "A loop starts at this step")
                self.tips.set_tip(wid, "A loop starts at this step")
                wid.add(ar)
                lbl.show()
                wid.add(lbl)                
            else: wid = lbl
            wid.show()
            
            col = gtk.TreeViewColumn()
            col.set_widget(wid)
            col.pack_start(rend)
            col.set_cell_data_func(rend, self.cell_data_func, (tv, i))            
            tv.append_column(col)
            pass

        return
 
    pass # end of class

class TraceCtrlPS (Controller):
    """This is the controller for a single trace."""

    def __init__(self, model, title="Signal", editable=False, parentCtrl=None):
        Controller.__init__(self, model)
	self.title=title
	self.editable=editable
	self.parentCtrl=parentCtrl
	self.DNC=model
        return

    def set_title(self, title):
        self.title=title
	return	
	
    def get_title(self):
        return self.title
	
    def set_editable(self, editable):
        self.editable=editable
	return

    def is_editable(self):
        return self.editable
	
    def set_parent_Ctrl(self, parent_Ctrl):
        self.parentCtrl=parent_Ctrl
	return

    def get_parent_Ctrl(self):
        return self.parentCtrl
    
    def cell_name_func(self, col, cell, model, iter):
        stripe = model.get_value(iter, 0)
        cell.set_property("text", stripe.get_name())
	return

    def cell_data_func(self, col, cell, model, iter, step):
        stripe = model.get_value(iter, 0)

        cell.set_property("is-boolean", stripe.is_boolean())
        cell.set_property("value", stripe.get_value_at_step(step)[0])
        
        if step > 0: cell.set_property("prev-value", stripe.get_value_at_step(step-1)[0])
        else: cell.set_property("prev-value", None)
        
        if step < stripe.get_steps()-1:
            cell.set_property("next-value", stripe.get_value_at_step(step+1)[0])
        else: cell.set_property("next-value", None)
		
	if ((stripe.get_value_at_step(step)[1])==0):
	  cell.set_property("waveform-fg-color", "dark red")
	  cell.set_property("waveform-sel-fg-color", "red")
	elif ((stripe.get_value_at_step(step)[1])==2):
	  cell.set_property("waveform-fg-color", "black")
	  cell.set_property("waveform-sel-fg-color", "white")  
	else:
	  cell.set_property("waveform-fg-color", "dark green")
	  cell.set_property("waveform-sel-fg-color", "green")
	
        return
                     

    def registerView(self, view):
        Controller.registerView(self, view)

        self.setup_view(view)
        return


    def setup_view(self, view):        
        tv = view['treeview']

        tv.set_model(self.model)

        rend = gtk.CellRendererText()
        col = gtk.TreeViewColumn(self.title, rend)
        col.set_cell_data_func(rend, self.cell_name_func)
	col.set_property("expand", True)
	# for PS this column is not resizable, but the one which expands
        tv.append_column(col)

        for i in range(self.model.get_max_steps()):
            rend = views.trace.CellRendererTrace()

            # for PS we have only one loop and distinct with the bg color
	    # between the finite and infinite part
	    if i<self.model.loops[0]:
	      rend.set_property("cell-background", "#C0C0C0")
	    else:
              rend.set_property("cell-background", "#909090")
            #rend.set_property("frame-fg-color", "dark red")
            rend.set_property("waveform-fg-color", "dark green")
            rend.set_property("waveform-sel-fg-color", "green")
        
            col = gtk.TreeViewColumn("Step%d" % (i+1), rend)
            col.set_cell_data_func(rend, self.cell_data_func, i)            
            tv.append_column(col)
            pass

        return
	

    def update_view(self):  # added by Ipill      
        tv = self.view['treeview']

        # remove waveform
        for i in tv.get_columns():
	  tv.remove_column(i)
	  
	rend = gtk.CellRendererText()
        col = gtk.TreeViewColumn(self.title, rend)
        col.set_cell_data_func(rend, self.cell_name_func)
	col.set_property("expand", True)
	# for PS this column is not resizable, but the one which expands
        tv.append_column(col)
		
        for i in range(self.model.max_loop):
            rend = views.trace.CellRendererTrace()
            # for PS we have only one loop and distinct with the bg color
	    # between the finite and infinite part
	    if i<self.model.loops[0]:
	      rend.set_property("cell-background", "#C0C0C0")
	    else:
              rend.set_property("cell-background", "#909090")
            #rend.set_property("frame-fg-color", "dark red")
            rend.set_property("waveform-fg-color", "dark green")
            rend.set_property("waveform-sel-fg-color", "green")
        
            col = gtk.TreeViewColumn("Step%d" % (i+1), rend)
            col.set_cell_data_func(rend, self.cell_data_func, i)            
            tv.append_column(col)
            pass

        return
   
    def edit_menu(self, pathinfo):
        menu = gtk.Menu()

        item = gtk.MenuItem("Insert timestep")
        item.connect("activate", self.parentCtrl.insertTimeStep, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Remove timestep")
        item.connect("activate", self.parentCtrl.removeTimeStep, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Fix value to False")
        item.connect("activate", self.parentCtrl.setSignalValueToFalse, pathinfo)
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Fix value to True")
        item.connect("activate", self.parentCtrl.setSignalValueToTrue, pathinfo)        
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Set to 'Do not care'")
        item.connect("activate", self.parentCtrl.setSignalValueToDNC, pathinfo)        
        item.show()
        menu.append(item)

        return menu

    def signal_menu(self, pathinfo):
        menu = gtk.Menu()
	
        item = gtk.MenuItem("Fix current values of this signal")
        item.connect("activate", self.parentCtrl.fixSignalValues, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Fix all values of this signal to False")
        item.connect("activate", self.parentCtrl.setSignalToFalse, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Fix all values of this signal to True")
        item.connect("activate", self.parentCtrl.setSignalToTrue, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Set all values of this signal to 'Do not care'")
        item.connect("activate", self.parentCtrl.setSignalToDNC, pathinfo )
        item.show()
        menu.append(item)
    
        return menu

    def on_treeview_button_press_event(self, treeview, event):
        
        #self.edit_entry_at(self.model.get_iter(pthinfo[0]))
        #return True
        
	if ((event.button == 3) & (self.editable==True)):
	    pathinfo = treeview.get_path_at_pos(int(event.x), int(event.y))
	    	    
	    if (pathinfo is None): return False
	    if (pathinfo[1]==self.view['treeview'].get_column(0)): 
	      menu = self.signal_menu(pathinfo)
	      menu.popup(None, None, None, event.button, event.time)
	    else:
	      menu = self.edit_menu(pathinfo)
              menu.popup(None, None, None, event.button, event.time)

            return True

        return False        

 
    pass # end of class




class TraceCtrlGame (Controller):
    """
    The controller for a single trace in the game.

    It differs from the base trace controller and from the trace controller
    for property simulation in the menu options and in handling the current
    step of the play.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, model, title = "Signal", parent_ctrl = None):
        """
        Constructor.

        @param model: The model behind the controller.
        @type model: L{TraceModelGame}
        @param title: The title of the trace.
        @type title: string
        @param parent_ctrl: The main controller of the game.
        @type parent_ctrl: L{GameCtrl}
        """

        Controller.__init__(self, model)

        #: The title of the trace.
        #: @type: string
        self.title = title

        #: The main controller of the game.
        #: @type: L{GameCtrl}
        self.parent_ctrl = parent_ctrl

        #: A flag that indicates if the current step is editable.
        #: @type: bool
        self.current_state_editable = False

        #: A flag that indicates if every step is editable.
        #: @type: bool
        self.everything_editable = False

        #: A flag that indicates if steps can be displayed in automata.
        #: @type: bool
        self.display_step_in_automata_enabled = False

    def set_title(self, title):
        """
        Changes the title of the trace.

        @param title: The new title.
        @type title: string
        """

        self.title=title

    def get_title(self):
        """
        Returns the title of the trace.

        @return: The title of the trace.
        @rtype: string
        """

        return self.title

    def set_current_state_editable(self, editable):
        """
        Enables or disables editing of the current step.

        @param editable: True if the current step should be editable and
               False if it should not be editable.
        @type editable: bool 
        """

        self.current_state_editable=editable

    def is_current_state_editable(self):
        """
        Returns True if the current step is editable and False otherwise.

        @return: True if the current step is editable and False otherwise.
        @rtype: bool
        """

        return self.current_state_editable

    def set_everything_editable(self, editable):
        """
        Enables or disables editing of all steps.

        @param editable: True if all steps should be editable and
               False if they should not be editable.
        @type editable: bool
        """

        self.everything_editable = editable

    def is_everything_editable(self):
        """
        Returns True if all steps are editable and False otherwise.

        @return: True if the all steps are editable and False otherwise.
        @rtype: bool
        """

        return self.everything_editable

    def enable_display_step_in_automata(self, enable):
        """
        Enables or disables that steps can be displayed in automata.

        @param enable: True if it should be possible that steps can be
               displayed in automata, False otherwise.
        @type enable: bool
        """

        self.display_step_in_automata_enabled = enable

    def is_display_step_in_automata_enabled(self):
        """
        Returns True if steps can be displayed in automata and False otherwise.

        @return: True if steps can be displayed in automata and False otherwise.
        @rtype: bool
        """

        return self.display_step_in_automata_enabled

    def set_parent_ctrl(self, parent_ctrl):
        """
        Changes the parent controller.

        @param parent_ctrl: The new parent controller.
        @type parent_ctrl: L{GameCtrl}
        """

        self.parent_ctrl = parent_ctrl

    def get_parent_ctrl(self):
        """
        Returns the parent controller.

        @return: The parent controller.
        @rtype: L{GameCtrl}
        """

        return self.parent_ctrl

    def registerView(self, view):
        """
        Registers the view in the controller.

        @param view: The view corresponding to this controller.
        @type: L{TraceView}
        """

        Controller.registerView(self, view)
        tv = view['treeview']
        tv.set_model(self.model)
        self.update_view()

    def update_view(self):
        """
        Updates the trace view.
        """

        tv = self.view['treeview']

        # remove the old waveform:
        for i in tv.get_columns():
            tv.remove_column(i)

        # create the column with the signal names:
        rend = gtk.CellRendererText()
        col = gtk.TreeViewColumn(self.title, rend)
        col.set_cell_data_func(rend, self._cell_name_func)
        col.set_property("expand", True)
        tv.append_column(col)

        # create the columns with the signal values:
        for i in range(self.model.max_loop):
            rend = views.trace.CellRendererTrace()
            if self.model.loops[0] == None or i < self.model.loops[0]:
                # we are in the finite stem:
                rend.set_property("cell-background", "#C0C0C0")
            else:
                # we are in the infinite loop:
                rend.set_property("cell-background", "#909090")

            col = gtk.TreeViewColumn("Step%d" % (i+1), rend)
            col.set_cell_data_func(rend, self._cell_data_func, i)

            if i == self.model.current_time_step:
                # The current time step is marked with red color:
                label = gtk.Label()
                txt = "<span foreground='red'>Step%d </span>" % (i+1)
                label.set_markup(txt)
                col.set_widget(label)
                label.show()
            tv.append_column(col)


    def _cell_name_func(self, col, cell, model, iter):
        """
        The function called to get data for the first column.

        This function is called to fill cells of the first column (the column
        containing the signal names) with values.

        @param col: The column to fill with data (always the first column).
        @type col: gtk.TreeViewColumn
        @param cell: The renderer for the cell in the column to fill with data.
        @type cell: gtk.CellRenderer
        @param model: The TreeModel for the entire TreeView.
        @type model: gtk.TreeModel
        @param iter: The iterator pointing at the row.
        @type iter: gtk.TreeIter
        """

        stripe = model.get_value(iter, 0)
        cell.set_property("text", stripe.get_name())

    def _cell_data_func(self, col, cell, model, iter, step):
        """
        The function called to get data for the colums representing steps.

        This function is called to fill cells of the columns that contain
        signal values for the different time steps.

        @param col: The column to fill with data.
        @type col: gtk.TreeViewColumn
        @param cell: The renderer for the cell in the column to fill with data.
        @type cell: gtk.CellRenderer
        @param model: The TreeModel for the entire TreeView.
        @type model: gtk.TreeModel
        @param iter: The iterator pointing at the row.
        @type iter: gtk.TreeIter
        @param step: The time step of the column.
        @type step: int
        """

        stripe = model.get_value(iter, 0)

        cell.set_property("is-boolean", stripe.is_boolean())

        # Setting the value:
        if step >= stripe.get_steps():
            cell.set_property("value", None)
            return
        cell.set_property("value", stripe.get_value_at_step(step)[0])
        if step > 0:
            cell.set_property("prev-value", stripe.get_value_at_step(step-1)[0])
        else:
            cell.set_property("prev-value", None)
        if step < stripe.get_steps()-1:
            cell.set_property("next-value", stripe.get_value_at_step(step+1)[0])
        else:
            cell.set_property("next-value", None)

        # Setting the color:
        cause = stripe.get_value_at_step(step)[1]
        if cause == ValueCause.USER_SELECTION:
            cell.set_property("waveform-fg-color", "dark red")
            cell.set_property("waveform-sel-fg-color", "red")
        elif cause == ValueCause.NO_OTHER_CHOICE:
            cell.set_property("waveform-fg-color", "black")
            cell.set_property("waveform-sel-fg-color", "white")
        elif cause == ValueCause.CONSEQUENCE_OF_USER_SELECTION:
            cell.set_property("waveform-fg-color", "dark blue")
            cell.set_property("waveform-sel-fg-color", "blue")
        else:
            cell.set_property("waveform-fg-color", "dark green")
            cell.set_property("waveform-sel-fg-color", "green")

    def _get_signal_name(self, pathinfo):
        """
        Returns the name of the signal, given the pathinfo in the treeview.

        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell. 
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        @return: The name of the signal, given the pathinfo in the treeview.
        @rtype: string
        """

        iter = self.model.get_iter(pathinfo[0])
        return self.model.get_value(iter, 0).get_name()

    def _get_step(self, pathinfo):
        """
        Returns the time step, given the pathinfo in the treeview.

        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        @return: The the time step, given the pathinfo in the treeview.
        @rtype: int
        """

        return int((pathinfo[1].get_title()[4:]), 10) -1

    def _show_in_automata(self, menu_item, pathinfo):
        """
        Shows the time step in the automata.

        This method is called when the user selects the menu item to show a
        certain time step in the automata. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        step = self._get_step(pathinfo)
        self.parent_ctrl.show_step_in_automata(step)

    def _set_signal_value_to_false(self, menu_item, pathinfo):
        """
        Sets the signal value in the time step to 0.

        This method is called when the user selects the menu item to set the
        signal value to false. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        signal_name = self._get_signal_name(pathinfo)
        step = self._get_step(pathinfo)
        self.parent_ctrl.set_signal_value_to(step, signal_name, 0)

    def _set_signal_value_to_true(self, menu_item, pathinfo):
        """
        Sets the signal value in the time step to 1.

        This method is called when the user selects the menu item to set the
        signal value to true. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        signal_name = self._get_signal_name(pathinfo)
        step = self._get_step(pathinfo)
        self.parent_ctrl.set_signal_value_to(step, signal_name, 1)

    def _set_signal_value_to_dnc(self, menu_item, pathinfo):
        """
        Sets the signal value in the time step to 'don't care'.

        This method is called when the user selects the menu item to set the
        signal value to 'don't care'. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        signal_name = self._get_signal_name(pathinfo)
        step = self._get_step(pathinfo)
        self.parent_ctrl.set_signal_value_to(step, signal_name, None)

    def _put_into_loop(self, menu_item, pathinfo):
        """
        Puts a certain time step into the infinite loop.

        This method is called when the user selects the menu item to put a
        certain time step into the loop. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        step = self._get_step(pathinfo)
        self.parent_ctrl.put_into_loop(step)

    def _remove_from_loop(self, menu_item, pathinfo):
        """
        Removes a certain time step from the infinite loop.

        This method is called when the user selects the menu item to remove a
        certain time step from the loop. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        step = self._get_step(pathinfo)
        self.parent_ctrl.remove_from_loop(step)

    def _set_all_values_to_false(self, menu_item, pathinfo):
        """
        Sets the signal value in all time steps to 0.

        This method is called when the user selects the menu item to set the
        signal value in all time steps to false. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        signal_name = self._get_signal_name(pathinfo)
        self.parent_ctrl.set_all_values_to(signal_name, 0)

    def _set_all_values_to_true(self, menu_item, pathinfo):
        """
        Sets the signal value in all time steps to 1.

        This method is called when the user selects the menu item to set the
        signal value in all time steps to true. The request is forwarded to the
        game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        signal_name = self._get_signal_name(pathinfo)
        self.parent_ctrl.set_all_values_to(signal_name, 1)

    def _set_all_values_to_dnc(self, menu_item, pathinfo):
        """
        Sets the signal value in all time steps to 'don't care'.

        This method is called when the user selects the menu item to set the
        signal value in all time steps to 'don't care'. The request is
        forwarded to the game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        signal_name = self._get_signal_name(pathinfo)
        self.parent_ctrl.set_all_values_to(signal_name, None)



    def _insert_time_step_before(self, menu_item, pathinfo):
        """
        Inserts a time step bofore the clicked time step.

        This method is called when the user selects the menu item to insert a
        new time step before the clicked time step. The request is
        forwarded to the game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        step = self._get_step(pathinfo)
        self.parent_ctrl.insert_time_step_before(step)

    def _insert_time_step_after(self, menu_item, pathinfo):
        """
        Inserts a time step after the clicked time step.

        This method is called when the user selects the menu item to insert a
        new time step after the clicked time step. The request is
        forwarded to the game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """

        step = self._get_step(pathinfo)
        self.parent_ctrl.insert_time_step_before(step + 1)

    def _remove_time_step(self, menu_item, pathinfo):
        """
        Removes a certain time step.

        This method is called when the user selects the menu item to remove a
        certain time step. The request is forwarded to the game controller.

        @param menu_item: The clicked menu item.
        @type menu_item: gtk.MenuItem
        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        """
        step = self._get_step(pathinfo)
        self.parent_ctrl.remove_time_step(step)


    def _signal_menu(self, pathinfo):
        """
        Creates the menu if the user clicks on the singal names.

        A menu only appears when everything in the trace is editable.

        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        @return: The menu. It is empty if not everything in the trace is
                 editable.
        @rtype: gtk.Menu
        """

        menu = gtk.Menu()
        if not self.everything_editable:
            return menu

        item = gtk.MenuItem("Fix all values of this signal to False")
        item.connect("activate", self._set_all_values_to_false, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Fix all values of this signal to True")
        item.connect("activate", self._set_all_values_to_true, pathinfo )
        item.show()
        menu.append(item)

        item = gtk.MenuItem("Set all values of this signal to 'Do not care'")
        item.connect("activate", self._set_all_values_to_dnc, pathinfo )
        item.show()
        menu.append(item)

        return menu


    def _edit_menu(self, pathinfo):
        """
        Creates the menu if the user clicks on the singal values.

        A menu only appears when everything in the trace is editable or when
        the current step is editable and the user clicked on the current step.

        @param pathinfo: A tuple containing:
                          - A tree path (x,y - realtive to widget)
                          - A gtk.TreeViewColumn object
                          - The X coordinate relative to the cell
                          - The Y coordinate relative to the cell.
        @type pathinfo: ((int, int), gtk.TreeViewColumn, int ,int)
        @return: The menu. It might be empty if the user should not be able to
                 edit the signal value.
        @rtype: gtk.Menu
        """

        menu = gtk.Menu()

        step = self._get_step(pathinfo)
        current_step = self.model.current_time_step
        first_in_loop = self.model.max_loop
        if len(self.model.loops) > 0 and self.model.loops[0] != None and \
           self.model.loops[0] < first_in_loop:
            first_in_loop = self.model.loops[0]
        something_editable = self.current_state_editable or \
                             self.everything_editable

        menu = gtk.Menu()

        if self.everything_editable or \
           (self.current_state_editable and step == current_step):
            item = gtk.MenuItem("Fix value to False")
            item.connect("activate", self._set_signal_value_to_false, pathinfo)
            item.show()
            menu.append(item)

            item = gtk.MenuItem("Fix value to True")
            item.connect("activate", self._set_signal_value_to_true, pathinfo)
            item.show()
            menu.append(item)

            item = gtk.MenuItem("Set to 'Do not care'")
            item.connect("activate", self._set_signal_value_to_dnc, pathinfo)
            item.show()
            menu.append(item)

        if self.display_step_in_automata_enabled:
            item = gtk.MenuItem("Show step in automata")
            item.connect("activate", self._show_in_automata, pathinfo)
            item.show()
            menu.append(item)

        if something_editable and step == first_in_loop - 1:
            item = gtk.MenuItem("Put time step into loop")
            item.connect("activate", self._put_into_loop, pathinfo)
            item.show()
            menu.append(item)

        if something_editable and step == first_in_loop:
            item = gtk.MenuItem("Remove time step from loop")
            item.connect("activate", self._remove_from_loop, pathinfo)
            item.show()
            menu.append(item)

        if self.everything_editable:
            item = gtk.MenuItem("Insert time step before")
            item.connect("activate", self._insert_time_step_before, pathinfo)
            item.show()
            menu.append(item)

            item = gtk.MenuItem("Insert time step after")
            item.connect("activate", self._insert_time_step_after, pathinfo)
            item.show()
            menu.append(item)

            item = gtk.MenuItem("Remove time step")
            item.connect("activate", self._remove_time_step, pathinfo)
            item.show()
            menu.append(item)

        return menu

    # ------------------------------------------------------------ #
    #                            Signals                           #
    # ------------------------------------------------------------ #    

    def on_treeview_button_press_event(self, treeview, event):
        """
        Shows a popup menu if the user rightclicked in the trace.

        This method is called when the user clicked somewhere in the trace.
        We only react to right clicks. If the user clicked on the first
        column we pop up the signal menu. Otherwise we pop up the edit-menu.
        """
        if not event.button == 3:
            return False
        # find out where the user clicked:
        pathinfo = treeview.get_path_at_pos(int(event.x), int(event.y))
        # The returned pathinfo is a tuple containing:
        # - A tree path (x,y - realtive to widget)
        # - A gtk.TreeViewColumn object
        # - The X coordinate relative to the cell
        # - The Y coordinate relative to the cell.
        # type: ((int, int), gtk.TreeViewColumn, int ,int)
        if (pathinfo is None):
            return False

        if (pathinfo[1] == self.view['treeview'].get_column(0)): 
            menu = self._signal_menu(pathinfo)
            if len(menu.get_children()) <= 0:
                # if there are no elements in the menu, we do not pop it up:
                return False
            menu.popup(None, None, None, event.button, event.time)
            return True
        
        menu = self._edit_menu(pathinfo)
        if len(menu.get_children()) <= 0:
            # if there are no elements in the menu, we do not pop it up:
            return False
        menu.popup(None, None, None, event.button, event.time)
        return True

