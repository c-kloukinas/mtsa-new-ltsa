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


from gtkmvc.controller import Controller
from models.automaton_editor import Vector2D

from models.automaton_editor import StateModel, EdgeModel, WaypointModel
from models.automaton_editor import TransitionConditionModel, TransitionVariableModel

from views.automaton_editor import StateView, TransitionConditionView, AutomatonVariableEntryView
from views.automaton_graphic import GraphicContext

from controllers.entries import EntriesCtrl

import models.project
import utils.dialogs

import gtk
import math
from bddwrap import BDD


## ----------------------------------------------------------------------
class AutomatonEditorCtrl (Controller):
    """
    Controller for the automaton editor. Input handling
    (place states, draw edges, ...) is done by the Behaviour
    classes
    """

    def __init__(self, model):
        Controller.__init__(self, model)

        # create a sub-controller for the variable list
        self.variables = \
            AutomatonVariablesCtrl(self.model.automaton.variables_model, self.model.automaton,
                                   self)

        self.pending_dialogs = {}

        self.setBehaviour(BehaviourIdle(self))
        return

    def registerView(self, view):
        Controller.registerView(self, view)
        self.setup_view(view)
        
        # draw the automaton for the first time
        self.model.needs_redraw = True
        
        return

    def setup_view(self, view):
        # setup the sub-view for the variable list
        view.create_variables_view(self.variables)

        # set up the GraphicContext
        scale = 1.0
        self.model.graphic_ctx = GraphicContext(scale)
        self.view.setGraphicContext(self.model.graphic_ctx)
        
        # sync autocomplete setting to view
        view['tbutton_autocomplete'].set_active(self.model.automaton.autocomplete)

        # send a toggled signal, to sync the gridsize to
        # the current button state (as set up in glade)
        view['tbutton_align'].toggled()
        return

    def enableEditing(self, enable = True):
        """
        Enables or disables editing
        """
        if not enable:
            self.model.current_behaviour = BehaviourNoEdit(self)
            self.view['vbuttonbox1'].hide()
        else:
            self.model.current_behaviour = BehaviourIdle(self)
            self.view['vbuttonbox1'].show()
            pass
        self.view['vbox_variables'].set_sensitive(enable)
        return
    
    def getClickedObjects(self, pos):
        """
        Returns a 3-tuple of lists of states, edges and waypoints
        that were clicked on (at position pos)
        """
        graphic = self.view.graphic
        states = graphic.findClickedStates(self.model.automaton, pos)
        edges = graphic.findClickedEdges(self.model.automaton, pos)
        waypoints = graphic.findClickedWaypoints(self.model.automaton, pos)
        return (states, edges, waypoints)

    def clearSelection(self):
        """
        Clear the current selection
        """
        for obj in self.model.selection:
            obj.deSelect()
            pass
        
        self.model.selection = []
        pass

    def getSelection(self):
        return self.model.selection

    def isAnythingAlreadySelected(self, clicked_objects):
        """
        Check if anything in the clicked_objects is already selected.
        clicked_objects is a 3tuple as returned by getClickedObjects
        """

        if len(self.model.selection) == 0:
            return False
        
        for lst in clicked_objects:
            for obj in lst:
                if obj in self.model.selection:
                    return True
                pass
            pass
        return False

    def doSelect(self, objects):
        """
        Add the objects to the selection
        objects is a list of objects (EdgeModel, StateModel, ...)
        """
        for obj in objects:
            if obj != None:
                obj.select()
                self.model.selection.append(obj)
                # added by RK (king@sbox.tugraz.at) to get a change notification
                self.model.selection = self.model.selection 
                pass
            pass

        pass

    def toggleSelect(self, objects):
        """
        Toggle the selection status of the given objects
        """

        for obj in objects:
            if not obj is None:
                if obj in self.model.selection:
                    obj.deSelect()
                    self.model.selection.remove(obj)
                    self.model.selection = self.model.selection
                else:
                    obj.select()
                    self.model.selection.append(obj)
                    self.model.selection = self.model.selection
                    pass
                pass
            pass
        return

    def doEdit(self, object):
        """
        Open the edit dialog for
        the specified object
        """

        # do not edit the edge but the condition
        if isinstance(object, EdgeModel):
            object = object.condition
            pass

        if self.pending_dialogs.has_key(object):
            ctrl, view = self.pending_dialogs[object]
            view.get_top_widget().present()
            return

        
        if isinstance(object, StateModel):
            model = object
            ctrl = StateCtrl(object, self)
            view = StateView(ctrl)
        elif isinstance(object, TransitionConditionModel):
            model = object
            ctrl = TransitionConditionCtrl(object, self.model.automaton, self)
            view = TransitionConditionView(ctrl)
        else:
            # this should not be reached
            raise TypeError("can not edit object of type " + str(type(object)))

        self.pending_dialogs[model] = (ctrl, view)
        pass

    # TODO clean up the commit / rollup semantics
    def commitEntry(self, model):
        """
        Just checks for duplicate names and return True if successful.
        Caller is responsible for updating the model (different from commit_entry)
        """
        assert self.pending_dialogs.has_key(model)

        del self.pending_dialogs[model]
        return True

    def rollupEntry(self, model):
        """
        Just deletes the model from the pending_dialogs. The
        caller is responsible for destroying the view. (different from rollup_entry)
        """
        assert self.pending_dialogs.has_key(model)

        del self.pending_dialogs[model]
        pass
    
    def chooseSmallestObject(self, clicked_objects):
        """
        return the "smallest" object, i.e. select the first one
        available in the order waypoints, states, edges
        clicked objects is the tuple (states, edges, waypoints)
        """
        states, edges, waypoints = clicked_objects

        if len(waypoints) > 0:
            return waypoints[0]
        if len(states) > 0:
            return states[0]
        if len(edges) > 0:
            return edges[0]
        return None

    def chooseSmallestUnselectedObject(self, clicked_objects):
        """
        return the smallest object that is not selected
        """
        states, edges, waypoints = clicked_objects

        waypoints = [ w for w in waypoints if not w.selected ]
        edges = [ e for e in edges if not e.selected ]
        states = [ s for s in states if not s.selected ]

        return self.chooseSmallestObject( (states, edges, waypoints) )

    def calcEdgeLength(self, edge):
        """
        Approximate the lenght of the given edge.
        This is a helper method for dragEdgeLabel to get the scaling right
        """
        
        # this is just an approximation and not exact

        # circle edge
        if edge.src == edge.dst:
            return 4* abs(edge.waypoints[0].position - edge.src.position)

        if edge.dst is None:
            return abs(edge.src.position - edge.waypoints[0].position)
        
        # sum up all the segments
        length = 0.0
        prevpos = edge.src.position
        for wp in edge.waypoints:
            length += abs(wp.position - prevpos)
            prevpos = wp.position
            pass
        length += abs(edge.dst.position - prevpos)
        return length
        

    def dragEdgeLabel(self, edge, delta):
        """
        Drag an edge label.
        delta is a Vector2D specifying the distance and direction to drag
        """

        # TODO improve the usability of this
        # at the moment only the x component of the mouse movement
        # will drag the label (positive direction is towards the dest of the edge)
        diff = delta * Vector2D(8.0 / self.calcEdgeLength(edge), 0.0)
        edge.labelpos += diff
        pass

    def dragEdge(self, edge, delta):
        """
        Drag the edge by moving all the waypoints
        This method assumes that the src and dst states have
        already been moved
        """
        # an edge is only moved if both the dest
        # and the src states are selected
        # in this case all the waypoints are moved as well

        # do nothing, as circle edges will automatically will be moved with
        # the state
        if edge.src == edge.dst:
            return
        
        for wp in edge.waypoints:
            wp.position += delta
            pass
        pass
    
    def dragState(self, state, delta):
        """
        Move the state by the distance delta.
        """
        state.position = state.position + delta

        # any circle edges are moved as well (usability!)
        for edge in state.edges_out:
            if edge.src == edge.dst:
                if len(edge.waypoints) != 0:
                    edge.waypoints[0].position += delta
                    pass
                pass
            pass

        # default waypoint is moved as well
        state.default_waypoint.position = state.default_waypoint.position + delta
        pass

    def dragWaypoint(self, waypoint, delta):
        """
        Move waypoint by distnace delta
        """
        waypoint.position += delta
        pass
    
    def dragSelection(self, delta):
        """
        Move every selected object
        """

        # Edges are treated specially:
        #    If src and dst states are BOTH selected,
        #    then the edge itself is moved (i.e. all the waypoints are moved),
        #    else the label is moved
        
        for obj in self.model.selection:
            if isinstance(obj, StateModel):
                self.dragState(obj, delta)
                pass
            elif isinstance(obj, WaypointModel):
                if not obj.parent.selected:
                    self.dragWaypoint(obj, delta)
                pass
            elif isinstance(obj, EdgeModel):
                if (obj.src in self.model.selection and
                    obj.dst in self.model.selection):
                    
                    self.dragEdge(obj, delta)
                else:
                    self.dragEdgeLabel(obj, delta)
                pass
            pass

        return delta


    def deleteCurrentSelection(self):
        """
        Deletes the currently selected objects
        """
        
        for object in self.model.selection:
            if isinstance(object, StateModel):
                self.model.automaton.removeState(object)
            elif isinstance(object, EdgeModel):
                if not object.dst is None:
                    self.model.automaton.removeEdge(object)
                else:
                    object.selected = False
                    pass
            elif isinstance(object, WaypointModel):
                if isinstance(object.parent, EdgeModel):
                    if object.parent.src != object.parent.dst:
                        object.parent.removeWaypoint(object)
            else:
                # this should not happen
                raise ValueError( "could not delete " + str(object) )
                pass
            
            pass

        self.model.selection = []
        pass

    def setBehaviour(self, beh):
        """
        Set the new behaviour
        """
        self.model.current_behaviour = beh
        # discard event queue
        import gtk.gdk
        while gtk.gdk.events_pending():
            gtk.gdk.event_get()
            pass
        pass

    def addState(self, name, pos):
        """
        Add a new state with name at pos
        """
        default_waypoint_pos = Vector2D(-1.0, 1.0) * \
            self.model.graphic_ctx.radius * 2.0
        return self.model.automaton.createState(name, pos, default_waypoint_pos)

    def addEdge(self, src, dst):
        """
        Add a new edge from state src to dst
        """
        return self.model.automaton.createEdge(src, dst)

    def addWaypoint(self, edge, pos, index = -1):
        """
        Add a new waypoint at pos to edge.
        """
        return edge.addWaypoint(pos, index)
                    
    def queueRedraw(self):
        """
        Invalidate the DrawingArea to force a redraw
        """
        self.view['drawingarea'].queue_draw()
        pass

    def checkReachability(self):
        """
        Check all states for reachability,
        selecting unreachable states
        """
        unreachable = self.model.automaton.findUnreachableStates()
        if len(unreachable) > 0:
            self.clearSelection()
            self.doSelect(unreachable)
            return False
        return True

    def setBehaviourModifierKeys(self, behavior, state):
        """
        Set the modifier_keys attribute of the behaviour from the gdk key state
        """
        keys = []
        if state & gtk.gdk.SHIFT_MASK:
            keys.append("shift")
            pass
        if state & gtk.gdk.CONTROL_MASK:
            keys.append("ctrl")
            pass
        if state & gtk.gdk.MOD1_MASK:
            keys.append("alt")
            pass
        if state & gtk.gdk.LOCK_MASK:
            keys.append("lock")
            pass
        behavior.modifier_keys = keys
        pass

    def setCurrentBehaviourModifierKeys(self, state):
        return self.setBehaviourModifierKeys(self.model.current_behaviour,
                                             state)
    
    # ------------------------------------------------------------ #
    #                            Signals                           #
    # ------------------------------------------------------------ #
    

    def on_button_cancel_clicked(self, button):
        self.model.exit_status = False
        self.view.destroy()
        pass

    def on_button_ok_clicked(self, button):
        # only save the automaton if all states are reachable
        if not self.checkReachability():
            utils.dialogs.open_message_dialog("Unreachable States",
                                              "Some states are not reachable from the initial state")
            return

        self.model.exit_status = True
        self.view.destroy()
        pass

    def on_button_check_completeness_clicked(self, button):
        """
        Checks all selected objects for completeness.
        If nothing is selected, select all states that are not complete and deterministic.
        Otherwise check each of the selected objects:
        For states find all problematic leaving edges and select them,
        for edges find all conflicting edges and select them
        """
        
        # TODO clean this up
        # checks all the selected objects for completeness
        
        # get all selected states and edges
        selected_states = []
        selected_edges = []
        for obj in self.model.selection:
            if isinstance(obj, StateModel):
                selected_states.append(obj)
                pass
            if isinstance(obj, EdgeModel):
                selected_edges.append(obj)
                pass
            pass

        thorough = False
        newselection = []
        if len(selected_edges) > 0:
            # all conflicting edges are marked
            for edge in selected_edges:
                newselection.extend(edge.findConflictingEdges())
                pass
            pass
        elif len(selected_states) > 0:
            # all problematic leaving edges are marked
            for state in selected_states:
                union_ok, edge_list = state.checkCompleteness()
                if len(edge_list) > 0:
                    newselection.extend(edge_list)
                    pass
                pass
            pass
        else:
            # the whole automaton is checked for problems and
            # all problematic states are marked
            thorough = True
            newselection = self.model.automaton.checkCompleteness()
            pass

        self.clearSelection()
        self.doSelect(newselection)
        if len(newselection) == 0 and thorough:
            # we did a thorough check and no problems were detected -> inform the user
            utils.dialogs.open_message_dialog("Completeness", "No Problems detected")
            pass
        
        pass
    
    def on_button_new_state_clicked(self, button):
        self.setBehaviour(BehaviourAddState(self))
        # the rest will be handled by BehaviourAddState        
        pass

    def on_button_new_edge_clicked(self, button):
        self.setBehaviour(BehaviourAddEdge(self))
        pass

    def on_button_delete_clicked(self, button):
        """
        Delete the current selection
        """
        self.setBehaviour(BehaviourIdle(self))
        self.deleteCurrentSelection()
        pass

    def on_button_new_variable_clicked(self, button):
        # create a new variable and edit it
        var = self.model.automaton.addVariable()
        iter = self.model.automaton.variables_model.getVariableIter(var)
        
        assert iter
        self.variables.edit_entry_at(iter)
        pass

    def on_button_edit_variable_clicked(self, button):
        # edit all the selected variables
        self.variables.edit()
        pass

    def on_button_del_variable_clicked(self, button):
        self.variables.deleteSelection()
        
        pass
    
    def on_tbutton_autocomplete_toggled(self, button):
        active = button.get_active()
        self.model.automaton.autocomplete = active
        self.view['button_check_completeness'].set_sensitive(not active)
        pass

    def on_tbutton_align_toggled(self, button):
        if button.get_active():
            self.model.graphic_ctx.setGridsize(3)
        else:
            self.model.graphic_ctx.setGridsize(0)
            pass
        # TODO: the whole GraphicContext gc should be turned into a real model
        # (with notifications)
        self.queueRedraw()
        pass
        
    def on_drawingarea_expose_event(self, widget, event):
        # redraw the automaton
        self.model.needs_redraw = False
        self.view.redrawAutomaton(self.model.automaton, event.area.x,
                                  event.area.y, event.area.width,
                                  event.area.height)
        pass

    def on_drawingarea_scroll_event(self, widget, event):
        # zoom in / out
        if event.direction == gtk.gdk.SCROLL_UP:
            self.model.graphic_ctx.scale = min(self.model.graphic_ctx.scale + 0.05, 100)
        else:
            self.model.graphic_ctx.scale = max(self.model.graphic_ctx.scale - 0.05, 0.1)
            pass
        self.queueRedraw()
        return True
    
    def on_drawingarea_button_press_event(self, widget, event):
        # map the position to automaton coordinates
        self.setCurrentBehaviourModifierKeys(event.state)
        x, y = self.model.graphic_ctx.translatePosition(event.x, event.y)
        pos = Vector2D(x, y)

        # choose the appropriate method
        if event.type == gtk.gdk.BUTTON_PRESS:
            switch = {
                1  : self.model.current_behaviour.clickLeft,
                2  : self.model.current_behaviour.clickMiddle,
                3  : self.model.current_behaviour.clickRight
                }
        elif event.type == gtk.gdk._2BUTTON_PRESS:
            switch = {
                1  : self.model.current_behaviour.clickLeftDouble,
                2  : self.model.current_behaviour.clickMiddleDouble,
                3  : self.model.current_behaviour.clickRightDouble,
                }
        else:
            return True

        # call the selected method
        if switch.has_key(event.button):
            switch[event.button](pos)
            pass
        
        return True

    def on_drawingarea_button_release_event(self, widget, event):
        self.setCurrentBehaviourModifierKeys(event.state)
        self.model.current_behaviour.mouseButtonRelease()
        return True

    def on_mainwindow_key_press_event(self, widget, event):
        self.setCurrentBehaviourModifierKeys(event.state)
        return True

    def on_mainwindow_key_release_event(self, widget, event):
        self.setCurrentBehaviourModifierKeys(event.state)
        return True

    def on_mainwindow_delete_event(self, widget, event):
        # same as cancel
        self.model.exit_status = False
        self.view.destroy()
        return True
    
    def on_drawingarea_motion_notify_event(self, widget, event):
        # mouse move
        if event.is_hint:
            x, y, state = event.window.get_pointer()
        else:
            x = event.x
            y = event.y
            state = event.state
            pass

        x,y = self.model.graphic_ctx.translatePosition(x, y)
        pos = Vector2D(x, y)

        left, middle, right = (False, False, False)
        if state & gtk.gdk.BUTTON1_MASK:
            left = True
            pass
        if state & gtk.gdk.BUTTON2_MASK:
            middle = True
            pass
        if state & gtk.gdk.BUTTON3_MASK:
            right = True
            pass
        
        self.model.current_behaviour.mouseMove(pos, left, middle, right)
        return True

    # ------------------------------------------------------------ #
    #                       Notifications                          #
    # ------------------------------------------------------------ #


    # ---------------------------------------- #
    #   Notifications for observed properties  #
    # ---------------------------------------- #

    def property_needs_redraw_change_notification(self, model, old, new):
        # called when the automaton changed and needs to be drawn
	if new == True and old == False:
            if self.view:
                self.queueRedraw()
                pass
            pass
	pass

    pass # end of class


