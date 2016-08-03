##  ===========================================================================
##  Author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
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

"""
Contains the controllers for the game.
"""

from models.game import BddToListOfDictTranslator, Helper
from models.game import DesignIntentModel, GameLogModel, TraceToVCDTranslator
from gtkmvc.controller import Controller
from controllers.trace import TraceCtrlGame
from controllers.automaton_editor import AutomatonEditorCtrl
from controllers.automaton_editor import MultiAutomatonEditorCtrl
from views.automaton_editor import AutomatonEditorView
from views.automaton_editor import MultiAutomatonEditorView
from models.automaton_editor import AutomatonEditorModel, EdgeModel
from models.automaton_editor import MultiAutomatonEditorModel
import utils.dialogs

import gtk
import os

class GameCtrl (Controller):
    """
    The controller behind the GameView.

    This class represents the controller behind the GameView. It has
    several subcontroller that handle signals from the View. L{TraceCtrlGame}
    handles all signals from the traces. A L{MultiAutomatonEditorCtrl} handles
    the automaton-subview. A L{GameLogCtrl} handles the log-subview. The
    buttons are handled directly in this class. There are also more Models
    behind this controller. There is the L{GameModel} managing the
    traces. The L{GameModel} implements the game-logic. It is accessed via
    its own controller L{GameLogicCtrl}. The L{DesignIntentModel} implements the
    logic for the specification of design intents from traces. It is accessed
    via its own controller L{DesignIntentCtrl} as well.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, model):
        """
        Constructor.

        @param model: The model behind this controller.
        @type model: L{GameModel}
        """
        Controller.__init__(self, model)

        #: The controller for the input trace.
        #: @type: L{TraceCtrlGame}
        self.in_trace_ctrl = TraceCtrlGame(model.in_trace, "Inputs", self)

        #: The controller for the output trace.
        #: @type: L{TraceCtrlGame}
        self.out_trace_ctrl = TraceCtrlGame(model.out_trace, "Outputs", self)

        #: The controller for the game logic.
        #: @type: L{GameLogicCtrl}
        self.game_logic_ctrl = GameLogicCtrl(model.game_logic, self)

        #: The controller for the specification of design intents.
        #: @type: L{DesignIntentCtrl}
        self.design_intent_ctrl = None

        #: The controller for the multi-automaton-editor.
        #: @type: L{MultiAutomatonEditorCtrl}
        self.multi_atm_editor_ctrl = None

        #: The controller for the game log.
        #: @type: L{GameLogCtrl}
        self.log_ctrl = GameLogCtrl(model.log)

        #: An rgb-color for marked edges and states in the automaton editor.
        #: @type: (float, float, float)
        self.color_marked = (0.8, 0.8, 0.0)

    def registerView(self, view):
        """
        Registers the view in the controller.

        All buttons are made insensitive except for the 'Start' button.

        @param view: The view corresponding to this controller.
        @type: L{GameView}
        """
        Controller.registerView(self, view)
        self._toggle_buttons_sensitive(False)
        view['rb_game_mode'].set_sensitive(False)
        view['rb_design_intent_mode'].set_sensitive(False)

    def start_up_finished(self, inputs_editable, outputs_editable):
        """
        Indicates that the game logic is ready.

        This method is called when the startup of the game logic is finished.
        This startup procedure runs in an own thread as expensive tasks have
        to be performed. A multi-automaton-editor is created if there are
        requirements with automata. The buttons are enabled and the
        multi-automaton-editor is shown.

        @param inputs_editable: True if the inputs are editable, False
               otherwise.
        @type inputs_editable: bool
        @param outputs_editable: True if the outputs are editable, False
               otherwise.
        @type outputs_editable: bool
        """

        self._init_automata()
        self.in_trace_ctrl.set_current_state_editable(inputs_editable)
        self.out_trace_ctrl.set_current_state_editable(outputs_editable)
        self._toggle_buttons_sensitive(True)
        if self.multi_atm_editor_ctrl:
            self.show_step_in_automata(0)
            self.add_log_msg(Helper.ATM_MSG, GameLogModel.TAG_HLP)
            self.multi_atm_editor_ctrl.show()
        if inputs_editable:
            # If we play the normal game and not the countergame, we enable
            # the buttons for enabling the 'design intent mode'.
            self.view['rb_game_mode'].set_sensitive(True)
            self.view['rb_design_intent_mode'].set_sensitive(True)

    def start_up_failed(self):
        """
        Indicates that the startup process failed whatever the reason.
        """

        self.log_ctrl.clear()
        self.log_ctrl.hide()
        # restore initial state of the buttons:
        self._toggle_buttons_sensitive(False)
        self.view['button_start'].set_sensitive(True)
        self._toggle_check_boxes_sensitive(True)

    def set_signal_value_to(self, step, signal_name, value):
        """
        Sets the value of a certain signal in a certain time step.

        This method is called, when the user changed the value of a signal
        in the trace.

        @param step: The time step in which the signal value should be changed
               (counting starts with 0).
        @type step: int
        @param signal_name: The name of the signal to change.
        @type signal_name: string
        @param value: The new value of the signal (0, 1, or None, None means
               'don't care'.
        @type value: int
        """

        if self.design_intent_ctrl:
            # If we are specifying a design intent, we forward the request
            # to the design intent controller:
            self.design_intent_ctrl.set_value_to(step, signal_name, value)
        else:
            # If we are playing the game, we forward the request
            # to the controller of the game logic:
            self.game_logic_ctrl.set_user_value_to(signal_name, value)

    def set_all_values_to(self, signal_name, value):
        """
        Sets the value of a signal in all time steps.

        This is only possible when specifying a design intent, so we forward
        the call to the design intent controller.

        @param signal_name: The name of the signal to change.
        @type signal_name: string
        @param value: The new value of the signal in all time steps (0, 1, or
               None, None means 'don't care'.
        @type value: int
        """

        self.design_intent_ctrl.set_all_values_to(signal_name, value)

    def play_description_changed(self, state, stripes):
        """
        Notifies that the state of the play changed.

        We update the traces and the multi-automaton-editor to the new signal
        values.

        @param state: The current state of the play as list of dictionaries.
               Each dictionary in the list has to be seen as a minterm.
               Each dictionary maps signals names to their values. Signals that
               do not occur in the dictionary are 'don't care'.
        @type state: list<dict<string, int>>
        @param stripes: The trace stripes for the input trace and the output
               trace.
        @type stripes: L{StripeContainer}
        """

        # update the traces:
        self.model.set_trace_content(stripes)

        # update the multi-automaton-editor:
        if stripes:
            step = stripes.current_time_step
            self._show_in_automata(step, state)

    def show_step_in_automata(self, step):
        """
        Displays a certain time step in the multi-automaton-editor.

        @param step: The step to display (counting starts with 0).
        @type step: int
        """
        state = self.game_logic_ctrl.get_state_as_list_of_dicts(step)
        self._show_in_automata(step, state)


    def put_into_loop(self, step):
        """
        Puts a certain time step into the infinite loop.

        @param step: The time step to put into the loop (counting starts
                     with 0).
        @type step: int
        """

        if self.design_intent_ctrl:
            # If we are specifying a design intent, we forward the request
            # to the design intent controller:
            self.design_intent_ctrl.put_into_loop(step)
        else:
            # If we are playing the game, we forward the request
            # to the controller of the game logic:
            self.game_logic_ctrl.put_into_loop(step)

    def remove_from_loop(self, step):
        """
        Removes a certain time step from the infinite loop.

        @param step: The time step to remove from the loop (counting starts
                     with 0).
        @type step: int
        """

        if self.design_intent_ctrl:
            # If we are specifying a design intent, we forward the request
            # to the design intent controller:
            self.design_intent_ctrl.remove_from_loop(step)
        else:
            # If we are playing the game, we forward the request
            # to the controller of the game logic:
            self.game_logic_ctrl.remove_from_loop(step)


    def insert_time_step_before(self, step):
        """
        Inserts a new time step before the specified step.

        This is only possible when specifying a design intent, so we forward
        the call to the design intent controller.

        @param step: The time step before which the new time step should be
               inserted (counting starts with 0).
        @type step: int
        """

        self.design_intent_ctrl.insert_time_step_before(step)

    def remove_time_step(self, step):
        """
        Removes a certain time step.

        This is only possible when specifying a design intent, so we forward
        the call to the design intent controller.

        @param step: The time step to remove (counting starts with 0).
        @type step: int
        """

        self.design_intent_ctrl.remove_time_step(step)

    def add_log_msg(self, msg, tag):
        """
        Adds a log message to the game log.

        @param msg: An arbitrary log message.
        @type msg: string
        @param tag: Some tag containing the type of the message. Currently the
                    tags TAG_RES, TAG_OP, and TAG_HLP are known.
        @type tag: string
        """

        self.model.log.add_log_msg(msg, tag)

    def show_error(self, msg):
        """
        Displays an error message in a popup window.

        @param msg: The error message to display.
        @type msg: string
        """

        self.view.show_message_popup(gtk.MESSAGE_ERROR, msg)



    def _init_automata(self):
        """
        Creates a multi-automaton-editor if there are automata.

        This method iterates over all requirements. If a requirement has
        an automaton, it is added to the multiautomaton editor.
        """

        # A dictionary mapping requirement names to AutomatonEditorModels.
        # @type: dict<string, AutomatonEditorModel>
        editor_models = {}
        # A dictionary mapping requirement names to AutomatonEditorCtrls.
        # @type: dict<string, AutomatonEditorCtrl>
        editor_controllers = {}
        # A dictionary mapping requirement names to AutomatonEditorViews.
        # @type: dict<string, AutomatonEditorView>
        editor_views = {}

        iter = self.model.requirements.get_iter_first()
        while iter:
            req = self.model.requirements.get_value(iter, 0)
            enabled = self.model.requirements.get_value(iter, 1)
            if req.automaton and enabled:

                # for each enabled requirement with an automaton, we create
                # an AutomatonEditor:
                model = AutomatonEditorModel(req.automaton)
                ctrl = AutomatonEditorCtrl(model)
                view = AutomatonEditorView(ctrl, True)

                #begin workaround
                # The state prefix of the automaton is sometimes not correct:
                req.automaton.state_prefix = req.automaton_state_prefix
                #end workaround

                # we register as observer in order get a notification if
                # something is selected in an automaton:
                model.registerObserver(self)

                # we disable editing:
                ctrl.enableEditing(False)
                view['hbuttonbox1'].hide()
                view['vbox_variables'].hide()

                # and store the AutomatonEditor parts:
                editor_models[req.name] = model
                editor_controllers[req.name] = ctrl
                editor_views[req.name] = view

            iter = self.model.requirements.iter_next(iter)


        if len(editor_models.keys()) <= 0:
            # if we have not found any automata, we do not create a
            # multi-automaton-editor:
            return

        # creating the MultiAutomatonEditor:
        multi_model = MultiAutomatonEditorModel(editor_models)
        multi_ctrl = MultiAutomatonEditorCtrl(multi_model, editor_controllers)
        multi_view = MultiAutomatonEditorView(multi_ctrl, editor_views)
        self.multi_atm_editor_ctrl = multi_ctrl
        self.multi_atm_editor_ctrl.hide()
        self.in_trace_ctrl.enable_display_step_in_automata(True)
        self.out_trace_ctrl.enable_display_step_in_automata(True)

    def _destroy_multi_automaton_editor(self):
        """
        Destroys the MultiAutomatonEditor if one exists.
        """

        if self.multi_atm_editor_ctrl:
            editor_models = self.multi_atm_editor_ctrl.model.automaton_editors
            for model in editor_models.values():
                model.unregisterObserver(self)
                model.automaton.unregisterObserver(model)
            self.multi_atm_editor_ctrl.destroy()
            self.multi_atm_editor_ctrl = None
        self.in_trace_ctrl.enable_display_step_in_automata(False)
        self.out_trace_ctrl.enable_display_step_in_automata(False)

    def _show_in_automata(self, step, state):
        """
        Displays a certain state in the multi-automaton-editor.

        @param step: The step to display (counting starts with 0).
        @type step: int
        @param state: The state to be shown as list of dictionaries.
               Each dictionary in the list has to be seen as a minterm.
               Each dictionary maps signals names to their values. Signals that
               do not occur in the dictionary are 'don't care'.
        @type state: list<dict<string, int>>
        """
        if not self.multi_atm_editor_ctrl:
            return
        self.multi_atm_editor_ctrl.model.title = "Automata: Step %d" % (step+1)
        editors = self.multi_atm_editor_ctrl.model.automaton_editors.values()
        for editor in editors:
            editor.automaton.unmarkAll()
            editor.automaton.markStatesAndEdges(state, self.color_marked)

    def _switch_to_design_intent_mode(self):
        """
        Switches from playing the game to specifying a design intent.

        This method takes the play history of the game logic and creates a
        L{DesignIntentModel} with this history. The game logic is cleared.
        The L{DesignIntentModel} implements the logic for specifying design
        intents using traces.
        """

        # disable buttons that are not needed when specifying a design intent:
        self.view['rb_game_mode'].set_sensitive(False)
        self.view['rb_design_intent_mode'].set_sensitive(False)
        self.view['button_next_step'].set_sensitive(False)
        self.view['button_clear'].set_sensitive(False)
        self.view['button_previous_step'].set_sensitive(False)

        msg = "Shutting down the play engine ..."
        self.add_log_msg(msg, GameLogModel.TAG_OP)        

        # we also do not need the multi-automaton-editor:
        self._destroy_multi_automaton_editor()

        # creating the DesignIntentModel from the play history:
        history = self.game_logic_ctrl.model.play_engine.play_history
        self.game_logic_ctrl.clear()
        inputs = [v.name for v in history.utils.input_vars]
        outputs = [v.name for v in history.utils.relevant_out_vars]
        model = DesignIntentModel(history, self.model.automata, inputs, outputs)
        self.design_intent_ctrl = DesignIntentCtrl(model, self)

        # finally, we tell the trace controller, that every step can be
        # edited:
        self.in_trace_ctrl.set_everything_editable(True)
        self.out_trace_ctrl.set_everything_editable(True)

        msg = "Switching to desired behavior specification ..."
        self.add_log_msg(msg, GameLogModel.TAG_OP)
        self.add_log_msg(Helper.DI_MSG, GameLogModel.TAG_HLP)

    def _toggle_buttons_sensitive(self, sensitive):
        """
        Changes sensitivity of all buttons except for the Start-button.

        @param sensitive: True if the buttons should be sensitive, False if
               they should be insensitive.
        @type sensitive: bool
        """
        self.view['button_stop'].set_sensitive(sensitive)
        self.view['button_next_step'].set_sensitive(sensitive)
        self.view['button_clear'].set_sensitive(sensitive)
        self.view['button_previous_step'].set_sensitive(sensitive)
        self.view['button_done'].set_sensitive(sensitive)
        self.view['button_show_sub'].set_sensitive(sensitive)
        self.view['button_hide_sub'].set_sensitive(sensitive)
        self.view['button_export'].set_sensitive(sensitive)

    def _toggle_check_boxes_sensitive(self, sensitive):
        """
        Changes sensitivity of all check boxes.

        @param sensitive: True if the check boxes should be sensitive, False if
               they should be insensitive.
        @type sensitive: bool
        """
        self.view['cb_sat_check'].set_sensitive(sensitive)
        self.view['cb_minimize'].set_sensitive(sensitive)
        self.view['cb_compute_graph'].set_sensitive(sensitive)

    def _update_trace_views(self):
        """
        Triggers a redraw in the trace view.
        """

        self.in_trace_ctrl.update_view()
        self.out_trace_ctrl.update_view()

    # ------------------------------------------------------------ #
    #                            Signals                           #
    # ------------------------------------------------------------ #    

    def on_button_start_clicked(self, button):
        """
        Starts the game logic.

        This method is called whenever the start button is clicked. It
        disables all buttons. Finally the game logic is started. The
        startup procedure of the game logic is executed in an own thread.
        Hence, the game logic is not ready when this method finishes. We
        have to wait until start_up_finished() was called.

        @param button: The clicked start-button.
        @type button: gtk.Button
        """

        self.view['button_start'].set_sensitive(False)
        self._toggle_check_boxes_sensitive(False)
        self.log_ctrl.show()
        self.game_logic_ctrl.start()

    def on_button_stop_clicked(self, button):
        """
        Clears all models.

        This method is called whenever the stop-button is clicked. It
        disables all buttons. It clears all models and sets the buttons into
        the initial state (all buttons disabled except for Start, all
        checkboxes enabled).

        @param button: The clicked stop-button.
        @type button: gtk.Button
        """

        # ask user if she is sure:
        ask = "Do you really want to stop?"
        details = "All game content will be lost!"
        ok = utils.dialogs.open_confirm_action_dialog("Stop", ask, details)
        if not ok:
            return

        # clear all models:
        self.game_logic_ctrl.clear()
        if self.design_intent_ctrl:
            self.design_intent_ctrl.clear()
            self.design_intent_ctrl = None
        self.view['rb_game_mode'].set_active(True)
        self._destroy_multi_automaton_editor()
        self.log_ctrl.clear()
        self.log_ctrl.hide()

        # restore initial state of the buttons:
        self._toggle_buttons_sensitive(False)
        self.view['button_start'].set_sensitive(True)
        self._toggle_check_boxes_sensitive(True)


    def on_button_next_step_clicked(self, button):
        """
        Starts a new time step in the play.

        This method is called whenever the button for starting a new time
        step is clicked. We forward the request to the game logic.

        @param button: The clicked next_step-button.
        @type button: gtk.Button
        """

        self.game_logic_ctrl.start_next_time_step()

    def on_button_clear_clicked(self, button):
        """
        Clears the current user selection in the play.

        This method is called whenever the button for clearing the current
        user selection is clicked. We forward the request to the game logic.

        @param button: The clicked clear-button.
        @type button: gtk.Button
        """

        self.game_logic_ctrl.clear_current_user_selection()

    def on_button_previous_step_clicked(self, button):
        """
        Goes one step back in the play.

        This method is called whenever the button for the previous time 
        step is clicked. We forward the request to the game logic.

        @param button: The clicked previous_step-button.
        @type button: gtk.Button
        """

        self.game_logic_ctrl.previous_time_step()


    def on_button_done_clicked(self, button):
        """
        Finishes the play or the design intent.

        This method is called whenever the done-button is clicked. We forward
        the request to the game logic or to the design intent controller,
        dependend on the current mode.

        @param button: The clicked done-button.
        @type button: gtk.Button
        """

        if self.design_intent_ctrl:
            # If we are specifying a design intent, we forward the request
            # to the design intent controller:
            self.design_intent_ctrl.done()
        else:
            # If we are playing the game, we forward the request
            # to the controller of the game logic:
            self.game_logic_ctrl.done()

    def on_button_show_sub_clicked(self, button):
        """
        Shows all subviews (the log window and the multi-automaton-editor).

        This method is called whenever the show_sub-button is clicked. We
        show the log window and the multi-automaton-editor.

        @param button: The clicked show_sub-button.
        @type button: gtk.Button
        """

        if self.multi_atm_editor_ctrl:
            self.multi_atm_editor_ctrl.show()
        self.log_ctrl.show()

    def on_button_hide_sub_clicked(self, button):
        """
        Hides all subviews (the log window and the multi-automaton-editor).

        This method is called whenever the hide_sub-button is clicked. We
        hide the log window and the multi-automaton-editor.

        @param button: The clicked hide_sub-button.
        @type button: gtk.Button
        """

        if self.multi_atm_editor_ctrl:
            self.multi_atm_editor_ctrl.hide()
        self.log_ctrl.hide()


    def on_button_export_clicked(self, button):
        """
        Exports the traces of the game.

        This method is called whenever the export-button is clicked. We pop
        up a window to select a file name and a format. If the file format
        is 'png' or 'jpeg', we take a snapshot of the traces and write it
        into a specified file. If the format is 'vcd, we translate the
        traces into 'Value Change Dump' format.

        @param button: The clicked export-button.
        @type button: gtk.Button
        """

        filename = utils.dialogs.export_game_trace_dialog()
        if filename == None:
            return

        name, ext = os.path.splitext(filename)
        format = "vcd"
        if ext.lower() == ".png":
            format = "png"
        elif ext.lower() == ".jpg" or ext.lower() == ".jpeg":
            format = "jpeg"

        if format == "vcd":
            t = TraceToVCDTranslator([self.model.in_trace,self.model.out_trace])
            t.to_file(filename)
            msg = "Exported the traces in VCD format to %s." % filename
            self.add_log_msg(msg, GameLogModel.TAG_OP)
            self.add_log_msg(Helper.VCD_MSG, GameLogModel.TAG_HLP)
            return

        snapshot_pixbuf = self.view.snapshot_traces()
        snapshot_pixbuf.save(filename, format)

        msg = "Exported the traces in %s-format to %s." % (format, filename)
        self.add_log_msg(msg, GameLogModel.TAG_OP)

    def on_cb_sat_check_toggled(self, cb):
        """
        Enables or disables the SAT-check.

        This method is called whenever the checkbox for enabling or disabling
        the SAT check is toggled. We remember the state of the checkbox in the
        game logic.

        @param cb: The checkbox for enabling or disabling the SAT check.
        @type cb: gtk.CheckButton
        """

        self.game_logic_ctrl.enable_sat_check(cb.get_active())

    def on_cb_compute_graph_toggled(self, cb):
        """
        Enables or disables the graph computation.

        This method is called whenever the checkbox for enabling or disabling
        the graph computation is toggled. We remember the state of the checkbox
        in the game logic.

        @param cb: The checkbox for enabling or disabling the graph computation.
        @type cb: gtk.CheckButton
        """

        self.game_logic_ctrl.enable_graph_computation(cb.get_active())


    def on_cb_minimize_toggled(self, cb):
        """
        Enables or disables the minimization.

        This method is called whenever the checkbox for enabling or disabling
        the minimization is toggled. We remember the state of the checkbox
        in the game logic.

        @param cb: The checkbox for enabling or disabling the minimization.
        @type cb: gtk.CheckButton
        """

        self.game_logic_ctrl.enable_minimization(cb.get_active())



    def on_rb_design_intent_mode_toggled(self, rb):
        """
        Enables the specify-design-intent mode.

        This method is called whenever the radio button for enabling the
        specify-design-mode is toggled.

        @param rb: The radio button for enabling the specify-design-intent
               mode.
        @type rb: gtk.RadioButton
        """

        if rb.get_active():
            self._switch_to_design_intent_mode()

    def on_rb_game_mode_toggled(self, rb):
        """
        Disables the game mode.

        This method is called whenever the radio button for enabling the
        game mode is toggled. Nothing has to be done here, since the button
        rb_design_intent_mode is toggled as well. We react on toggling
        rb_design_intent_mode.

        @param rb: The radio button for enabling the game mode.
        @type rb: gtk.RadioButton
        """

        # Nothing to be done here:
        pass

    # -------------------------------------------------------------------- #
    # Observable properties                                                #
    # -------------------------------------------------------------------- #
    def property_changed_change_notification(self, model, old, new):
        """
        Updates the trace views.

        This method is called whenever the content of the traces changes. The
        views are updated.

        @param model: The model that changed.
        @type model: L{GameModel}
        @param old: The old value of the property 'changed'.
        @type old: bool
        @param new: The new value of the property 'changed'.
        @type new: bool
        """

        if model == self.model:
            self._update_trace_views()

    def property_selection_change_notification(self, model, old, new):
        """
        Evaluates a selection in an automaton editor.

        This method is called when someone selects something in an observed
        automaton editor. The selection is forwarded to the game logic.

        @param model: The model that changed.
        @type model: L{AutomatonEditorModel}
        @param old: The old value of the property 'selection'.
        @type old: list<L{Selectable}>
        @param new: The new value of the property 'selection'.
        @type new: list<L{Selectable}>
        """

        for item in new:
            # we only react to selected edges of automata:
            if isinstance(item, EdgeModel):
                # we translate the condition of the edge into a list of
                # dictionaries and notify the selection to the game logic:
                trans = BddToListOfDictTranslator(item.automaton.variables)
                list_of_dicts = trans.bdd_to_list_of_dicts(item.condition.bdd)
                self.game_logic_ctrl.add_user_selection(list_of_dicts)


class GameLogicCtrl (Controller):
    """
    The controller for accessing the GameLogicModel.

    This class represents a controller for accessing the GameLogicModel. The
    GameCtrl does not directly access the GameLogicModel for better modularity,
    reusability, and interchangability. There is no view associated with this
    controller.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, model, parent_ctrl):
        """
        Constructor.

        @param model: The model behind the controller.
        @type model: L{GameLogicModel}
        @param parent_ctrl: The main controller of the game.
        @type parent_ctrl: L{GameCtrl}
        """

        Controller.__init__(self, model)

        #: The main controller of the game.
        #: @type: L{GameCtrl}
        self.parent_ctrl = parent_ctrl

    def start(self):
        """
        Starts a play on the current requirements of the project.

        This method starts a play. The current requirements and signals of the
        project are used as input for Marduk. Marduk checks for realizability
        and computs a strategy or a counterstrategy. The strategy (or the
        counterstrategy) is then used by the PlayEngine in the game. For
        unrealizable specifications, the following additional tasks are
        performed if enabled:
         - A check for satisfiability.
         - Computation of an unrealizable core.
         - Computation of a graph that summarizes all possible plays.
        All tasks that need a lot of computational power are performed in
        own threads. Hence the thread handling the user interface is not
        blocked. Log messages are only written by the user interface thread.

        @note: The startup process is not finished when this method returns
               as the startup process runs in own threads. The startup process
               is finished when the observable property 'ready' is set.
        """

        self.model.start()
        

    def clear(self):
        """
        Clears the GameLogicModel.

        This method clears the GameLogicModel. The current play engine and the
        current instance of Marduk are destroyed.
        """

        self.model.clear()

    def start_next_time_step(self):
        """
        Starts a new time step.

        This method tells the play entine to start a new time step.
        """

        self.model.start_next_time_step()

    def clear_current_user_selection(self):
        """
        Clears the current user selection.

        This method tells the play entine to clear the current user selection.
        """
        self.model.clear_current_user_selection()
        

    def previous_time_step(self):
        """
        Goes one time step back.

        This method tells the play entine to go one time step back. The
        current time step is discarded.
        """

        self.model.previous_time_step()

    def set_user_value_to(self, name, value):
        """
        Sets a signal to a certain value.

        This method tells the play entine to set a certain signal to a certain
        value in the current time step.

        @param name: The name of the signal.
        @type name: string
        @param value: The value of the signal (1, 0, or None, None stands for
               'don't care').
        @type value: int
        """

        self.model.set_user_value_to(name, value)

    def add_user_selection(self, list_of_dicts):
        """
        Adds some user selection to the current user selection.

        This method adds some user selection (some restrictions to signal
        values) to the current user selection in the play engine. The
        restrictions to signal values are passed as a list of dictionaries.
        Each dictionary in the list has to be seen as a minterm. Each
        dictionary maps signals names to their values. Signals that do not
        occur in the dictionary are 'don't care'.

        @param list_of_dicts: Some restrictions on signal values to be added to
               the current user selection in the play engine.
        @type list_of_dicts: list<dict<string, int>>
        """

        self.model.add_user_selection(list_of_dicts)

    def put_into_loop(self, step):
        """
        Puts a certain time step into the loop.

        This method tells the play entine to put a certain time step into the
        loop.

        @param step: The step which should be put into the loop (counting
               starts with 0).
        @type step: int
        """

        self.model.put_into_loop(step)

    def remove_from_loop(self, step):
        """
        Removes a certain time step from the loop.

        This method tells the play entine to remove a certain time step from
        the loop.

        @param step: The step which should be removed from the loop (counting
               starts with 0).
        @type step: int
        """

        self.model.remove_from_loop(step)

    def done(self):
        """
        Finishes the play.

        This method tells the play entine to finish the play. The play is
        analyzed in order to find out the winner.
        """

        self.model.done()

    def enable_sat_check(self, enable):
        """
        Enables or disables the SAT-check.

        @param enable: True if the SAT-check should be enabled and False if it
               should be disabled.
        @type enable: bool
        """

        self.model.do_sat_check = enable

    def enable_graph_computation(self, enable):
        """
        Enables or disables the graph computation.

        @param enable: True if the graph computation should be enabled and
               False if it should be disabled.
        @type enable: bool
        """

        self.model.do_graph_computation = enable

    def enable_minimization(self, enable):
        """
        Enables or disables the minimization.

        @param enable: True if the graph minimization should be enabled and
               False if it should be disabled.
        @type enable: bool
        """

        self.model.do_minimization = enable

    def get_state_as_list_of_dicts(self, step):
        """
        Returns the values in some step as list of dictionaries.

        This method returns a list of dictionaries containing the signal
        values in a certain step. Each dictionary in the list has to be seen
        as a minterm. Each dictionary maps signals names to their values.
        Signals that do not occur in the dictionary are 'don't care'.

        @param step: The step for which we want the signal values (counting
               starts with 0)
        @type step: int
        @return: A list of dictionaries containing signal values.
        @rtype: list<dict<string, int>>
        """

        return self.model.get_state_as_list_of_dicts(step)


    # -------------------------------------------------------------------- #
    # Observable properties                                                #
    # -------------------------------------------------------------------- #
    def property_changed_change_notification(self, model, old, new):
        """
        Notifies that the state of the play changed.

        This method is called whenever the state of the play engine changed.
        The change is notified to the game controller.

        @param model: The model that changed.
        @type model: L{GameLogicModel}
        @param old: The old value of the property 'changed'.
        @type old: bool
        @param new: The new value of the property 'changed'.
        @type new: bool
        """

        if model == self.model:
            stripes = None
            if self.model.play_engine != None:
                stripes = self.model.play_engine.get_history_as_stripes()
            state = self.model.get_current_state_as_list_of_dicts()
            self.parent_ctrl.play_description_changed(state, stripes)

    def property_ready_change_notification(self, model, old, new):
        """
        Notifies that the game logic is ready for operation.

        This method is called when the game logic has finished its startup.
        This startup procedure runs in an own thread as expensive tasks have
        to be performed. The game controller is notified that the startup is
        finished.

        @param model: The model that changed.
        @type model: L{GameLogicModel}
        @param old: The old value of the property 'ready'.
        @type old: bool
        @param new: The new value of the property 'ready'.
        @type new: bool
        """
        
        if model == self.model and new == True:
            in_edit = self.model.play_engine.inputs_are_editable
            out_edit = self.model.play_engine.outputs_are_editable
            self.parent_ctrl.start_up_finished(in_edit, out_edit)
        elif model == self.model and new == False:
            self.parent_ctrl.start_up_failed()


    def property_log_msg_change_notification(self, model, old, new):
        """
        Notifies that a new log message is available.

        This method is called when a new log message is available. The game
        controller is notified about the new message.

        @param model: The model with the new message.
        @type model: L{GameLogicModel}
        @param old: The old value of the property 'log_msg'.
        @type old: bool
        @param new: The new value of the property 'log_msg'.
        @type new: bool
        """

        if model == self.model:
            (msg, tag) = new
            self.parent_ctrl.add_log_msg(msg, tag)

    def property_error_msg_change_notification(self, model, old, new):
        """
        Notifies that a new error message is available.

        This method is called when a new error message is available. The game
        controller is notified about the new message.

        @param model: The model with the new message.
        @type model: L{GameLogicModel}
        @param old: The old value of the property 'log_msg'.
        @type old: bool
        @param new: The new value of the property 'log_msg'.
        @type new: bool
        """

        if model == self.model:
            self.parent_ctrl.show_error(new)


class DesignIntentCtrl (Controller):
    """
    The controller for accessing the DesignIntentModel.

    This class represents a controller for accessing the DesignIntentModel. The
    GameCtrl does not directly access the DesignIntentModel for better
    modularity, reusability and interchangability. There is no view associated
    with this controller.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, model, parent_ctrl):
        """
        Constructor.

        @param model: The model behind the controller.
        @type model: L{GameLogicModel}
        @param parent_ctrl: The main controller of the game.
        @type parent_ctrl: L{GameCtrl}
        """

        Controller.__init__(self, model)

        #: The main controller of the game.
        #: @type: L{GameCtrl}
        self.parent_ctrl = parent_ctrl

        stripes = self.model.get_history_as_stripes()
        self.parent_ctrl.play_description_changed([], stripes)

    def clear(self):
        """
        Clears the design intent model.
        """
        self.model.clear()

    def set_value_to(self, step, name, value):
        """
        Sets a certain signal to a certain value in a certain step.

        @param step: The time step to change (counting starts with 0).
        @type step: int
        @param name: The name of the signal to change.
        @type name: string
        @param value: The new value of the signal (1, 0, or None, None stands
               for 'don't care').
        @type value: int
        """

        self.model.set_value_to(step, name, value)

    def set_all_values_to(self, signal_name, value):
        """
        Sets a certain signal to a certain value in all time step.

        @param name: The name of the signal to change.
        @type name: string
        @param value: The new value of the signal (1, 0, or None, None stands
               for 'don't care').
        @type value: int
        """

        self.model.set_all_values_to(signal_name, value)

    def put_into_loop(self, step):
        """
        Puts a certain time step into the loop.

        @param step: The step which should be put into the loop (counting
               starts with 0).
        @type step: int
        """

        self.model.put_into_loop(step)

    def remove_from_loop(self, step):
        """
        Removes a certain time step from the loop.

        @param step: The step which should be removed from the loop (counting
               starts with 0).
        @type step: int
        """

        self.model.remove_from_loop(step)

    def insert_time_step_before(self, step):
        """
        Inserts a new time step before the specified step.

        @param step: The step before which the new step should be inserted
               (counting starts with 0).
        @type step: int
        """

        self.model.insert_time_step_before(step)

    def remove_time_step(self, step):
        """
        Removes a certain time step.

        @param step: The step to remove (counting starts with 0).
        @type step: int
        """
        self.model.remove_time_step(step)

    def done(self):
        """
        Transforms the history into an automaton.

        This method transforms the trace that was specified
        by the user into an automaton and adds this automaton to the
        automata of the project. The automaton accepts all words that do not
        comply with the input trace or that comply with the output trace. It
        rejects all words that comply with the input trace but do not comply
        with the output trace.
        """

        self.model.done()

    # -------------------------------------------------------------------- #
    # Observable properties                                                #
    # -------------------------------------------------------------------- #

    def property_changed_change_notification(self, model, old, new):
        """
        Notifies that the specified trace.

        This method is called whenever the specified trace changed.
        The change is notified to the game controller.

        @param model: The model that changed.
        @type model: L{DesignIntentModel}
        @param old: The old value of the property 'changed'.
        @type old: bool
        @param new: The new value of the property 'changed'.
        @type new: bool
        """

        if model == self.model:
            stripes = self.model.get_history_as_stripes()
            self.parent_ctrl.play_description_changed([], stripes)

    def property_log_msg_change_notification(self, model, old, new):
        """
        Notifies that a new log message is available.

        This method is called when a new log message is available. The game
        controller is notified about the new message.

        @param model: The model with the new message.
        @type model: L{GameLogicModel}
        @param old: The old value of the property 'log_msg'.
        @type old: bool
        @param new: The new value of the property 'log_msg'.
        @type new: bool
        """

        if model == self.model:
            (msg, tag) = new
            self.parent_ctrl.add_log_msg(msg, tag)

    def property_error_msg_change_notification(self, model, old, new):
        """
        Notifies that a new error message is available.

        This method is called when a new error message is available. The game
        controller is notified about the new message.

        @param model: The model with the new message.
        @type model: L{GameLogicModel}
        @param old: The old value of the property 'log_msg'.
        @type old: bool
        @param new: The new value of the property 'log_msg'.
        @type new: bool
        """

        if model == self.model:
            self.parent_ctrl.show_error(new)


class GameLogCtrl (Controller):
    """
    The controller behind the GameLogView.

    This class represents the controller behind the GameLogView.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, model):
        """
        Constructor.

        @param model: The model behind this controller.
        @type model: L{GameLogModel}
        """

        Controller.__init__(self, model)

    def registerView(self, view):
        """
        Registers the view in the controller.

        The buffer is connected with the buffer in the model. The checkboxes
        are updated. The window is hidden initially.

        @param view: The view corresponding to this controller.
        @type: L{GameLogView}
        """

        Controller.registerView(self, view)

        # when the window is closed, it is hidden and not destroyed:
        view.get_top_widget().connect('delete_event', self.hide)

        # connecting the buffer:
        view["tv_log"].set_buffer(self.model.log_buffer)

        # configure the checkboxes:
        show_tag = self.model.show_tag
        view["cb_show_results"].set_active(show_tag[GameLogModel.TAG_RES])
        view["cb_show_operations"].set_active(show_tag[GameLogModel.TAG_OP])
        view["cb_show_help"].set_active(show_tag[GameLogModel.TAG_HLP])

        view.hide()

    def hide(self, dialog = None, event = None):
        """
        Hides the log window.

        @param dialog: A dialog if the method is called by the delete_event.
        @type dialog: gtk.Window
        @param event: The event if the method is called by the delete_event.
        @type event: GdkEvent
        @return: True (if called by the delete_event, this is necessary).
        @rtype: bool
        """

        self.view.hide()
        return True

    def show(self):
        """
        Shows the log window (if hidden).
        """

        self.view.show()

    def clear(self):
        """
        Clears the log (deletes all messages).
        """

        self.model.clear()

    def destroy(self):
        """
        Destroys the log window.
        """
        self.view.destroy()

    # ------------------------------------------------------------ #
    #                            Signals                           #
    # ------------------------------------------------------------ #    

    def on_cb_show_results_toggled(self, cb):
        """
        Enables or disables result-messages in the log.

        @param cb: The checkbox for enabling or disabling result-messages in
               the log.
        @type cb: gtk.CheckButton
        """

        show = self.model.show_tag
        show[GameLogModel.TAG_RES] = cb.get_active()
        self.model.set_show_tag(show)

    def on_cb_show_operations_toggled(self, cb):
        """
        Enables or disables operation-messages in the log.

        @param cb: The checkbox for enabling or disabling operation-messages in
               the log.
        @type cb: gtk.CheckButton
        """

        show = self.model.show_tag
        show[GameLogModel.TAG_OP] = cb.get_active()
        self.model.set_show_tag(show)

    def on_cb_show_help_toggled(self, cb):
        """
        Enables or disables help-messages in the log.

        @param cb: The checkbox for enabling or disabling help-messages in
               the log.
        @type cb: gtk.CheckButton
        """

        show = self.model.show_tag
        show[GameLogModel.TAG_HLP] = cb.get_active()
        self.model.set_show_tag(show)