class Behaviour (object):
    """
    Abstract base class for a behaviour.
    The Behaviour defines how the automaton editor reacts to mouse clicks.
    """
    
    def __init__(self, ctrl):
        self.ctrl = ctrl
        self._modifier_keys = ()
        pass

    def clickLeft(self, pos):
        self.clickStandard(pos)
        pass

    def clickMiddle(self, pos):
        self.clickStandard(pos)
        pass

    def clickRight(self, pos):
        self.clickStandard(pos)
        pass

    def clickLeftDouble(self, pos):
        self.clickStandard(pos)
        pass

    def clickMiddleDouble(self, pos):
        self.clickStandard(pos)
        pass

    def clickRightDouble(self, pos):
        self.clickStandard(pos)
        pass
    
    def clickStandard(self, pos):
        pass

    def mouseMove(self, pos, left, middle, right):
        pass

    def mouseButtonRelease(self):
        pass

    def _setModifierKeys(self, key_list):
        self._modifier_keys = tuple(key_list)
        return
    def _getModifierKeys(self):
        return self._modifier_keys
    modifier_keys = property(_getModifierKeys, _setModifierKeys)

    #TODO add a method for reacting to keyboard input

    # TODO use the methods below for reacting to UI buttons
    #def buttonOKClicked(self):
    #    pass

    #def buttonCancelClicked(self):
    #    pass

    #def buttonNewStateClicked(self):
    #    pass

    #def buttonNewEdgeClicked(self):
    #    pass

    pass

class BehaviourIdle (Behaviour):
    """
    Standard Behaviour when nothing else is to do.
    Standard select/drag and add waypoint (with middle click)
    """
    
    def __init__(self, ctrl):
        Behaviour.__init__(self, ctrl)
        self.drag_last_position = None
        pass

    def clickStandard(self, pos):
        self.drag_last_position = None
        pass

    def selectSingle(self, pos):
        """
        Select the smallest object, in single selection mode
        """
        # select the smallest object
        states, edges, waypoints = self.ctrl.getClickedObjects(pos)

        if not self.ctrl.isAnythingAlreadySelected((states, edges,waypoints)) or len(waypoints) != 0:
            self.ctrl.clearSelection()
            self.ctrl.doSelect([self.ctrl.chooseSmallestObject((states, edges,waypoints))])
            pass
        return

    def selectMultiple(self, pos):
        """
        Add the clicked object to the selection or toggle
        its selection status (used when shift is held)
        """
        # select suitable object (unselected clicked object
        # or smallest selected one)
        clicked_objects = self.ctrl.getClickedObjects(pos)
        

        obj = self.ctrl.chooseSmallestUnselectedObject(clicked_objects)
        if obj is None:
            obj = self.ctrl.chooseSmallestObject(clicked_objects)
            pass
        self.ctrl.toggleSelect([obj])
        return
        
    def clickLeft(self, pos):
        if not "shift" in self.modifier_keys:
            self.selectSingle(pos)
        else:
            self.selectMultiple(pos)
            pass
        
        # if anything is selected, start dragging
        if len(self.ctrl.getSelection()) > 0:
            self.drag_last_position = pos
        else:
            self.drag_last_position = None
            pass
        pass
                                                   

    def clickMiddle(self, pos):
        # add a new waypoint
        states, edges, waypoints = self.ctrl.getClickedObjects(pos)

        if len(edges) > 0:
            segment_index = self.ctrl.view.graphic.findClickedSegment(edges[0], pos)
            wp = self.ctrl.addWaypoint(edges[0], pos, segment_index)
            pass

        self.clickStandard(pos)
        pass

    def clickLeftDouble(self, pos):
        # edit the clicked object
        clicked = self.ctrl.getClickedObjects(pos)
        object_to_edit = self.ctrl.chooseSmallestObject(clicked)
        if object_to_edit:
            self.ctrl.doEdit(object_to_edit)
            pass

        self.clickStandard(pos)
        pass


    def mouseMove(self, pos, left, middle, right):
        # drag selected things
        if middle or right or not left:
            return
        
        if self.drag_last_position == None:
            return
        

        delta = pos - self.drag_last_position
        real_delta = self.ctrl.dragSelection(delta)
        self.drag_last_position = self.drag_last_position + real_delta
        pass

    def mouseButtonRelease(self):
        # stop dragging
        self.drag_last_position = None
        pass
    
    pass

class BehaviourNoEdit (BehaviourIdle):

    """
    Behaviour used to view an automaton without editing capabilities.
    Dragging is disabled.
    """
    
    def __init__(self, ctrl):
        BehaviourIdle.__init__(self, ctrl)
        pass
    
    def clickLeftDouble(self, pos):
        self.clickStandard(pos)
        pass

    def clickMiddle(self, pos):
        self.clickStandard(pos)
        pass

    def mouseMove(self, pos, left, middle, right):
        return Behaviour.mouseMove(self, pos, left, middle, right)

    pass

    

class BehaviourAddState (Behaviour):

    """
    Behaviour that will be active after Add State has been clicked.
    Waits for click and then creates a state at that position
    Changes back to Idle afterwards
    """
    
    def __init__(self, ctrl):
        Behaviour.__init__(self, ctrl)
        pass

    def clickStandard(self, pos):
        self.ctrl.setBehaviour(BehaviourIdle(self.ctrl))
        pass

    def clickLeft(self, pos):
        state = self.ctrl.addState("new", pos)
        self.ctrl.setBehaviour(BehaviourIdle(self.ctrl))
        pass

    

    pass

class BehaviourAddEdge (Behaviour):

    """
    Behaviour to add an edge. Repeated clicks define the source state,
    possible waypoints and the dest state (in this order). Once all information
    has been input, the edge is created. Afterwards change behaviour to Idle
    """
    
    def __init__(self, ctrl):
        Behaviour.__init__(self, ctrl)
        self.src_state = None
        self.dst_state = None
        self.waypoints = []
        
        pass

    def clickStandard(self, pos):
        self.ctrl.setBehaviour(BehaviourIdle(self.ctrl))
        pass

    def createEdge(self):
        if self.src_state == self.dst_state and len(self.waypoints) == 0:
            # circle edge without any waypoints
            self.waypoints.append(self.src_state.default_waypoint.position)
            pass

        # create a new edge
        edge = self.ctrl.addEdge(self.src_state, self.dst_state)

        # add all the defined waypoints
        for wp in self.waypoints:
            edge.addWaypoint(wp)
            pass

        self.ctrl.setBehaviour(BehaviourIdle(self.ctrl))
        pass
    
    def clickLeftOnState(self, state):
        if self.src_state == None:
            self.src_state = state
        else:
            self.dst_state = state
            # input is complete, create the edge
            self.createEdge()
            pass
        pass

    def clickLeftAddWaypoint(self, pos):
        if self.src_state == None:
            # no source state yet, abort
            return self.clickStandard(pos)

        self.waypoints.append(pos)
        pass
            
    def clickLeft(self, pos):

        states, edges, waypoints = self.ctrl.getClickedObjects(pos)

        if len(states) == 0:
            self.clickLeftAddWaypoint(pos)
        else:
            self.clickLeftOnState(states[0])
            pass

        pass
    
    pass


class StateCtrl (Controller):
    
    """
    Controller for the state attribute editor
    """

    def __init__(self, model, parent):
        Controller.__init__(self, model)
        self.parent_ctrl = parent
        return

    def registerView(self, view):
        Controller.registerView(self, view)
        self.setup_view(view)
        return

    def updateModel(self):
        self.model.name = self.view.getName()
        self.model.accepting = self.view.getAccepting()
        self.model.initial = self.view.getInitial()
        pass

    def updateView(self):
        self.view.setName(self.model.name)
        self.view.setAccepting(self.model.accepting)
        self.view.setInitial(self.model.initial)
        pass
    
    def setup_view(self, view):
        self.updateView()
        return

    def on_button_ok1_clicked(self, button):
        if self.parent_ctrl.commitEntry(self.model):
            self.updateModel()
            self.view.destroy()
            pass
        return True

    def on_button_cancel1_clicked(self, button):
        self.parent_ctrl.rollupEntry(self.model)
        self.view.destroy()
        return True

    # ------------------------------------------------------------ #
    #                       Notifications                          #
    # ------------------------------------------------------------ #


    # ---------------------------------------- #
    #   Notifications for observed properties  #
    # ---------------------------------------- #


    pass # end of class

class AutomatonVariableEntryCtrl (Controller):
    
    def __init__(self, model, automaton, parent_ctrl):
        Controller.__init__(self, model)
        self.cond_ctrl = TransitionConditionCtrl(model.variable, automaton, self)
        self.parent_ctrl = parent_ctrl
        pass

    def registerView(self, view):
        Controller.registerView(self, view)
        pass

    def commitEntry(self, model):
        return self.parent_ctrl.commitEntry(self.model)

    def rollupEntry(self, model):
        return self.parent_ctrl.rollupEntry(self.model)

    def update_model(self):
        self.cond_ctrl.update_model()
        pass
    
    pass

    

class TransitionConditionCtrl (Controller):

    # TODO: observe the variables model to be notified when
    # variables are deleted/added to react properly
    
    def __init__(self, model, automaton, parent_ctrl = None):
        Controller.__init__(self, model)
        self.parent_ctrl = parent_ctrl
        self.automaton = automaton

        # decide what can be changed
        self.condition_readonly = False
        self.name_readonly = False
        if isinstance(model, TransitionVariableModel):
            self.condition_readonly = True
            pass
        elif isinstance(model, TransitionConditionModel):
            self.name_readonly = True
            pass
        pass

    def registerView(self, view):
        Controller.registerView(self, view)
        self.setup_view(view)
        return

    def setup_view(self, view):
        self.update_view()
        return

    def makeMintermString(self):
        return self.model.getMintermString(self.automaton.variables)

    # UNUSED ATM
    # TODO add list of variables to view and allow to jump to some position
    def moveCursorToVariable(self, index):
        """
        Move the cursor to the variable with the specified
        index
        """
        buffer = self.view['text_minterm'].get_buffer()
        insert_mark = buffer.get_insert()
        insert_iter = buffer.get_iter_at_mark(insert_mark)
        line = insert_iter.get_line()
        new_iter = buffer.get_iter_at_line_offset(line, index)

        buffer.place_cursor(new_iter)
        pass
            
    def rollup(self):
        if self.parent_ctrl:
            self.parent_ctrl.rollupEntry(self.model)
            pass
        self.view.destroy()
        pass

    def update_view(self):
        if self.view is None:
            return
        
        name = self.model.name
        if name == None:
            name = ""
        self.view.set_name(name)

        if self.name_readonly:
            self.view.set_name_sensitive(False)
            pass

        buffer = self.view['text_minterm'].get_buffer()
        buffer.set_text(self.makeMintermString())
        if self.condition_readonly:
            self.view['text_minterm'].set_sensitive(False)
            pass
        pass
    
    def update_model(self):
        if not self.condition_readonly:
            buffer = self.view['text_minterm'].get_buffer()
            text = buffer.get_text(buffer.get_start_iter(),
                                   buffer.get_end_iter())
            
            self.model.setMintermString(text, self.automaton.variables)
            pass

        if not self.name_readonly:
            name = self.view.get_name()
            #name = self.view['entry_name'].get_text()
            if name == "":
                name = None
                pass
            self.model.name = name
            pass
        pass
    

    def commit(self):
        if self.parent_ctrl:
            if self.parent_ctrl.commitEntry(self.model):
                self.update_model()
                self.view.destroy()
                pass
            pass
        pass


    def on_button_cancel_clicked(self, button):
        self.rollup()
        pass

    def on_button_ok_clicked(self, button):
        self.commit()
        pass

    pass

class AutomatonVariablesCtrl (EntriesCtrl):

    def __init__(self, model, automaton, parent_ctrl):
        EntriesCtrl.__init__(self, model, parent_ctrl)
        self.automaton = automaton
        return

    def edit_entry_at(self, iter):
        m = self.model.get_value(iter, 0)
        if self.pending_dialogs.has_key(m):
            c,v,e = self.pending_dialogs[m]
            v.get_top_widget().present()
        else:
            # AutomatonVariableEntryCtrl is a proxy class for TransitionConditionCtrl
            c = AutomatonVariableEntryCtrl(m, self.automaton, self)
            v = AutomatonVariableEntryView(c)
            self.pending_dialogs[m] = (c,v,False) # 3rd arg is "editing mode"
            pass
        return

    def create_contextual_menu(self):
        # copied from controllers/entries.py
        
        menu = EntriesCtrl.create_contextual_menu(self)

        item = gtk.SeparatorMenuItem()
        item.show()
        menu.insert(item, 0)

        item = gtk.MenuItem("Create")
        item.connect("activate", self.parent_ctrl.on_button_new_variable_clicked)
        item.show()
        menu.insert(item, 0)

        is_selected = len(self.get_selected_models()) > 0

        item = gtk.MenuItem("Edit")
        item.connect("activate", self.parent_ctrl.on_button_edit_variable_clicked)
        item.set_sensitive(is_selected)
        item.show()
        menu.insert(item, 1)

        item = gtk.MenuItem("Delete")
        item.connect("activate", self.parent_ctrl.on_button_del_variable_clicked)        
        item.set_sensitive(is_selected)
        item.show()
        menu.insert(item, 2)

        return menu

    def deleteSelection(self):
        for iter in self.get_selected_models():
            m = self.model.get_value(iter, 0)
            if self.pending_dialogs.has_key(m):
                self.rollupEntry(m)
                pass
            self.model.remove(iter)
            pass
        self.model.changed = True
        pass
            
    
    def commitEntry(self, model):
        self.commit_entry(model)
        # return False because EntriesCtrl.commit_entry has already done all the work
        # (i.e. destroy view, update model)
        return False

    def rollupEntry(self, model):
        assert self.pending_dialogs.has_key(model)
        
        del self.pending_dialogs[model]
        return
    
    pass




#---------------------------------------------------------------------
class MultiAutomatonEditorCtrl (Controller):
    def __init__(self, model, editor_controllers):
        Controller.__init__(self, model)
        self.automata_list = AutomataListCtrl(model.automata_list, self)
        self.editors = editor_controllers
       
        return

    def registerView(self, view):
        Controller.registerView(self, view)
        view.create_automata_view(self.automata_list)
        view.get_top_widget().connect('delete_event', self.hide)
        view['multi_automaton_editor'].set_title(self.model.title)
        return

    def element_selected(self, name):
        self.view.show_editor(name)

    def hide(self, dialog=None, event=None) :
        self.view.hide()
        return True

    def show(self):
        self.view.show()

    def destroy(self):
        self.view.destroy()

    def property_title_change_notification(self, model, old, new):
        if model == self.model:
            self.view['multi_automaton_editor'].set_title(new)
        return

class AutomataListCtrl (EntriesCtrl):
    def __init__(self, model, parent_ctrl):
        EntriesCtrl.__init__(self, model, parent_ctrl)
        return

    def on_treeview_button_press_event(self, treeview, event):
        if event.button == 1:
            pthinfo = treeview.get_path_at_pos(int(event.x), int(event.y))
            if pthinfo is None: return False
            elem = self.model.get_value(self.model.get_iter(pthinfo[0]), 0)
            self.parent_ctrl.element_selected(elem.name)
        return False
    pass
