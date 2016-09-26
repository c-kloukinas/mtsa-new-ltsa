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
Contains the models for the game.
"""

from marduk import Marduk, MardukOptions
from marduk_utils import Variable, MardukException
from bddwrap import BDD
from specification import Specification
from winning_region import WinningRegion
from strategy import Strategy
from counterstrategy_computer import CounterstrategyComputer
from countertrace_finder import CountertraceFinder
from spec_debug_utils import SpecDebugUtils
from path_finder import PathFinder
from sat_solver import SatSolver
from rat_min_target import RatMinTarget, GR1Sect
from minimizer import DeltaDebugger
from models.automaton_entries import AutomatonEntryModel
from models.automaton_editor import TransitionVariableModel, EditorDD
from models.automaton_editor import Automaton, TransitionConditionModel
from gtkmvc.model import Model
from models.trace import TraceModelGame, TraceStripeModel
from nusmv import cmd, dd
from utils.launcher import FunctionThread
from tools.stubs.nusmv import NuSMVParseStub
import utils.globals

from xml.dom import getDOMImplementation
from datetime import datetime
import gtk
import os
import re

class GameModel (Model):
    """
    The model behind the GameTraceView.

    This class represents the model behind the GameTraceView. It basically
    consists of the TraceModels for the input trace and the output trace
    and some methods to manipulate them. The game logic is located in an
    own Model (L{GameLogicModel}) to keep the models simple and modular. The
    logic for specifying design intents is kept in an own Model
    (L{DesignIntentModel}) as well.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    # A set of observable properties:
    __properties__ = {
        # Indicates if the state changed somehow.
        # @type: bool
        "changed" : False,
        }

    def __init__(self, requirements, signals, automata):
        """
        Constructor.

        @param requirements: All requirements defined in the project.
        @type requirements: L{RequirementsModel}
        @param signals: All signals defined in the project.
        @type signals: L{SignalsModel}
        @param automata: All automata defined in the project.
        @type automata: L{AutomataModel}
        """

        Model.__init__(self)

        #: All requirements defined in the project.
        #: @type: L{RequirementsModel}
        self.requirements = requirements

        #: All signals defined in the project.
        #: @type: L{SignalsModel}
        self.signals = signals

        #: All automata defined in the project.
        #: @type: L{AutomataModel}
        self.automata = automata

        #: The game logic.
        #: @type: L{GameLogicModel}
        self.game_logic = GameLogicModel(signals, requirements)

        #: The trace of input signals.
        #: @type: L{TraceModelGame}
        self.in_trace = TraceModelGame("Inputs")

        #: The trace of output signals.
        #: @type: L{TraceModelGame}
        self.out_trace = TraceModelGame("Outputs")

        #: A target to write log messages to.
        #: @type: GameLogModel
        self.log = GameLogModel()
        return

    def clear(self):
        """
        Clears the model.

        This method clears the input trace, the output trace and the logger.
        """
        self.clear_traces()
        self.log.clear()


    def clear_traces(self):
        """
        Clears the traces.

        This method clears the input trace and the output trace.
        """
        self.out_trace.loops = []
        self.out_trace.max_loop = 0
        self.out_trace.clear()
        self.in_trace.loops = []
        self.in_trace.max_loop = 0
        self.in_trace.clear()
        return

    def set_trace_content(self, content):
        """
        Changes the content of the traces.

        This method updates the content of the inputs trace and the outputs
        trace to the passed content. If None is passed, empty traces are shown.

        @param content: The new content of the traces.
        @type content: L{StripeContainer}
        """

        # clearing the traces:
        self.clear_traces()

        if content == None:
            # if there is no content to display, we display the empty traces:
            self.changed = True
            return

        # updating the inputs trace:
        self.in_trace.loops = [content.in_length_finite]
        self.in_trace.max_loop = content.in_length
        self.in_trace.current_time_step = content.current_time_step
        for stripe in content.in_stripes:
            sig_iter = self.in_trace.append(None)
            self.in_trace.set_value(sig_iter, 0, stripe)

        # updating the outputs trace:
        self.out_trace.loops = [content.out_length_finite]
        self.out_trace.max_loop = content.out_length
        self.out_trace.current_time_step = content.current_time_step
        for stripe in content.out_stripes:
            sig_iter = self.out_trace.append(None)
            self.out_trace.set_value(sig_iter, 0, stripe)

        self.changed = True

    def to_xml(self, root_doc, parent_node):
        """
        Not yet implemented.

        @todo: Think of which information should be stored and transform
               this information to XML. Another problem: Storing the state of
               the play or the content of the traces is useless if the BDD
               representing the strategy is not stored. This BDD tends to
               become huge. Hence, the state of the play should maybe be stored
               in an own file.
        """
        return

    def from_xml(self, root_doc, node):
        """
        Not yet implemented.

        @todo: Think of which information should be stored and write code that
               parses the xml elements produced by the to_xml method.
        """
        return

class GameLogModel (Model):
    """
    Allows to log messages.

    This class allows to log messages, which are then displayed in a log
    window.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    #: A Constant for a tag for a log message that contains some results.
    #: @type: string
    TAG_RES = "result"

    #: A Constant for a tag for a log message that tells you what is going on.
    #: @type: string
    TAG_OP = "operation"

    #: A Constant for a tag for a log message that gives you some help.
    #: @type: string
    TAG_HLP = "help"

    def __init__(self):
        """
        Constructor.
        """

        Model.__init__(self)

        #: The buffer for the log messages.
        #: @type: gtk.TextBuffer
        self.log_buffer = gtk.TextBuffer()

        #: The tags for which messages should be inserted in the log buffer.
        #:
        #: It is a dictionary mapping tags to True or False. If a tag is mapped
        #: to True, messages with the tag are shown, otherwise they are hidden.
        #: @type: dict<string, bool>
        self.show_tag = {}

        #: All messages that were logged so far.
        #:
        #: This list also contains log messages that are not shown.
        #: @type: list<(string, string)>
        self.messages = []

        self.show_tag[GameLogModel.TAG_RES] = True
        self.show_tag[GameLogModel.TAG_OP] = True
        self.show_tag[GameLogModel.TAG_HLP] = True

        self.log_buffer.create_tag(GameLogModel.TAG_RES,
                                   wrap_mode=gtk.WRAP_WORD,
                                   foreground="red")
        self.log_buffer.create_tag(GameLogModel.TAG_OP,
                                   left_margin=12,
                                   wrap_mode=gtk.WRAP_WORD,
                                   foreground="black")
        self.log_buffer.create_tag(GameLogModel.TAG_HLP,
                                   left_margin=24,
                                   wrap_mode=gtk.WRAP_WORD,
                                   foreground="blue")

    def clear(self):
        """
        Clears the log.
        """

        self.log_buffer.set_text("")
        self.messages = []

    def set_show_tag(self, show):
        """
        Changes the kind of messages that are shown.

        @param show: A dictionary mapping tags to True or False. If a tag is
               mapped to True, messages with the tag are shown, otherwise they
               are hidden.
        @type show: dict<string, bool>
        """
        self.show_tag = show
        self.log_buffer.set_text("")
        for (msg, tag) in self.messages:
            self._add_log_msg_to_buf(msg, tag)


    def add_log_msg(self, msg, tag = None):
        """
        Adds a log message.

        A tag is optional. If no tag is specified, the text is prited with
        default formatting. Otherwise, it is formatted depending on the tag.

        @param msg: An arbitrary log message.
        @type msg: string
        @param tag: Some tag containing the type of the message. Currently the
                    tags TAG_RES, TAG_OP, and TAG_HLP are known.
        @type tag: string
        """

        self.messages.append((msg, tag))
        self._add_log_msg_to_buf(msg, tag)

    def _add_log_msg_to_buf(self, msg, tag):
        """
        Adds a log message to the buffer.

        Messages with tags where self.show_tag[tag] is mapped to False are
        not added to the buffer.

        @param msg: An arbitrary log message.
        @type msg: string
        @param tag: Some tag containing the type of the message. Currently the
                    tags TAG_RES, TAG_OP, and TAG_HLP are known.
        @type tag: string
        """

        if not tag:
            self.log_buffer.insert(self.log_buffer.get_end_iter(), msg+"\n")
            return

        if not self.show_tag[tag]:
            return

        self.log_buffer.insert_with_tags_by_name(self.log_buffer.get_end_iter(),
                                                 msg + "\n", *tag.split())



class GameLogicModel(Model):
    """
    Implements an interactive game against a strategy or a counterstrategy.

    This class implements an interactive game. It first checks if the
    specification is realizable. If so, a strategy is computed and a play
    is started. The play is implemented in the NormalPlayEngine. If the
    specification is unrealizable, a counterstrategy is computed and a
    counterplay is started. The counterplay is implemented in the
    CounterPlayEngine. For unrealizable specifications, there are some
    additional features that can be activated:
     - A check for satisfiability.
     - Computation of an unrealizable core.
     - Computation of a graph that summarizes all possible plays.

    @see: L{NormalPlayEngine}
    @see: L{CounterPlayEngine}
    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    # A set of observable properties:
    __properties__ = {
        # Indicates if the state of the play changed somehow.
        # @type: bool
        "changed" : False,

        # A log message with an optional tag.
        # @type: (string, string)
        "log_msg" : ("some_message", "optional_tag"),

        # An error message to be displayed.
        # @type: string
        "error_msg" : "some_message",

        # A flag that indicates if the startup process has finished.
        # @type: bool
        "ready": False,
        }


    def __init__(self, signals, requirements):
        """
        Constructor.

        @param signals: All signals defined in the project.
        @type signals: L{SignalsModel}
        @param requirements: All requirements defined in the project.
        @type requirements: L{RequirementsModel}
        """

        Model.__init__(self)

        #: All signals defined in the project.
        #: @type: L{SignalsModel}
        self.signals = signals

        #: All requirements defined in the project.
        #: @type: L{RequirementsModel}
        self.requirements = requirements

        #: An instance of Marduk. It is able to check for realizability and to
        #: synthesize a strategy for the game.
        #: @type: L{Marduk}
        self.marduk = None

        #: A module containing a lot of utility-functions for debugging
        #: unrealizable specifications.
        #: @type: L{SpecDebugUtils}
        self.utils = None

        #: An instance of a PlayEngine. It can either be a L{NormalPlayEngine}
        #: or a L{CounterPlayEngine} depending on realizability of the spec.
        #: @type: L{PlayEngine}
        self.play_engine = None

        #: A flag that indicates if a sat-check should be performed in case of
        #: unrealizability.
        #: @type: bool
        self.do_sat_check = True

        #: A flag that indicates if a sat-check should be performed in case of
        #: unrealizability.
        #: @type: bool
        self.do_graph_computation = True

        #: A flag that indicates if an unrealizable core should be computed
        #: in case of unrealizability.
        #: @type: bool
        self.do_minimization = True

        #: The name of the temporaray file that is used as input for nusmv.
        #: @type: string
        self.nusmv_input_file_name = "tmp_nusmv_input.xml"

    def clear(self):
        """
        Clears the GameLogicModel.

        This method clears the GameLogicModel. The current play engine and the
        current instance of Marduk are destroyed.
        """

        # If the play engine has a graph, its nodes have to be unlinked. That
        # is because the garbage collector of python can not deal with
        # circular references:
        if self.play_engine and self.play_engine.play_history.graph:
            for node in self.play_engine.play_history.graph:
                node.unlink()
        self.marduk = None
        self.utils = None
        self.play_engine = None
        self.changed = True
        if os.path.exists(self.nusmv_input_file_name):
            os.remove(self.nusmv_input_file_name)


    # --------------------- BEGIN STARTUP process ----------------------------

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

        @todo: The GameLogicModel is not really thread safe. I.e., if other
               threads (the user interface thread) manipulate the GameLogicModel
               while a private worker-thread is working, strange behaviour might
               be caused. The current countermeasure is that all buttons are
               disabled while worker-threads are working. Locks or Semaphores
               would be better.
        """

        # nusmv has to be resetted. Otherwise we cannot load another model:
        self._reset_nusmv()

        msg = "Dumping the specification ... "
        self.log(msg, GameLogModel.TAG_OP)

        # dumping the spec is done in an own thread:
        thread = FunctionThread(self._dump_spec, self._dump_spec_done)
        thread.start()

    def _dump_spec(self):
        """
        Dumps the requirments and signals defined in the project into a file.

        This method dumps the requirments and signals defined in the project
        into a temporary file. This method is intended to be run in an own
        thread. So don't access the user interface inside this method (don't
        log anything).
        """

        impl = getDOMImplementation()
        root = impl.createDocument(None, "project", None)
        self.signals.to_xml(root, root.documentElement)
        self.requirements.to_xml(root, root.documentElement)

        f = open(self.nusmv_input_file_name, "w")
        root.documentElement.writexml(f, addindent="  ", newl=os.linesep)
        f.close()
        root.unlink()


    def _dump_spec_done(self, res, args, exit_code):


        self.log("Checking if the file contains parse errors ... ", GameLogModel.TAG_OP)

        stub_output_buffer = gtk.TextBuffer()
        stub = NuSMVParseStub(utils.globals.NUSMV_PATH, stub_output_buffer)
        stub.smv_file = self.nusmv_input_file_name
        stub.set_end_session_callback(self._check_parse_errors_done, stub_output_buffer)
        stub.run_session()


    def _check_parse_errors_done(self, ret_value, result, out_buf):
        """
        Starts Marduk in an own thread.

        This method checks if a parse error occured. If so, then detailed information to
        this error is printed. If not, then this method starts marduk in an own thread.
        This method is called when stub that checks a specification for parse errors is
        finished. It is run in the user-interface-thread.

        @param ret_value: The return value of the parse stub. If the return value is not
               0, then a parse error has occured.
        @type ret_value: int
        @param result: The result of the parse stub (ignored)
        @type result: None
        @param out_buf: The output buffer into which the parse stub has written results.
               It contains detailed information to the parse error.
        @type out_buf: gtk.TextBuffer
        """
        if ret_value != 0:
            txt = out_buf.get_text(out_buf.get_start_iter(), out_buf.get_end_iter())
            c = re.compile("^file .+: line (\d+): (.+)$", re.MULTILINE)
            errors = c.findall(txt)
            error_string = ""
            for line, msg in errors:
                error_string += "At line %s: %s\n" % (line, msg)
                error_string += "  (%s: %s)\n" % self._get_error_info(int(line))
            self.error_msg = "Parse error:\n" + error_string
            self.clear()
            self.ready = False # notify that startup failed
            return


        self.log("Starting Marduk with the file ... ", GameLogModel.TAG_OP)
        # Marduk is started in an own thread:
        thread = FunctionThread(self._start_marduk, self._start_marduk_done)
        thread.start()


    def _get_error_info(self, line_no):
        """
        Extracts more detailed information to a parse error.

        @param line_no: The line number corresponding to the parse error
        @type line_no: int
        @return: A pair where the first element is the name of the element
                 containing the parse error, the second element is the line
                 containing the parse error, shortened to 30 characters if it is
                 longer.
        @rtype: (string, string)
        """


        f = open(self.nusmv_input_file_name, "r")
        lines = f.readlines()
        f.close()

        elem_name = "Unknown element"
        error_content = "unknown content"
        if (line_no - 2) < len(lines):
            error_content = lines[line_no - 2]
            error_content = error_content.strip().replace("\n", " ")
            if len(error_content) > 30:
                error_content = error_content[0:29] + "..."

        for line_count in range(line_no, 0, -1):
            if lines[line_count].find("</name>") != -1:
                elem_name = lines[line_count - 1].strip()
                break

        return (elem_name, error_content)

    def _start_marduk(self):
        """
        Starts Marduk.

        This method starts marduk and parses the temporary file containing the
        specification. This method is intended to be run in an own
        thread. So don't access the user interface inside this method (don't
        log anything).

        @return: An error message or None in case of success.
        @rtype: string
        """

        # start marduk with the input file:
        options = MardukOptions()
        options.input_file = self.nusmv_input_file_name
        options.verbose = 0
        options.dyn_reorder = True
        options.reorder1 = True
        options.reorder2 = True
        self.marduk = Marduk(options, "")

        # parse the input file:
        try:
            specification = Specification(self.marduk)
            specification.readSpecification()
            self.marduk.specification = specification
            self.marduk.vars = specification.create_variable_list()
        except MardukException, inst:
            return inst.message
        return None

    def _start_marduk_done(self, error, args, exit_code):
        """
        Checks for realizability in an own thread.

        This method is called after marduk was started. It checks if the
        parsed specification is realizable. It is run in the
        user-interface-thread.

        @param error: An error message returned by _start_marduk or None
        @type error: string
        @param args: The arguments to the method _start_marduk (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _start_marduk
        @type exit_code: int
        """

        if error:
            self.error_msg = error
            self.clear()
            self.ready = False # notify that startup failed
            return

        msg = "Checking for realizability (may take some time) ... "
        self.log(msg, GameLogModel.TAG_OP)
        # The realizability check is done in an own thread:
        thread = FunctionThread(self._check_real, self._check_real_done)
        thread.start()

    def _check_real(self):
        """
        Checks for realizability.

        This method uses marduk to check for realizability. This is done by
        computing the winning region and checking if the initial state is
        contained. This method is intended to be run in an own
        thread. So don't access the user interface inside this method (don't
        log anything).

        @return: True of the spec is realizable and False otherwise.
        @rtype: bool
        """

        spec = self.marduk.specification
        winning_region = WinningRegion(self.marduk, spec)
        winning_region.calcWinningRegion()
        self.marduk.winning_region = winning_region
        self.utils = SpecDebugUtils(self.marduk)
        if not winning_region.isRealizable():
            return False
        return True

    def _check_real_done(self, realizable, args, exit_code):
        """
        Computes the strategy or checks satisfiability in an own thread.

        This method is called after the realizability check was done. If the
        specification is realizable, a strategy is computed, again in an own
        thread. Otherwise the satisfiability check is performed in an own
        thread. This method is run in the user-interface-thread.

        @param realizable: The return value of the method _check_real. It is
               True if the spec is realizable and False otherwise.
        @type : bool
        @param args: The arguments to the method _check_real (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _check_real
        @type exit_code: int
        """

        if realizable:
            self.log("The spec is realizable.", GameLogModel.TAG_RES)
            self.log(Helper.REAL_MSG, GameLogModel.TAG_HLP)
            msg = "Synthesizing the strategy (may take some time) ..."
            self.log(msg, GameLogModel.TAG_OP)
            # the strategy is again computed in an own thread:
            thread = FunctionThread(self._strategy, self._strategy_done)
            thread.start()
            return
        self.log("The spec is unrealizable.", GameLogModel.TAG_RES)
        self.log(Helper.UNREAL_MSG, GameLogModel.TAG_HLP)
        if self.do_sat_check:
            msg = "Checking satisfiability (won't take that long) ..."
            self.log(msg, GameLogModel.TAG_OP)
        # the sat-check is again performed in an own thread:
        thread = FunctionThread(self._check_sat, self._check_sat_done)
        thread.start()

    def _strategy(self):
        """
        Computes a strategy for a realizable spec.

        This method computes a strategy for a realizable spec using Marduk.
        A L{NormalPlayEngine} is created with this strategy. This method is
        intended to be run in an own thread. So don't access the user
        interface inside this method (don't log anything).
        """

        strategy = Strategy(self.marduk)
        strategy.calcStrategy()
        strategy_bdd = strategy.strategy_bdd
        self.utils.jx_variables = self.marduk.get_state_variables()
        self.utils.secure_transition_relations()
        win = self.marduk.winning_region.winRegion
        self.play_engine = NormalPlayEngine(self, self.utils, strategy_bdd, win)

    def _strategy_done(self, res, args, exit_code):
        """
        Starts the play engine.

        This method is called after the strategy was synthesized. It starts
        the play engine created in the previous step. This method is run in
        the user-interface-thread.

        @param res: The return value of the method _strategy (ignored)
        @type res: None
        @param args: The arguments to the method _strategy (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _strategy
        @type exit_code: int
        """

        self.log("Starting the game ...", GameLogModel.TAG_OP)
        self.log(Helper.GAME_MSG, GameLogModel.TAG_HLP)
        self.play_engine.start()
        self.ready = True

    def _check_sat(self):
        """
        Checks for satisfiability.

        This method uses marduk to check for satisfiability. This method is
        intended to be run in an own thread. So don't access the user
        interface inside this method (don't log anything).

        @return: True of the spec is satisfiable and False otherwise.
        @rtype: bool
        """

        if not self.do_sat_check:
            return None
        sat_solver = SatSolver(self.utils)
        return sat_solver.is_satisfiable()

    def _check_sat_done(self, is_sat, args, exit_code):
        """
        Computes an unrealizable core in an own thread.

        This method is called after the sat-check was done. It logs the check
        and starts the computation of an unrealizable core. This method is
        run in the user-interface-thread.

        @param is_sat: The return value of the method _check_sat. It is True
               if the spec is satisfiable and False otherwise.
        @type is_sat: bool
        @param args: The arguments to the method _check_sat (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _check_sat
        @type exit_code: int
        """

        if self.do_sat_check:
            if is_sat:
                self.log("The spec IS satisfiable.", GameLogModel.TAG_RES)
                self.log(Helper.SAT_MSG, GameLogModel.TAG_HLP)
            else:
                self.log("The spec is NOT satisfiable.", GameLogModel.TAG_RES)
                self.log(Helper.UNSAT_MSG, GameLogModel.TAG_HLP)
                self._analyze_unsat()

        if self.do_minimization:
            msg = "Minimizing the spec (may take some time) ..."
            self.log(msg, GameLogModel.TAG_OP)
        # minimization is again performed in an own thread:
        thread = FunctionThread(self._minimize, self._minimize_done)
        thread.start()

    def _analyze_unsat(self):
        """
        Logs more details on an unsatisfiable specification.
        """

        m = "Computing more details on your SAT problem ..."
        self.log(m, GameLogModel.TAG_OP)

        false_g = None

        for i in range(0, len(self.utils.guarantees)):
            if self.utils.guarantees[i].isZero():
                false_g = i

        if self.utils.init.isZero():
            m = "There is a conflict in initial state."
            self.log(m, GameLogModel.TAG_RES)
        elif self.utils.env_trans.isZero():
            m = "There is a conflict in the safety assumptions."
            self.log(m , GameLogModel.TAG_RES)
        elif self.utils.sys_trans.isZero():
            m = conflict + "There is a conflict in the safety guarantees."
            self.log(m, GameLogModel.TAG_RES)
        elif self.utils.trans.isZero():
            m = "There is a conflict between safety assumptions and guarantees."
            self.log(m, GameLogModel.TAG_RES)
        elif (self.utils.trans * self.utils.init).isZero():
            m = "The safety requiremements are violated in the initial state."
            self.log(m, GameLogModel.TAG_RES)
        elif false_g != None:
            m = "The fairness guarantee sys_fairness[%d] is FALSE." % false_g
            self.log(m, GameLogModel.TAG_RES)
        else:
            m = "No simple explanation for the unsatisfiability problem found. "
            self.log(m, GameLogModel.TAG_RES)
            m = "Don't despair, the minimization step and the counterplay "
            m += "will explain your problem."
            self.log(m, GameLogModel.TAG_HLP)

    def _minimize(self):
        """
        Computes an unrealizable core.

        This method uses marduk to compute an unrealizable core. Guarantees of
        the system as well as output variables are removed if they are not
        involved in the conflict causing unrealizability. Delta Debugging is
        used as a minimization algorithm.  This method is
        intended to be run in an own thread. So don't access the user
        interface inside this method (don't log anything).

        @return: The names of the remaining requirements.
        @rtype: list<string>
        """

        if not self.do_minimization:
            return

        # This dictionary tells the RatMinTarget which parts of the
        # specification should be minimized. Only guarantees and no
        # assumptions are minimized. Guarantees that only contain some initial
        # condition are not minimized. Output variables are minimized as well:
        mini = {}
        mini[GR1Sect.OUT_VARS] = True
        mini[GR1Sect.SYS_TRANS] = True
        mini[GR1Sect.SYS_FAIR] = True
        # True means, that the result shoule be used for all further analysis.
        # None means that the final result should not be written into a file:
        target = RatMinTarget(self.utils, mini, True, None)
        # None means, that the steps perfomed during minimization should not
        # be written into a log file:
        delta = DeltaDebugger(target, None)
        delta.start()
        return target.get_remaining_requirement_names()

    def _minimize_done(self, remaining_req_names, args, exit_code):
        """
        Computes a counterstrategy in an own thread.

        This method is called after the minimization was done. It logs some
        results and starts the computation of a counterstrategy. This method is
        run in the user-interface-thread.

        @param remaining_req_names: The return value of the method _minimize.
               It contains the names of the requirements that were not removed.
        @type remaining_req_names: list<string>
        @param args: The arguments to the method _minimize (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _minimize
        @type exit_code: int
        """

        if remaining_req_names == None:
            remaining_req_names = []

        if self.do_minimization:
            self.log(Helper.MIN_DONE_MSG, GameLogModel.TAG_HLP)
            # All requirements that were removed during minimization are
            # disabled:
            iter = self.requirements.get_iter_first()
            while iter:
                req_entry = self.requirements.get_value(iter, 0)
                if req_entry.name not in remaining_req_names:
                    self.requirements.set_value(iter, 1, 0)
                iter = self.requirements.iter_next(iter)

            msg = "The following outputs are relevant for your realizability "
            msg += "problem:"
            for out in self.utils.relevant_out_vars:
                msg += out.name + ", "
            msg = msg[0:-2] + "\n"
            msg += "I disabled all requirements that are irrelevant for your "
            msg += "realizability problem."
            self.log(msg, GameLogModel.TAG_RES)

        msg = "Computing the counterstrategy (may take some time) ..."
        self.log(msg, GameLogModel.TAG_OP)
        # the counterstrategy is again computed in an own thread:
        thread = FunctionThread(self._counters, self._counters_done)
        thread.start()


    def _counters(self):
        """
        Computes a counterstrategy.

        This method uses marduk to compute a counterstrategy. A
        L{CounterPlayEngine} is created with this counterstrategy. This method
        is intended to be run in an own thread. So don't access the user
        interface inside this method (don't log anything).

        @return: True if all initial states are winning for the environment,
                 False otherwise.
        @rtype: bool
        """

        counter = CounterstrategyComputer(self.utils)
        (Z, z_array, y_array, x_array) = counter.winm_env(True)
        counterstrategy = counter.strategy_env_fast(z_array, y_array, x_array)
        self.play_engine = CounterPlayEngine(self, self.utils, counterstrategy,
                                             z_array)
        
        if self.utils.init <= Z:
            return True


        good_env_init = ((~self.utils.sys_init) + Z).forall(self.utils.present_out_var_cube)

        self.utils.env_init *= good_env_init
        #self.utils.sys_init *= Z
        return False



    def _counters_done(self, all_initial_winning, args, exit_code):
        """
        Computes a countertrace in an own thread.

        This method is called after the counterstrategy was synthesized. It
        uses Marduk to heuristically search for a countertrace in an own
        thread. A countertrace is a fixed trace of inputs, so that no trace of
        outputs exists that fulfills the specification. This method is run in
        the user-interface-thread.

        @param all_initial_winning: True if all initial states are winning for
                 the environment, False otherwise.
        @type all_initial_winning: bool
        @param args: The arguments to the method _counters (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _counters
        @type exit_code: int
        """

        if not all_initial_winning:
            msg = "The system is realizable from some of the initial states "
            msg += "but not from all."
            self.log(msg, GameLogModel.TAG_RES)
            msg = "I will start the countergame in one of the states from "
            msg += "which the specification cannot be implemented."
            self.log(msg, GameLogModel.TAG_OP)

        msg = "Heuristically searching for a countertrace ..."
        self.log(msg, GameLogModel.TAG_OP)
        self.log(Helper.COUNTERTRACE_MSG, GameLogModel.TAG_HLP)
        # the countertrace is again computed in an own thread:
        thread = FunctionThread(self._countertrace, self._countertrace_done)
        thread.start()

    def _countertrace(self):
        """
        Computes a countertrace.

        This method uses Marduk to heuristically search for a countertrace. A
        countertrace is a fixed trace of inputs, so that no trace of outputs
        exists that fulfills the specification. This method
        is intended to be run in an own thread. So don't access the user
        interface inside this method (don't log anything).

        @return: True if a countertrace was found, False otherwise.
        @rtype: bool
        """

        tracer = CountertraceFinder(self.utils)
        countertrace = tracer.compute_countertrace(self.play_engine.strategy)
        self.play_engine.play_history.trace = countertrace
        return (countertrace != None)

    def _countertrace_done(self, trace_found, args, exit_code):
        """
        Computes a summarizing graph in an own thread.

        This method is called after the countertrace was computed. It
        uses Marduk to compute a graph that summarizes all plays that are
        possible when the environment adheres to the counterstrategy (or the
        countertrace if found) in an own thread. This method is run in the
        user-interface-thread.

        @param trace_found: The return value of the method _countertrace. It is
               True if a countertrace was found and False otherwise.
        @type trace_found: bool
        @param args: The arguments to the method _countertrace (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _countertrace
        @type exit_code: int
        """

        if trace_found:
            self.log("Found a countertrace.", GameLogModel.TAG_RES)
        else:
            self.log("Could NOT find a countertrace.", GameLogModel.TAG_RES)

        # Just a fix: The grammar allows things like:
        #  G((var=1) -> FALSE);
        # The bdd says nothing about the next values of var, it only says
        # that the current value of var must not be 0. This might become a
        # problem in games and graph computation. We might have to choose
        # the next value of var. The bdd says: 'of course you can set the
        # next value of var to 1'. In the next step however it says that
        # this was not right. Therefore we add all restrictions on present
        # vars to next vars as well:
        # (When nusmv is used as parser, this method is not necessary.)
        self.utils.secure_transition_relations()

        if self.do_graph_computation:
            msg = "Computing a summarizing graph (won't take that long) ..."
            self.log(msg, GameLogModel.TAG_OP)
            self.log(Helper.GRAPH_MSG, GameLogModel.TAG_HLP)
        # the summarizing graph is again computed in an own thread:
        thread = FunctionThread(self._compute_graph, self._compute_graph_done)
        thread.start()


    def _compute_graph(self):
        """
        Computes a summarizing graph.


        uses Marduk to compute a graph that summarizes all plays that are
        possible when the environment adheres to the counterstrategy (or the
        countertrace if found) in an own thread. This method is run in the
        user-interface-thread.

        This method uses Marduk to compute a graph that summarizes all plays
        that are possible when the environment adheres to the counterstrategy
        (or the countertrace if found). The computation is aborted when the
        graph exceeds 100 states. This method is intended to be run in
        an own thread. So don't access the user interface inside this method
        (don't log anything).

        @return: True if the graph was successfully computed, False the
                 computation was aborted (because the graph has more than 100
                 states).
        @rtype: bool
        """

        if not self.do_graph_computation:
            return
        strategy = self.play_engine.strategy
        onion_rings = self.play_engine.play_history.onion_rings
        trace = self.play_engine.play_history.trace
        if not os.path.isdir("./game_data/"):
            os.mkdir("./game_data/")
        # 100 means, that the computation is aborted if 100 states are
        # exceeded in the graph:
        path_finder = PathFinder(self.utils, strategy, onion_rings, trace, 100)
        # False means that the graph shoule not be deleted after it was written
        # to the file (we need it in the game).
        success = path_finder.write_graphs("./game_data/graph", False)
        if success:
            self.play_engine.play_history.graph = path_finder.get_graph()
        return success

    def _compute_graph_done(self, success, args, exit_code):
        """
        Starts the play engine.

        This method is called after the summarizing graph was computed. It logs
        the results and starts the play engine. This method is run in the
        user-interface-thread.

        @param success: The return value of the method _compute_graph. It is
               True if the graph computation was successful and False otherwise.
        @type success: bool
        @param args: The arguments to the method _compute_graph (ignored)
        @type args: None
        @param exit_code: The exit code of the thread running _compute_graph
        @type exit_code: int
        """
        if self.do_graph_computation:
            if success:
                msg = "Successfully computed the graph."
                self.log(msg, GameLogModel.TAG_RES)
                self.log(Helper.GRAPH_DONE_MSG, GameLogModel.TAG_HLP)
            else:
                msg = "The graph contains more than 100 states, so I aborted "
                msg += "its computation."
                self.log(msg, GameLogModel.TAG_RES)
                msg = "Such a huge graph won't be much help anyway."
                self.log(msg, GameLogModel.TAG_HLP)
        self.log("Starting the countergame ...", GameLogModel.TAG_OP)
        self.log(Helper.COUNTERGAME_MSG, GameLogModel.TAG_HLP)
        self.play_engine.start()
        self.ready = True


    # ----------------------- END STARTUP process ----------------------------

    def start_next_time_step(self):
        """
        Starts a new time step.

        This method tells the play entine to start a new time step.
        """

        self.play_engine.start_next_time_step()

    def clear_current_user_selection(self):
        """
        Clears the current user selection.

        This method tells the play entine to clear the current user selection.
        """
        self.play_engine.clear_current_user_selection()

    def previous_time_step(self):
        """
        Goes one time step back.

        This method tells the play entine to go one time step back. The
        current time step is discarded.
        """

        self.play_engine.previous_time_step()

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

        self.play_engine.set_user_value_to(name, value)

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
        if self.play_engine == None:
            return False
        trans = BddToListOfDictTranslator(self.utils.in_rel_out_vars, True)
        bdd = trans.list_of_dicts_to_bdd(list_of_dicts)
        self.play_engine.add_user_selection_bdd(bdd)

    def put_into_loop(self, step):
        """
        Puts a certain time step into the loop.

        This method tells the play entine to put a certain time step into the
        loop.

        @param step: The step which should be put into the loop (counting
               starts with 0).
        @type step: int
        """

        self.play_engine.put_into_loop(step)

    def remove_from_loop(self, step):
        """
        Removes a certain time step from the loop.

        This method tells the play entine to remove a certain time step from
        the loop.

        @param step: The step which should be removed from the loop (counting
               starts with 0).
        @type step: int
        """

        self.play_engine.remove_from_loop(step)

    def get_current_state_as_list_of_dicts(self):
        """
        Returns the current state as list of dictionaries.

        This method returns a list of dictionaries containing the current state.
        Each dictionary in the list has to be seen as a minterm. Each
        dictionary maps signals names to their values. Signals that do not
        occur in the dictionary are 'don't care'.

        @return: A list of dictionaries containing the current state.
        @rtype: list<dict<string, int>>
        """

        if self.play_engine == None:
            return []

        # The current_user_selection is set to Zero if no user selection can
        # fulfill the safety constraints:
        if self.play_engine.current_user_selection.isZero():
            return []

        step = self.play_engine.current_time_step
        return self.get_state_as_list_of_dicts(step)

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

        if self.play_engine == None:
            return []

        # The step number must be in the history:
        assert step < self.play_engine.play_history.full_length

        bdd = self.play_engine.play_history.get_entry(step).product_bdd
        trans = BddToListOfDictTranslator(self.utils.in_rel_out_vars, False)
        return trans.bdd_to_list_of_dicts(bdd)



    def done(self):
        """
        Finishes the play.

        This method tells the play entine to finish the play. The play is
        analyzed in order to find out the winner.
        """
        self.play_engine.done()



    def _reset_nusmv(self):
        """
        Resets nusmv.

        This method resets nusmv. This is necessary in order to be able to
        parse a new specification with nusmv.
        """

        cmd.Cmd_CommandExecute("reset")
        BDD.dd_mgr = dd.cvar.dd_manager


    def play_description_changed(self):
        """
        Indicates that something in the play engine was changed.

        This method is called by the play engine if the state of the play
        engine changed. It sets the observable property 'changed' in order to
        trigger the update of the views.
        """

        self.changed = True

    def log(self, msg, tag = None):
        """
        Logs some message.

        This method writes a log message to the observable property log_msg.
        This triggers an update of the GameLog. The tag is optional. It tells
        the GameLog which kind of log message it is.

        @see: GameLogModel

        @param msg: An arbitrary log message.
        @type msg: string
        @param tag: An optional tag.
        @type tag: string
        """

        self.log_msg = (msg, tag)

    def error(self, msg):
        """
        Displays an error message.

        This method writes a log message to the observable property error_msg.
        A popup window is shown with the according message.

        @param msg: An arbitrary error message.
        @type msg: string
        """

        self.error_msg = msg


class DesignIntentModel (Model):
    """
    Allows to specify some design intent using traces.

    This class implements the specification of some design intent using traces.
    The initial trace is taken from a play. The user can then change any number
    of signal values to True, False or 'don't care'. The resulting trace is
    interpreted as an additional guarantee: When the specified input trace
    occurs, only the specified output trace should be allowed. The trace is
    automatically transformed into an automaton. This automaton is added to the
    list of automata.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    # A set of observable properties:
    __properties__ = {
        # Indicates if the state changed somehow.
        # @type: bool
        "changed" : False,

        # A log message with an optional tag.
        # @type: (string, string)
        "log_msg" : ("some_message", "optional_tag"),

        # An error message to be displayed.
        # @type: string
        "error_msg" : "some_message",
        }

    def __init__(self, history, automata, inputs, outputs):
        """
        Constructor.

        @param history: The play history of the previously played game as it
               it is used as source for the initial trace that can then be
               modified by the user.
        @type history: L{PlayHistory}
        @param automata: The automata defined in the project.
        @type automata: L{AutomataModel}
        @param inputs: The names of the input signals.
        @type inputs: list<string>
        @param outputs: The names of the output signals.
        @type outputs: list<string>
        """

        Model.__init__(self)

        #: The trace as specified by the user.
        #:
        #: It contains all signal values in all time steps.
        #: @type: L{PlayHistory}
        self.history = history

        #: The automata defined in the project.
        #: @type: L{AutomataModel}
        self.automata = automata

        #: The names of the input signals.
        #: @type: list<string>
        self.inputs = inputs

        #: The names of the input signals.
        #: @type: list<string>
        self.outputs = outputs

        #: The names of all signals (inputs and outputs).
        #: @type: list<string>
        self.all_vars = inputs[:]
        self.all_vars.extend(outputs)

        #: A translator from the history objects to trace stripes.
        #: @type: L{HistoryTranslator}
        self.translator = HistoryTranslator(history)

        for hist_elem in self.history.content:
            # We don't need the bdds of the history elements, we operate on
            # the values only:
            hist_elem.state_bdd = None
            hist_elem.user_selection_bdd = None
            hist_elem.chosen_bdd = None

            # The initial trace is drawn with the color of
            # ValueCause.NO_OTHER_CHOICE, user selections are drawn with the
            # the color ValueCause.CHOSEN_ARBITRARY
            for signal_name in self.all_vars:
                hist_elem.causes[signal_name] = ValueCause.NO_OTHER_CHOICE

    def clear(self):
        """
        Clears the entire model.
        """
        self.history = None
        self.automata = None
        self.inputs = None
        self.outputs = None
        self.all_vars = None
        self.translator = None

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

        entry = self.history.content[step]
        entry.values[name] = value
        entry.causes[name] = ValueCause.USER_SELECTION

        val = "'don't care'"
        if value != None:
            val = "%d" % value
        msg = "%s set to %s in time step %d." % (name, val, step + 1)
        self.log(msg, GameLogModel.TAG_OP)

        self.changed = True


    def set_all_values_to(self, signal_name, value):
        """
        Sets a certain signal to a certain value in all time step.

        @param name: The name of the signal to change.
        @type name: string
        @param value: The new value of the signal (1, 0, or None, None stands
               for 'don't care').
        @type value: int
        """

        for hist_elem in self.history.content:
            hist_elem.causes[signal_name] = ValueCause.USER_SELECTION
            hist_elem.values[signal_name] = value

        val = "'don't care'"
        if value != None:
            val = "%d" % value
        msg = "%s set to %s in all time steps." % (signal_name, val)
        self.log(msg, GameLogModel.TAG_OP)

        self.changed = True

    def insert_time_step_before(self, step):
        """
        Inserts a new time step before the specified step.

        @param step: The step before which the new step should be inserted
               (counting starts with 0).
        @type step: int
        """

        new_hist_elem = PlayHistoryEntry()
        for var_name in self.all_vars:
            new_hist_elem.values[var_name] = None
            new_hist_elem.causes[var_name] = None
        self.history.content.insert(step, new_hist_elem)

        # updating the start of the loop if the step was inserted before the
        # loop:
        if self.history.loop_start != None and self.history.loop_start >= step:
            self.history.loop_start += 1

        msg = "Inserted a new time step before step %d." % (step + 1)
        self.log(msg, GameLogModel.TAG_OP)

        self.changed = True

    def remove_time_step(self, step):
        """
        Removes a certain time step.

        @param step: The step to remove (counting starts with 0).
        @type step: int
        """

        self.history.content.pop(step)
        # updating the start of the loop if the step was inserted before the
        # loop:
        if self.history.loop_start != None and self.history.loop_start > step:
            self.history.loop_start -= 1
        self.log("Removed time step %d." % (step + 1), GameLogModel.TAG_OP)

        self.changed = True

    def put_into_loop(self, step):
        """
        Puts a certain time step into the loop.

        @param step: The step which should be put into the loop (counting
               starts with 0).
        @type step: int
        """
        if self.history.loop_start == None or self.history.loop_start > step:
            # if the step is not already in the loop:
            self.history.loop_start = step
            msg = "Step %d is now part of the infinite loop." % (step+1)
            self.log(msg, GameLogModel.TAG_OP)
            self.changed = True

    def remove_from_loop(self, step):
        """
        Removes a certain time step from the loop.

        @param step: The step which should be removed from the loop (counting
               starts with 0).
        @type step: int
        """

        if self.history.loop_start == None or self.history.loop_start > step:
            # The step is not in the loop:
            return

        if step + 1 == self.history.full_length:
            # if this was the last step in the loop:
            self.history.loop_start = None
        else:
            # if there are other steps in the loop:
            self.history.loop_start = step + 1

        msg = "Step %d is now part of the finite stem again." % (step + 1)
        self.log(msg, GameLogModel.TAG_OP)
        self.changed = True

    def get_history_as_stripes(self):
        """
        Returns the current trace as a set of trace stripes.

        This method transforms the history that contains the trace into a set
        of trace stripes. These trace stripes can then be displayed by the
        L{TraceModel}.

        @return: The current trace as a set of trace stripes.
        @rtype: L{StripeContainer}
        """

        self.translator.compute(None)
        return self.translator.copy()

    def done(self):
        """
        Transforms the history into an automaton.

        This method transforms the trace (in self.history) that was specified
        by the user into an automaton and adds this automaton to the
        automata of the project. The automaton accepts all words that do not
        comply with the input trace or that comply with the output trace. It
        rejects all words that comply with the input trace but do not comply
        with the output trace.
        """

        if self.history.loop_start == None:
            self.error("You have not specified any loop yet.")
            return

        msg = "Turning the trace representing the design intent into an "
        msg += "automaton ..."
        self.log(msg, GameLogModel.TAG_OP)

        automaton = Automaton()
        self._create_variables(automaton)

        (acc_state, rej_states, step_states) = self._create_states(automaton)
        self._create_edges(automaton, acc_state, rej_states, step_states)

        # Note: if you want an automaton that enforces that the outputs
        # conform to the specified output trace AS LONG AS the inputs conform
        # to the specified input trace (instead of IF the inputs conform
        # to the specified input trace), use the following call:

        #(acc_state, rej_state, step_states) = self._create_states2(automaton)
        #self._create_edges2(automaton, acc_state, rej_state, step_states)

        name = self.automata.get_new_instance_name("design_intent")
        entry = AutomatonEntryModel(name, automaton)
        entry.notes = "Created automatically from a simulation run."
        self.automata.add_new_model(entry)

        msg = "The automaton was added to the automata of the project under "
        msg += "the name %s." % name
        self.log(msg, GameLogModel.TAG_RES)
        msg = "You should add this automaton as an additional guarantee if you "
        msg += "want the design intent which you just specified to be part of "
        msg += "the specification."
        self.log(msg, GameLogModel.TAG_HLP)

    def log(self, msg, tag = None):
        """
        Logs some message.

        This method writes a log message to the observable property log_msg.
        This triggers an update of the GameLog. The tag is optional. It tells
        the GameLog which kind of log message it is.

        @see: GameLogModel

        @param msg: An arbitrary log message.
        @type msg: string
        @param tag: An optional tag.
        @type tag: string
        """

        self.log_msg = (msg, tag)

    def error(self, msg):
        """
        Displays an error message.

        This method writes a log message to the observable property error_msg.
        A popup window is shown with the according message.

        @param msg: An arbitrary error message.
        @type msg: string
        """

        self.error_msg = msg


    def _create_variables(self, automaton):
        """
        Adds all signals to the automaton.

        @param automaton: The automaton to add the signals to.
        @type automaton: L{Automaton}
        """

        for var_name in self.all_vars:
            automaton.addVariable(var_name)

    def _create_states(self, automaton):
        """
        Adds all states that are needed in the automaton.

        We need one state for each time step. Additionally, we need one
        reject-state per time step and one state state from which all
        words are accepted. All states are accepting, except for reject-states.
        The initial state is the state that corresponds to step 0.

        @param automaton: The automaton to add the states to.
        @type automaton: L{Automaton}
        @return: A tuple (acc_state, rej_states, step_states), where:
                  - acc_state is the state from which all words are accepted.
                  - rej_states are the rejecting states.
                  - step_states are the states for the time steps.
        @rtype: (StateModel, list<StateModel>, list<StateModel>)
        """

        # some distances to make the automaton human readable:
        dist_unit = 50.0
        vertex_distance = 4.0 * dist_unit
        # relative position of the waypoints for edges to dead states:
        way_pos = (- dist_unit, dist_unit)

        # Creating the states for the time steps:
        step_states = []
        for step_nr in range(0, len(self.history.content)):
            name = "V%d" % (step_nr + 1)
            x_pos = vertex_distance * float(step_nr) + dist_unit
            y_pos = dist_unit + (2.0 * vertex_distance)
            state = automaton.createState(name, (x_pos, y_pos), way_pos)
            state.accepting = True
            step_states.append(state)

        # The state corresponding to step 0 is the initial state:
        step_states[0].initial = True


        # Creating the reject-states for the time steps:
        rej_states = []
        for step_nr in range(0, len(self.history.content)):
            if step_nr == 0 and self.history.loop_start != 0:
                # if there is a stem, we do not need a reject state
                # corresponding to time step 0:
                rej_states.append(None)
            else:
                name = "R%d" % (step_nr + 1)
                x_pos = vertex_distance * float(step_nr) + dist_unit
                y_pos = dist_unit + (4.0 * vertex_distance)
                state = automaton.createState(name, (x_pos, y_pos), way_pos)
                rej_states.append(state)

        # Creating the accept-state and the reject-state:
        x_pos = (vertex_distance * float(self.history.length))/2.0 + dist_unit
        y_pos = dist_unit
        acc_state = automaton.createState("accept", (x_pos, y_pos), way_pos)
        acc_state.accepting = True

        return (acc_state, rej_states, step_states)


    def _create_states2(self, automaton):
        """
        Adds all states that are needed in the automaton.

        We need one state for each time step. Additionally, we need one state
        from which all words are accepted and one state from which all words
        are rejected. All states are accepting, except for reject-state. The
        initial state is the state that corresponds to step 0.

        @param automaton: The automaton to add the states to.
        @type automaton: L{Automaton}
        @return: A tuple (acc_state, rej_state, step_states), where:
                  - acc_state is the state from which all words are accepted.
                  - rej_state is the state from which all words are rejected.
                  - step_states are the states for the time steps.
        @rtype: (StateModel, StateModel, list<StateModel>)
        """

        # some distances to make the automaton human readable:
        dist_unit = 50.0
        vertex_distance = 4.0 * dist_unit
        # relative position of the waypoints for edges to dead states:
        way_pos = (- dist_unit, dist_unit)

        # Creating the states for the time steps:
        step_states = []
        for step_nr in range(0, len(self.history.content)):
            name = "V%d" % (step_nr + 1)
            x_pos = vertex_distance * float(step_nr) + dist_unit
            y_pos = dist_unit + (2.0 * vertex_distance)
            state = automaton.createState(name, (x_pos, y_pos), way_pos)
            state.accepting = True
            step_states.append(state)

        # The state corresponding to step 0 is the initial state:
        step_states[0].initial = True

        # Creating the accept-state and the reject-state:
        x_pos = (vertex_distance * float(self.history.length))/2.0 + dist_unit
        y_pos = dist_unit
        acc_state = automaton.createState("accept", (x_pos, y_pos), way_pos)
        acc_state.accepting = True
        y_pos += (4.0 * vertex_distance)
        rej_state = automaton.createState("reject", (x_pos, y_pos), way_pos)

        return (acc_state, rej_state, step_states)

    def _create_edges(self, automaton, acc_state, rej_states, step_states):
        """
        Adds all edges that are needed in the automaton.

        We need one edge from every state for a time step to the state
        for the next time step. These edges are taken if the inputs
        and the outputs correspond to the design intent.
        We need one edge from every state for a time step to the
        accept-state. These edges are taken if the inputs do not correspond to
        the input part of the design intent.
        We need one edge from every state for a time step to a
        reject-state. These edges are taken if the inputs correspond to the
        input part of the design intent but the outputs do not correspond to
        the output part of the design intent.
        We need one edge from every reject state to the next reject state.
        These edges are taken if the inputs do not correspond to the input
        part of the design intent.
        We need one edge from every reject state to the accept state.
        These edges are taken if the inputs do correspond to the input
        part of the design intent.
        Finally, we also need a self loop in the accept-state.

        @param automaton: The automaton to add the states to.
        @type automaton: L{Automaton}
        @param acc_state: The state from which all words are accepted.
        @type acc_state: L{StateModel}
        @param rej_states: The reject states from which words are rejected.
        @type rej_states: list<L{StateModel}>
        @param step_states: The states for the time steps.
        @type step_states: list<L{StateModel}>
        """

        # First we create the self loop:
        true_bdd = BDD.ONE(EditorDD.dd_mgr)
        acc_loop = automaton.createEdge(acc_state, acc_state)
        acc_loop.condition = TransitionConditionModel(true_bdd, "Accept")
        acc_loop.addWaypoint(acc_state.default_waypoint.position)

        # for every step-state:
        for step_nr in range(0, len(self.history.content)):
            values = self.history.content[step_nr].values
            from_state = step_states[step_nr]
            to_state = step_states[self.history.loop_start]
            rej_state = rej_states[self.history.loop_start]
            if step_nr < len(self.history.content) - 1:
                to_state = step_states[step_nr + 1]
                rej_state = rej_states[step_nr + 1]

            # The edge from a step state for signal values that match the trace:
            desired_edge = automaton.createEdge(from_state, to_state)
            desired_cond = TransitionConditionModel()
            desired_cond.name = "D%d" % (step_nr + 1)
            minterm = self._create_minterm_string(values)
            desired_cond.setMintermString(minterm, automaton.variables)
            desired_edge.condition = desired_cond
            if from_state == to_state:
                desired_edge.addWaypoint(from_state.default_waypoint.position)

            # The edge from a step state for signal values that do not match the
            # input part of the trace:
            invalid_input_edge = automaton.createEdge(from_state, acc_state)
            invalid_input_cond = TransitionConditionModel()
            invalid_input_cond.name = "I%d" % (step_nr + 1)
            minterm = self._create_minterm_string_for_inputs(values)
            invalid_input_cond.setMintermString(minterm, automaton.variables)
            invalid_input_cond.bdd = ~(invalid_input_cond.bdd.copy())
            invalid_input_edge.condition = invalid_input_cond

            # The edge from a step state for signal values that match the input
            # part of the but not the output part of the trace:
            undesired_edge = automaton.createEdge(from_state, rej_state)
            rest = true_bdd * (~desired_cond.bdd) * (~invalid_input_cond.bdd)
            undesired_cond = TransitionConditionModel(rest)
            undesired_cond.name = "U%d" % (step_nr + 1)
            undesired_edge.condition = undesired_cond


        # for every reject-state:
        for step_nr in range(0, len(self.history.content)):
            from_state = rej_states[step_nr]
            if not from_state:
                continue
            values = self.history.content[step_nr].values
            to_state = rej_states[self.history.loop_start]
            if step_nr < len(self.history.content) - 1:
                to_state = rej_states[step_nr + 1]


            # The edge from a reject state for signal values that do not match
            # the input part of the trace:
            invalid_input_edge = automaton.createEdge(from_state, acc_state)
            invalid_input_cond = TransitionConditionModel()
            invalid_input_cond.name = "I%d" % (step_nr + 1)
            minterm = self._create_minterm_string_for_inputs(values)
            invalid_input_cond.setMintermString(minterm, automaton.variables)
            invalid_input_cond.bdd = ~(invalid_input_cond.bdd.copy())
            invalid_input_edge.condition = invalid_input_cond

            # The edge from a reject state for all other signal values:
            undesired_edge = automaton.createEdge(from_state, to_state)
            rest = true_bdd * (~invalid_input_cond.bdd)
            undesired_cond = TransitionConditionModel(rest)
            undesired_cond.name = "L%d" % (step_nr + 1)
            undesired_edge.condition = undesired_cond
            if from_state == to_state:
                undesired_edge.addWaypoint(from_state.default_waypoint.position)


    def _create_edges2(self, automaton, acc_state, rej_state, step_states):
        """
        Adds all edges that are needed in the automaton.

        We need one edge from every state for a time step to the state
        for the next time step. These edges are taken if the inputs
        and the outputs correspond to the design intent.
        We need one edge from every state for a time step to the
        accept-state. These edges are taken if the inputs do not correspond to
        the input part of the design intent.
        We need one edge from every state for a time step to the
        reject-state. These edges are taken if the inputs correspond to the
        input part of the design intent but the outputs do not correspond to
        the output part of the design intent.
        We also need a self loop in the accept-state and in the reject-state.

        @param automaton: The automaton to add the states to.
        @type automaton: L{Automaton}
        @param acc_state: The state from which all words are accepted.
        @type acc_state: L{StateModel}
        @param rej_state: The state from which all words are rejected.
        @type rej_state: L{StateModel}
        @param step_states: The states for the time steps.
        @type step_states: list<L{StateModel}>
        """

        # First we create the self loops:
        true_bdd = BDD.ONE(EditorDD.dd_mgr)
        acc_loop = automaton.createEdge(acc_state, acc_state)
        acc_loop.condition = TransitionConditionModel(true_bdd, "Accept")
        acc_loop.addWaypoint(acc_state.default_waypoint.position)
        rej_loop = automaton.createEdge(rej_state, rej_state)
        rej_loop.condition = TransitionConditionModel(true_bdd, "Reject")
        rej_loop.addWaypoint(rej_state.default_waypoint.position)

        # for every step-state:
        for step_nr in range(0, len(self.history.content)):
            values = self.history.content[step_nr].values
            from_state = step_states[step_nr]
            to_state = step_states[self.history.loop_start]
            if step_nr < len(self.history.content) - 1:
                to_state = step_states[step_nr + 1]

            # The edge for signal values that match the trace:
            desired_edge = automaton.createEdge(from_state, to_state)
            desired_cond = TransitionConditionModel()
            desired_cond.name = "D%d" % (step_nr + 1)
            minterm = self._create_minterm_string(values)
            desired_cond.setMintermString(minterm, automaton.variables)
            desired_edge.condition = desired_cond
            if from_state == to_state:
                desired_edge.addWaypoint(from_state.default_waypoint.position)

            # The edge for signal values that do not match the input part of
            # the trace:
            invalid_input_edge = automaton.createEdge(from_state, acc_state)
            invalid_input_cond = TransitionConditionModel()
            invalid_input_cond.name = "I%d" % (step_nr + 1)
            minterm = self._create_minterm_string_for_inputs(values)
            invalid_input_cond.setMintermString(minterm, automaton.variables)
            invalid_input_cond.bdd = ~(invalid_input_cond.bdd.copy())
            invalid_input_edge.condition = invalid_input_cond

            # The edge for signal values that match the input part of the
            # but not the output part of the trace:
            undesired_edge = automaton.createEdge(from_state, rej_state)
            rest = true_bdd * (~desired_cond.bdd) * (~invalid_input_cond.bdd)
            undesired_cond = TransitionConditionModel(rest)
            undesired_cond.name = "U%d" % (step_nr + 1)
            undesired_edge.condition = undesired_cond


    def _create_minterm_string(self, values):
        """
        Creates a minterm string from signal values.

        This method creates a minterm string from the passed signal values. For
        every signal, this string contain one character: 1, 0, or '-', where
        '-' stands for 'don't care'.

        @param values: A dictionary mapping signal names to their values.
        @type values: dict<string, int>
        @return: The minterm string.
        @rtype: string
        """

        string = ""
        for var in self.all_vars:
            if values[var] == 1:
                string += "1"
            elif values[var] == 0:
                string += "0"
            else:
                string += "-"
        return string

    def _create_minterm_string_for_inputs(self, values):
        """
        Creates a minterm string from input values.

        This method creates a minterm string from the passed input values. For
        every input, this string contain one character: 1, 0, or '-', where
        '-' stands for 'don't care'. For every output, the minterm string
        contains a don't care.

        @param values: A dictionary mapping signal names to their values.
        @type values: dict<string, int>
        @return: The minterm string where all outputs are 'don't care'.
        @rtype: string
        """

        string = ""
        for var in self.inputs:
            if values[var] == 1:
                string += "1"
            elif values[var] == 0:
                string += "0"
            else:
                string += "-"
        for var in self.outputs:
            string += "-"
        return string


class PlayEngine(object):
    """
    A base class for the L{NormalPlayEngine} and the L{CounterPlayEngine}.

    This class contains attributes and methods that are used in both, the
    normal play and the counterplay.

    @see: L{NormalPlayEngine}
    @see: L{CounterPlayEngine}
    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, parent, utils, strategy):
        """
        Constructor.

        @param parent: The parent of the play engine. It is notified about
               changes as well as log messages and error messages.
        @type parent: L{GameLogicModel}
        @param utils: A module containing a lot of utility-functions for
               debugging unrealizable specifications.
        @type utils: L{SpecDebugUtils}
        @param strategy: A strategy for the environment or the system.
        @type strategy: L{BDD}
        """

        #: The parent of the play engine.
        #:
        #: It is notified about changes as well as log messages and error
        #: messages.
        #: @type: L{GameLogicModel}
        self.parent = parent

        #: A module containing a lot of utility-functions for debugging
        #: unrealizable specifications.
        #: @type: L{SpecDebugUtils}
        self.utils = utils

        #: A strategy for the environment or the system.
        #: @type: L{BDD}
        self.strategy = strategy

        #: All information to past time steps of the play.
        #: @type: L{PlayHistory}
        self.play_history = PlayHistory(self.utils)

        #: A translator from the play history to sets of trace stripes.
        #: @type: L{HistoryTranslator}
        self.translator = HistoryTranslator(self.play_history)

        #: All restrictions to signal values in the current state.
        #: @type: L{BDD}
        self.current_state = None

        #: User restrictions to signal values for the current state.
        #: @type: L{BDD}
        self.current_user_selection = BDD.ONE(self.utils.dd_mgr)

        #: The current time step (counting starts with 0).
        #: @type: int
        self.current_time_step = 0

        #: A flag that indicates that inputs can be chosen by the user.
        #: @type: bool
        self.inputs_are_editable = False

        #: A flag that indicates that outputs can be chosen by the user.
        #: @type: bool
        self.outputs_are_editable = False


    def start(self):
        """
        Starts the play.

        What this method has to do exactly, depends on the kind of the play.
        Implement this method in a derived class (L{NormalPlayEngine} or
        L{CounterPlayEngine}).
        """

        assert False, "Implement this method in a derived class!"

    def set_user_value_to(self, name, value):
        """
        Sets a certain signal to a certain value.

        This method is called when the user wants to set a certain signal
        in the current time step to a certain value.

        @param name: The name of the signal.
        @type name: string
        @param value: The new value of the signal in the current step (0, 1, or
               None, None means 'don't care'.
        @type value: int
        """

        # Find the variable object corresponding to the passed name:
        var = None
        for current_var in self.utils.in_rel_out_vars:
            if current_var.name == name:
                var = current_var
        assert(var != None)

        # Remove all restrictions on the signal first:
        user_selection = self.current_user_selection.copy().exists(var.ns)

        # Set the value:
        if value == 1:
            user_selection *= var.ns
        elif value == 0:
            user_selection *= ~var.ns

        if (user_selection * self.current_state).isZero():
            msg = "%s = %d is not allowed " % (name, value)
            msg += "in the current time step of the play."
            self.error(msg)
        else:
            self.current_user_selection = user_selection
            val = "'don't care'"
            if value != None:
                val = "%d" % value
            self.log("%s set to %s." % (name, val), GameLogModel.TAG_OP)
            # The following call also notifies about the change:
            self._add_current_state_to_history()


    def add_user_selection_bdd(self, bdd):
        """
        Adds restrictions to the signal values.

        This method is called when the user wants to add restrictions to
        signal values in the current time step. The restrictions are assumed
        to be contained in the next-variables of the passed bdd.

        @param bdd: The restrictions to signal values in the current time step.
        @type bdd: L{BDD}
        """

        new_user_selection = self.current_user_selection.copy() * bdd
        if (new_user_selection * self.current_state).isZero():
            msg = "These restrictions to signal values are not allowed in the "
            msg += "current time step of the play."
            self.error(msg)
        else:
            self.current_user_selection = new_user_selection
            msg = "Added the selected edge in the automaton as an additional "
            msg += "restrition for the signals in the current step."
            self.log(msg, GameLogModel.TAG_OP)
            # The following call also notifies about the change:
            self._add_current_state_to_history()

    def start_next_time_step(self):
        """
        Starts a new time step.

        What this method has to do exactly, depends on the kind of the play.
        Implement this method in a derived class (L{NormalPlayEngine} or
        L{CounterPlayEngine}).
        """

        assert False, "Implement this method in a derived class!"

    def clear_current_user_selection(self):
        """
        Clears the current user selection.
        """

        if self.current_user_selection.isNotZero():
            self.current_user_selection = BDD.ONE(self.utils.dd_mgr)
            self._add_current_state_to_history()
        self.log("Current user selection cleared.", GameLogModel.TAG_OP)

    def previous_time_step(self):
        """
        Goes one time step back.

        What this method has to do exactly, depends on the kind of the play.
        Implement this method in a derived class (L{NormalPlayEngine} or
        L{CounterPlayEngine}).
        """

        assert False, "Implement this method in a derived class!"

    def put_into_loop(self, step):
        """
        Puts a certain time step into the infinite loop.

        If the step is already in the loop, nothing is done at all.

        @param step: The time step to put into the loop (counting starts
               with 0).
        @type step: int
        """

        if self.play_history.loop_start == None or \
           self.play_history.loop_start > step:
            # if the step is not already in the loop:
            self.play_history.loop_start = step
            msg = "Step %d is now part of the infinite loop." % (step+1)
            self.log(msg, GameLogModel.TAG_OP)
            self.notify_change()

    def remove_from_loop(self, step):
        """
        Removes a certain time step from the infinite loop.

        If the step was the last step in the loop, the loop is completely
        removed.

        @param step: The time step to remove from the loop (counting starts
               with 0).
        @type step: int
        """

        if self.play_history.loop_start == None or \
           self.play_history.loop_start > step:
            # The step is not in the loop:
            return

        if step + 1 == self.play_history.full_length:
            # The step was the last step in the loop:
            self.play_history.loop_start = None
        else:
            # Otherwise, the loop starts at the next step:
            self.play_history.loop_start = step + 1

        msg = "Step %d is now part of the finite stem again." % (step+1)
        self.log(msg, GameLogModel.TAG_OP)
        self.notify_change()

    def get_history_as_stripes(self):
        """
        Returns the play history as a set of trace stripes.

        This method transforms the play history into a set of trace stripes.
        These trace stripes can then be displayed by the L{TraceModel}.

        @return: The play history as a set of trace stripes.
        @rtype: L{StripeContainer}
        """

        self.translator.compute(self.current_time_step)
        return self.translator.copy()


    def done(self):
        """
        Finishes the play.

        The play is analyzed in order to find out the winner.
        What this method has to do exactly, depends on the kind of the play.
        Implement this method in a derived class (L{NormalPlayEngine} or
        L{CounterPlayEngine}).
        """

        assert False, "Implement this method in a derived class!"



    def notify_change(self):
        """
        Notifies the parent, that something changed in the play.

        This will then cause the views to be updated to the new state of the
        play.
        """
        self.parent.play_description_changed()


    def log(self, msg, tag=None):
        """
        Logs some message.

        This method writes a log message to the observable property log_msg.
        This triggers an update of the GameLog. The tag is optional. It tells
        the GameLog which kind of log message it is.

        @see: GameLogModel

        @param msg: An arbitrary log message.
        @type msg: string
        @param tag: An optional tag.
        @type tag: string
        """

        self.parent.log(msg, tag)

    def error(self, msg):
        """
        Displays an error message.

        This method writes a log message to the observable property error_msg.
        A popup window is shown with the according message.

        @param msg: An arbitrary error message.
        @type msg: string
        """

        self.parent.error(msg)

    def _can_be_played(self):
        """
        Checks if a game can be played at all.

        If the initial state is empty, or if the safety constraints are not
        fulfilled in any state, or if the safety constraints are not
        fulfilled in the initial state, we cannot play a game. An according
        error message is printed in these cases.

        @return: True if a game can be played, False otherwise.
        @rtype bool
        """

        no_game = " We cannot play the game."
        if self.utils.env_trans.isZero():
            msg = "The safety constraints of the environment cannot be "
            msg += "fulfilled in any state."
            self.error(msg + no_game)
            return False
        if self.utils.sys_trans.isZero():
            msg = "The safety constraints of the system cannot be "
            msg += "fulfilled in any state."
            self.error(msg + no_game)
            return False
        if self.utils.trans.isZero():
            msg = "The safety constraints cannot be fulfilled in any state."
            self.error(msg + no_game)
            return False
        if self.utils.env_init.isZero():
            msg = "The initial condition of the environment contains a "
            msg += "contradiction."
            self.error(msg + no_game)
            return False
        if self.utils.sys_init.isZero():
            msg = "The initial condition of the system contains a "
            msg += "contradiction."
            self.error(msg + no_game)
            return False
        if self.utils.init.isZero():
            msg = "The initial condition contains a contradiction."
            self.error(msg + no_game)
            return False
        if (self.utils.trans * self.utils.init).isZero():
            msg = "The safety constraints are not fulfilled in the initial "
            msg += "state."
            self.error(msg + no_game)
            return False
        return True

    def _add_current_state_to_history(self, chosen = None):
        """
        Adds the current state to the play history.

        This method adds the current state of the play together with the current
        user selection and arbitrarily chosen values to the history at the step
        self.current_time_step. The parent is notified that something changed
        in the play.

        @param chosen: Signals values that were arbitrarily chosen.
        @type chosen: L{BDD}
        """

        if chosen == None:
            chosen = BDD.ONE(self.utils.dd_mgr)
        entry = self.play_history.create_entry(self.current_state,
                                               self.current_user_selection,
                                               chosen)
        self.play_history.set_entry(self.current_time_step, entry)
        self.notify_change()

    def _fix_all(self, vars_to_fix, chosen = None):
        """
        Selects concrete values for the passed variables.

        This method selects concrete values for the passed variables whenever
        there is some choice. It considers all restrictions on signal values
        that are stored in the play engine as well as all restrictions on
        signal values in the passed bdd.

        @param vars_to_fix: The variables to choose values for.
        @type vars_to_fix: list<L{Variable}>
        @param chosen: Signal values that were already chosen before.
        @type chosen: L{BDD}
        @return: A tuple (chosen, product), where:
                  - chosen contains the actually chosen signal values.
                  - product contains all restrictions on signal values.
        @rtype: (L{BDD}, L{BDD})
        """

        if not chosen:
            chosen = BDD.ONE(self.utils.dd_mgr)
        fixed = self.current_state * self.current_user_selection
        product = fixed * chosen
        for var in vars_to_fix:
            (can_be_1, can_be_0) = self.utils.get_val(product, var, True)
            if can_be_1 and can_be_0:
                chosen *= var.ns
                product = fixed * chosen
        return (chosen, product)


    def _load_previous_step_from_history(self):
        """
        Restores the previous time step as current time step.

        This method takes the current time step out of the history and stores
        the last state before the current state as new current state.
        """

        if self.current_time_step <= 0:
            self.error("We are already in the initial state.")
            return

        # removing the current time step from the history:
        self.play_history.remove_time_step(self.current_time_step)
        self.current_time_step -= 1

        # some aliases to keep the code lines short and readable:
        history = self.play_history
        step = self.current_time_step
        utils = self.utils

        # restoring the user selection of the previous step:
        user_sel = history.get_entry(step).user_selection_bdd
        self.current_user_selection = utils.swap_present_next(user_sel)

        if step == 0:
            # If we are in step 0, we have to take the initial state:
            self.current_state = utils.swap_present_next(utils.init_ix_jx)
            self.start()
            return

        # otherwise we restore the previous state:
        self.current_state = history.get_entry(step-1).product_bdd

    def _can_be_finished(self):
        """
        Checks if the play can be finished.

        This method checks if the play can be finished. If not, an according
        error message is printed.

        @return: True if the play can be finished and False otherwise.
        @rtype: bool
        """

        if self.play_history.loop_start == None:
            self.error("You have not specified any loop yet.")
            return False

        if self.play_history.full_length != self.current_time_step + 1:
            self.error("Play to the end first.")
            return False
        return True


    def _loop_allowed(self):
        """
        Checks if the loop specified by the user is allowed.

        This method checks if the loop specified by the user is allowed
        according to the safety requirements. If not, an according error
        message is printed.

        @return: True if the loop is allowed and False otherwise.
        @rtype: bool
        """

        # some aliases to keep the code lines short and readable:
        loop_start = self.play_history.loop_start
        loop_end = self.current_time_step
        loop_start_bdd = self.play_history.get_entry(loop_start).product_bdd
        loop_start_bdd = self.utils.swap_present_next(loop_start_bdd)
        loop_end_bdd = self.play_history.get_entry(loop_end).product_bdd

        # checking for conformance with safety requirements:
        if (loop_end_bdd * self.utils.env_trans * loop_start_bdd).isZero():
            msg = "Step %d cannot be a successor of step " % (loop_start + 1)
            msg += "%d. This would violate safety assumptions." % (loop_end+1)
            self.error(msg)
            return False
        if (loop_end_bdd * self.utils.sys_trans * loop_start_bdd).isZero():
            msg = "Step %d cannot be a successor of step " % (loop_start + 1)
            msg += "%d. This would violate safety guarantees." % (loop_end+1)
            self.error(msg)
            return False
        return True

    def _loop_conforms_to_strategy(self):
        """
        Checks if the loop conforms to the strategy.

        This method checks if the transition from the last step of the loop to
        the first step of the loop is conforming to the strategy. All other
        state transitions conform to the strategy anyway.

        @return: True if the loop conforms to the strategy and False otherwise.
        @rtype: bool
        """

        # some aliases to keep the code lines short and readable:
        loop_start = self.play_history.loop_start
        loop_end = self.current_time_step
        loop_start_bdd = self.play_history.get_entry(loop_start).product_bdd
        loop_start_bdd = self.utils.swap_present_next(loop_start_bdd)
        loop_end_bdd = self.play_history.get_entry(loop_end).product_bdd

        # checking for conformance:
        return (loop_end_bdd * self.strategy * loop_start_bdd).isNotZero()

    def _compute_win_lose_evidence(self):
        """
        Computes an evidence that tells you who has one the play.

        @return: An evidence that tells you who has one the play.
        @rtype: L{WinLoseEvidence}
        """

        sys_fair_in_loop = self._fair_in_loop(self.utils.guarantees)
        env_fair_in_loop = self._fair_in_loop(self.utils.assumptions)
        evidence = WinLoseEvidence(sys_fair_in_loop, env_fair_in_loop)
        return evidence

    def _fair_in_loop(self, fair_conditions):
        """
        Finds the fairness conditions that are fulfilled in the loop.

        This method finds out, which fairness conditions are fulfilled in
        which time steps of the infinite loop. This information is returned
        as a list of lists. The outer list iterates of the fairness conditions.
        The inner list contains the time steps (counting starts with 0) in
        which the fairness condition is fulfilled.

        @param fair_conditions: A list of fairness conditions.
        @type fair_conditions: list<L{BDD}>
        @return: The fairness conditions that are fulfilled in the loop as a
                 list of lists. The outer list iterates of the fairness
                 conditions. The inner list contains the time steps (counting
                 starts with 0) in which the fairness condition is fulfilled.
        @rtype: list<list<int>>
        """

        loop_start = self.play_history.loop_start
        loop_end = self.current_time_step

        fair_fulfilled_in_steps = []
        for fair in fair_conditions:
            fair_fulfilled_in_steps.append([])
            for step in range(loop_start, loop_end + 1):
                step_bdd = self.play_history.get_entry(step).product_bdd
                if (step_bdd * fair).isNotZero():
                    fair_fulfilled_in_steps[-1].append(step)

        return fair_fulfilled_in_steps


class NormalPlayEngine(PlayEngine):
    """
    Implements a normal game.

    This class implements a game where the user is in the role of the
    environment and the computer is in the role of the system. Hence, in every
    time step, the user first chooses inputs and the system then chooses
    outputs. The play engine enforces the safety constraints for both players.
    Hence, the play is won for the user (in the role of the environment) if she
    manages to fulfill all fairness conditions of the environment infinetly
    often, while the computer does not fulfill all fairness conditions of the
    system infinetly often. In this case, all assumptions are fulfilled but
    not all guarantees. The play is won for the computer otherwise.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, parent, utils, strategy, win):
        """
        Constructor.

        @param parent: The parent of the play engine. It is notified about
               changes as well as log messages and error messages.
        @type parent: L{GameLogicModel}
        @param utils: A module containing a lot of utility-functions for
               debugging unrealizable specifications.
        @type utils: L{SpecDebugUtils}
        @param strategy: A strategy for the environment or the system.
        @type strategy: L{BDD}
        @param win: The winning region for the system.
        @type win: L{BDD}
        """

        PlayEngine.__init__(self, parent, utils, strategy)

        # For the normal play we need a special translator that also
        # translates the jx variables used by the strategy:
        self.translator = PlayHistoryTranslator(self.play_history)

        # In the normal play, the inputs are editable by the user, but the
        # outputs are not:
        self.inputs_are_editable = True
        self.outputs_are_editable = False

        #: The winning region for the system.
        #: @type: L{BDD}
        self.win = win


    def start(self):
        """
        Starts the normal play.

        This method starts a play where the user is in the role of the
        environment and the computer is in the role of the system. The initial
        state is added to the history. Nothing more happens.
        """

        if not self._can_be_played():
            # If the initial state or the transition relation are Zero we
            # cannot play a game. We set the current_user_selection to Zero
            # so that the user cannot do anything:
            self.current_user_selection = BDD.ZERO(self.utils.dd_mgr)

        self.current_state = self.utils.swap_present_next(self.utils.init_ix_jx)
        self.log("We are now in the initial state.", GameLogModel.TAG_OP)

        # The following call also notifies about the change:
        self._add_current_state_to_history()

    def add_user_selection_bdd(self, bdd):
        """
        Adds restrictions to the signal values.

        This method is called when the user wants to add restrictions to
        signal values in the current time step. The restrictions are assumed
        to be contained in the next-variables of the passed bdd.
        We only let the user define values of the inputs. The outputs are
        chosen by the computer, the user must not be able to influence them.

        @param bdd: The restrictions to signal values in the current time step.
        @type bdd: L{BDD}
        """

        bdd = self.utils.keep_only_next_inputs(bdd)
        super(NormalPlayEngine, self).add_user_selection_bdd(bdd)

    def start_next_time_step(self):
        """
        Starts a new time step.

        This method starts a new time step. If not all inputs were chosen by
        the user, we arbitrarily choose some values. Then the outputs are
        chosen according to the strategy. The final values of the signals are
        written to the history and a new time step is started. All possible
        signal values in this new time step are computed.
        """

        if self.current_time_step == 0:
            # if we are in time step 0, and the specification allows more than
            # one initial state, we have to choose such initial outputs that
            # we can start from a state in the winning region of the system.
            self.current_state *= self.utils.swap_present_next(self.win)

        # Fix all inputs, that still can be chosen arbitrarily:
        (chosen, product) = self._fix_all(self.utils.input_vars)

        if chosen.isNotOne():
            msg = "You did not fix all inputs - I fixed them for you."
            self.log(msg, GameLogModel.TAG_OP)

        # Fix the outputs that can be chosen arbitrarily:
        (chosen, product) = self._fix_all(self.utils.relevant_out_vars, chosen)

        assert product.isNotZero()
        
        # Add the final values of the signals to the history (also notifies
        # about the change):
        self._add_current_state_to_history(chosen)

        # Compute all possible next states:
        self.current_time_step += 1
        state = self.utils.swap_present_next(product)
        self.current_state = self.utils.keep_only_present(state)
        # The strategy is added here too, so that the user can see the
        # influence of the chosen inputs on the outputs:
        self.current_state *= self.strategy
        assert self.current_state.isNotZero(), "No strategy for this state!"
        self.current_user_selection = BDD.ONE(self.utils.dd_mgr)

        msg = "I selected output values for step %d. " % self.current_time_step
        msg += "We are now in step %d." % (self.current_time_step + 1)
        self.log(msg, GameLogModel.TAG_OP)

        # Add the possible values of the signals in the new step to the history
        # (also notifies about the change):
        self._add_current_state_to_history()

    def previous_time_step(self):
        """
        Goes one time step back.

        The time step before the current state is loaded into the current
        state of the play. The current time step is removed from the history.
        """

        self._load_previous_step_from_history()
        if self.current_time_step > 0:
            # For all time steps except the intial state, the strategy is added
            # as an additional restriction to the (output) signal values.
            # This allows the user to see the influence of the chosen inputs
            # on the outputs:
            self.current_state *= self.strategy
            self._add_current_state_to_history()

        msg = "We are now in step %d again." % (self.current_time_step + 1)
        self.log(msg, GameLogModel.TAG_OP)

    def done(self):
        """
        Finishes the play.

        If the play cannot be finished (i.e., because the user has not yet
        defined an infinite loop) an according error message is printed. If the
        user has not yet set all inputs values for the last step, the computer
        sets them for the user. Output values for the last step are selected
        according to the strategy. If the loop is not allowed (i.e. it violates
        safety constraints), we print some error message and abort. If the
        transition from the last step of the loop to the first step of the loop
        does not conform to the strategy, we should abort too. However, some
        plays that do not conform to the strategy are won by the system too.
        In this case we allow the loop and print a warning. Finally, the play
        is analyzed in order to find out the winner. Some explanation to this
        verdict is logged.
        """

        if not self._can_be_finished():
            return

        # Fix all inputs, that still can be chosen arbitrarily:
        (chosen, product) = self._fix_all(self.utils.input_vars)

        if chosen.isNotOne():
            msg = "You did not fix all inputs - I fixed them for you."
            self.log(msg, GameLogModel.TAG_OP)

        # Fix the outputs that can be chosen arbitrarily:
        (chosen, product) = self._fix_all(self.utils.relevant_out_vars, chosen)

        m = "I selected output values for step %d." % (self.current_time_step+1)
        self.log(m, GameLogModel.TAG_OP)


        # Add the final values of the signals to the history (also notifies
        # about the change):
        self._add_current_state_to_history(chosen)

        # If the loop is not allowed (i.e. it violates safety constraints), we
        # print some error message and abort:
        if not self._loop_allowed():
            return

        # some aliases to keep the code lines short and readable:
        loop_start = self.play_history.loop_start
        loop_end = self.current_time_step

        # Checking which player has won:
        evidence = self._compute_win_lose_evidence()
        conforms_to_strategy = self._loop_conforms_to_strategy()
        assert((not conforms_to_strategy) or evidence.sys_won)

        if (not evidence.sys_won) and (not conforms_to_strategy):
            msg = "This loop is allowed, but I would choose outputs in step "
            msg += "%d, which are different from the outputs " % (loop_end + 2)
            msg += "I chose in step %d. " % (loop_start + 1)
            msg += "Play one step further to see what I do and respond to it."
            self.error(msg)
            return

        elif evidence.sys_won and (not conforms_to_strategy):
            msg = "I would have done something different in step "
            msg += "%d following my strategy, but I also "% (loop_end + 2)
            msg += "fulfill the specification this way."
            self.log(msg, GameLogModel.TAG_RES)
        elif evidence.sys_won and conforms_to_strategy:
            self.log("I fulfill the specification!", GameLogModel.TAG_RES)

        msg = "Why? I can tell you:\n"
        msg += evidence.to_string()
        self.log(msg, GameLogModel.TAG_RES)


class CounterPlayEngine(PlayEngine):
    """
    Implements a countergame.

    This class implements a game where the user is in the role of the
    system and the computer is in the role of the environment. Hence, in every
    time step, the computer first chooses inputs and the user then chooses
    outputs. The play engine enforces the safety constraints for both players.
    Hence, the play is won for the user (in the role of the system) if she
    manages to fulfill all fairness conditions of the system infinetly
    often, or if the computer does not fulfill all fairness conditions of the
    environment infinetly often. The play is won for the computer otherwise.

    A counterplay can be used to understand the cause of unrealizability. The
    environment uses a counterstrategy, which is a winning strategy for the
    environment. Hence the user has no chance to fulfill all guarantees given
    the inputs provided by the counterstrategy. While losing play after play
    the user will find out where the specification is too restrictive to be
    realizable.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, parent, utils, strategy, z_array = None):
        """
        Constructor.

        @param parent: The parent of the play engine. It is notified about
               changes as well as log messages and error messages.
        @type parent: L{GameLogicModel}
        @param utils: A module containing a lot of utility-functions for
               debugging unrealizable specifications.
        @type utils: L{SpecDebugUtils}
        @param strategy: A strategy for the environment or the system.
        @type strategy: L{BDD}
        @param z_array: z_array[a] contains the intermediate results of the
               fixpoint computation in the variable Z of the computation of
               the winning region for the environment. 'a' counts the
               iterations of the fixpoint computation in Z. It is used to
               figure out how often the value of jx might still change in the
               future of the play. (If the play is in z_array[a], jx might
               change at most a-1 times.)
        @type z_array: list<L{BDD}>
        """

        PlayEngine.__init__(self, parent, utils, strategy)

        # For the counter play we need a special translator that also
        # translates the ix- and jx-variables used by the strategy. This
        # translator is also able to handle countertraces:
        self.translator = CounterplayHistoryTranslator(self.play_history)

        # In the counterplay, the outputs are editable by the user, but the
        # inputs are not.
        self.inputs_are_editable = False
        self.outputs_are_editable = True

        # The z_array can be seen as a set of 'onion rings' around z_array[1].
        # For every state of the play we want to know in which onion ring we
        # are. This functionality is provided by the play history:
        self.play_history.onion_rings = z_array

    def start(self):
        """
        Starts the counterplay.

        The counterplay starts in the initial state (loaded in the base class).
        If some of the initial input values are not determined, we choose them.
        """

        utils = self.utils # just to avoid long lines

        self.current_state = self.utils.swap_present_next(self.utils.init_ix_jx)
        if(self.current_state.isZero()):
            self.current_state = utils.swap_present_next(utils.env_init_ix_jx)
            self.current_user_selection = BDD.ZERO(self.utils.dd_mgr)
            self._add_current_state_to_history()
            msg = "You cannot find initial outputs that fulfill all safety"
            msg += "constraints."
            self.error(msg)
            print "return"
            return


        # Choose input values if not all input are specified in the
        # initial state:
        for var in self.utils.input_vars:
            (x, self.current_state) = self.utils.choose_val(self.current_state,
                                                            var, True)

        self.log("We are now in the initial state.", GameLogModel.TAG_OP)

        # The following call also notifies about the change:
        self._add_current_state_to_history()

    def start_next_time_step(self):
        """
        Starts a new time step.

        This method starts a new time step. If not all outputs were chosen by
        the user, we arbitrarily choose some values. The final values of the
        signals are written to the history and a new time step is started.
        Then the next inputs are chosen according to the counterstrategy or
        the countertrace (if available). All possible signal values in this
        new time step are finally computed.
        """

        if self.current_user_selection.isZero():
            msg = "I can't choose values for you because you can't do anything "
            msg += "to meet all safety constraints. Go back a (few) step(s)."
            self.error(msg)
            return

        # Fix all outputs, that still can be chosen arbitrarily:
        (chosen, product) = self._fix_all(self.utils.relevant_out_vars)

        if chosen.isNotOne():
            msg = "You did not fix all outputs - I fixed them for you."
            self.log(msg, GameLogModel.TAG_OP)

        assert product.isNotZero()

        # Add the final values of the signals to the history (also notifies
        # about the change):
        self._add_current_state_to_history(chosen)


        # Start the next time step:
        self.current_time_step += 1
        state = self.utils.swap_present_next(product)
        self.current_state = self.utils.keep_only_present(state)
        self.current_user_selection = BDD.ONE(self.utils.dd_mgr)

        # Choose inputs and compute possible next states:
        self._choose_inputs()
        assert self.current_state.isNotZero(), "No strategy for this state!"

        if (self.current_state * self.utils.sys_trans).isZero():
            # If the safety constraints of the system do not allow any values
            # for the outputs, we cannot add these constraints to the
            # current state (as we could not display the current state then).
            # Hence we set the current_user_selection to Zero to remember that
            # the user cannot do anything:
            self.current_user_selection = BDD.ZERO(self.utils.dd_mgr)
            msg = "You can't do anything now to meet all safety constraints. "
            msg += "Go back a (few) step(s)."
            self.error(msg)

        else:
            self.current_state *= self.utils.sys_trans

        msg = "We are now in step %d. " % (self.current_time_step + 1)
        msg += "I already selected input values for this step. "
        self.log(msg, GameLogModel.TAG_OP)

        # Add the possible values of the signals in the new step to the history
        # (also notifies about the change):
        self._add_current_state_to_history()


    def previous_time_step(self):
        """
        Goes one time step back.

        The time step before the current state is loaded into the current
        state of the play. The current time step is removed from the history.
        """

        self._load_previous_step_from_history()
        if self.current_time_step > 0:
            # For all time steps except for the intial state, the next inputs
            # have to be computed. All possible states are computed by adding
            # the restrictions on the outputs again:
            self._choose_inputs()
            self.current_state *= self.utils.sys_trans
            self._add_current_state_to_history()

        msg = "We are now in step %d again." % (self.current_time_step + 1)
        self.log(msg, GameLogModel.TAG_OP)

    def done(self):
        """
        Finishes the play.

        If the play cannot be finished (i.e., because the user has not yet
        defined an infinite loop) an according error message is printed. If the
        user has not yet set all output values for the last step, the computer
        sets them for the user. If the loop is not allowed (i.e. it violates
        safety constraints), we print some error message and abort. If the
        transition from the last step of the loop to the first step of the loop
        does not conform to the counterstrategy, we should abort too. However,
        some plays that do not conform to the counterstrategy are won by the
        environment too. In this case we allow the loop and print a warning.
        Finally, the play is analyzed in order to find out the winner. Some
        explanation to this verdict is logged.
        """

        if not self._can_be_finished():
            return

        if self.current_user_selection.isZero():
            msg = "I can't choose values for you because you can't do anything "
            msg += "to meet all safety constraints. Go back a (few) step(s)."
            self.error(msg)
            return

        # Fix all outputs, that still can be chosen arbitrarily:
        (chosen, product) = self._fix_all(self.utils.relevant_out_vars)

        if chosen.isNotOne():
            msg = "You did not fix all outputs - I fixed them for you."
            self.log(msg, GameLogModel.TAG_OP)

        # Add the final values of the signals to the history (also notifies
        # about the change):
        self._add_current_state_to_history(chosen)

        # If the loop is not allowed (i.e. it violates safety constraints), we
        # print some error message and abort:
        if not self._loop_allowed():
            return

        # some aliases to keep the code lines short and readable:
        loop_start = self.play_history.loop_start
        loop_end = self.current_time_step

        # Checking which player has won:
        evidence = self._compute_win_lose_evidence()
        conforms_to_strategy = self._loop_conforms_to_strategy()
        assert((not conforms_to_strategy) or evidence.env_won)

        if (not evidence.env_won) and (not conforms_to_strategy):
            msg = "This loop is allowed, but I would choose inputs in step "
            msg += "%d, which are different from the inputs " % (loop_end + 2)
            msg += "I chose in step %d. " % (loop_start+1)
            msg += "Play one step further to see what I do and respond to it."
            self.error(msg)
            return

        elif evidence.env_won and (not conforms_to_strategy):
            msg = "I would have done something different in step "
            msg += "%d following my strategy, but you also "% (loop_end + 2)
            msg += "lose this way."
            self.log(msg, GameLogModel.TAG_RES)
        elif evidence.env_won and conforms_to_strategy:
            self.log("You lose!", GameLogModel.TAG_RES)

        msg = "Why? I can tell you:\n"
        msg += evidence.to_string()
        self.log(msg, GameLogModel.TAG_RES)

    def _choose_inputs(self):
        """
        Chooses concrete next inputs.

        This method chooses concrete next inputs according to the
        counterstrategy or according to the countertrace if one is available.
        """

        next_input = self.utils.get_next_inputs(self.current_state,
                                                self.current_time_step - 1,
                                                self.strategy,
                                                self.play_history.trace)

        # Choose the next jx variables (rho2 may allow more than one):
        for jx_var in self.utils.jx_variables:
            (val, next_input) = self.utils.choose_val(next_input, jx_var, True)

        self.current_state *= next_input


class PlayHistory(object):
    """
    The history of states in the play.

    This class stores all information to the different time steps in a play.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, utils):
        """
        Constructor.

        @param utils: A module containing a lot of utility-functions for
               debugging unrealizable specifications.
        @type utils: L{SpecDebugUtils}
        """

        #: A module containing a lot of utility-functions for debugging
        #: unrealizable specifications.
        #: @type: L{SpecDebugUtils}
        self.utils = utils

        #: A countertrace if one could be found.
        #: @type: L{InfiniteTraceOfBdds}
        self.trace = None

        #: A list of 'onion rings'.
        #:
        #: Each 'onion ring' represents a set of states. If this attribute
        #: is not None, we include the onion ring of each state of the play
        #: in the traces.
        #: @type: list<L{BDD}>
        self.onion_rings = None

        #: A graph summarizing all possible plays.
        #: @type: list<L{GraphNode}>
        self.graph = None

        #: All information to every time step in the play.
        #: @type: list<L{PlayHistoryEntry}>
        self.content = []

        #: The time step where the infinite loop starts.
        #:
        #: Counting starts with 0.
        #: @type: int
        self.loop_start = None

        #: All information to time steps that lie in the future.
        #:
        #: If a countertrace was found, we might know signal values for time
        #: steps that were not yet reached in the play.
        #: @type: list<L{PlayHistoryEntry}>
        self.future = []

        #: The time step where the infinite loop in the future starts.
        #:
        #: If a countertrace was found, we might know a loop with time
        #: steps that were not yet reached in the play. Counting starts with 0.
        #: @type: int
        self.future_loop_start = None

    def set_entry(self, time_step, entry):
        """
        Stores an entry in the history.

        @param time_step: The time step under which the entry should be stored
               (counting starts with 0).
        @type time_step: int
        @param entry: The entry to be stored.
        @type entry: L{PlayHistoryEntry}
        """

        while time_step >= self.length:
            self.content.append(None)
        self.content[time_step] = entry

    def get_entry(self, time_step):
        """
        Returns the entry to a certain time step.

        @param time_step: The desired time step (counting starts with 0).
        @type time_step: int
        @return: The entry in this time step.
        @rtype: L{PlayHistoryEntry}
        """

        assert(time_step < self.full_length)
        if time_step < self.length:
            return self.content[time_step]
        return self.future[time_step - self.length]

    def create_entry(self, restrictions, user_selection, chosen, next = True):
        """
        Creates a new PlayHistoryEntry.

        This method creates a new PlayHistoryEntry from the bdds stored in the
        play engine. The entry is not stored in the history, it is just
        returned.

        @param restrictions: All restrictions to signal values due to safety
               properties of the specification.
        @type restrictions: L{BDD}
        @param user_selection: All restrictions to signal values due to user
               input.
        @type user_selection: L{BDD}
        @param chosen: All restrictions to signal values that were
               chosen arbitrarily.
        @type chosen: L{BDD}
        @param next: True if the information is in the next-variables of the
               BDDs and False if the information is in the present-variables.
        @type next: bool

        """

        # Keep only the information we need in the bdds:
        if next:
            restrictions = self.utils.swap_present_next(restrictions)
            user_selection = self.utils.swap_present_next(user_selection)
            chosen = self.utils.swap_present_next(chosen)
        restrictions = self.utils.keep_only_present(restrictions)
        user_selection = self.utils.keep_only_present(user_selection)
        chosen = self.utils.keep_only_present(chosen)

        # Creating the entry:
        entry = PlayHistoryEntry()
        entry.state_bdd = restrictions
        entry.user_selection_bdd = user_selection
        entry.chosen_bdd = chosen
        product = entry.product_bdd

        # if the user cannot do anything to meet all safety constraints we
        # want to be able to display at least the inputs for this step:
        if user_selection.isZero():
            product = restrictions * chosen

        entry.causes = self._get_causes(restrictions, user_selection)
        entry.values = self._get_values(product)
        entry.state_name = self._find_state_in_graph(product)
        if self.onion_rings:
            val = self.utils.how_often_may_jx_change(product, self.onion_rings)
            entry.onion_ring = val
        jx_vars = self.utils.jx_variables
        ix_vars = self.utils.ix_variables
        if jx_vars != None and len(jx_vars) > 0:
            v = self.utils._get_decimal_value_of_ix_jx(product, jx_vars, False)
            entry.decimal_jx = v
        if ix_vars != None and len(ix_vars) > 0:
            v = self.utils._get_decimal_value_of_ix_jx(product, ix_vars, False)
            entry.decimal_ix = v
        return entry


    def remove_time_step(self, time_step):
        """
        Removes a time step from the history.

        @param time_step: The time step to remove (counting starts with 0).
        @type time_step: int
        """

        assert(time_step < self.length)
        self.content.pop(time_step)

    def get_length(self):
        """
        Returns the length of the history (excluding future).

        @return: The length of the history (excluding future).
        @rtype: int
        """

        return len(self.content)

    #: The length of the history (excluding future).
    #: @type: int
    length = property(get_length)

    def get_full_length(self):
        """
        Returns the length of the history including future.

        @return: The length of the history including future.
        @rtype: int
        """
        return len(self.content) + len(self.future)

    #: The length of the history including future.
    #: @type: int
    full_length = property(get_full_length)

    def update_future(self):
        """
        Updates the information to states that lie in the future.

        This method updates the information to states that were not yet reached
        in the play. If a countertrace was found, we might know signal values
        for such time steps.
        """

        if not self.trace:
            return

        self.future = []
        # The countertrace is expanded to have at least the length of the play
        # played so far:
        length_of_finite = self.trace.stem_length
        length = length_of_finite + self.trace.loop_length
        while(length < self.length):
            length_of_finite += self.trace.loop_length
            length +=  self.trace.loop_length

        # For every step in the future:
        for step_count in range(self.length, length):
            # we create an entry from the values defined by the trace:
            entry = PlayHistoryEntry()
            entry.state_bdd = self.trace.get_bdd_to_step(step_count)
            entry.user_selection_bdd = BDD.ONE(self.utils.dd_mgr)
            entry.chosen_bdd = BDD.ONE(self.utils.dd_mgr)
            entry.values = self._get_values(entry.state_bdd)
            entry.causes = self._get_causes(entry.state_bdd)
            self.future.append(entry)
        self.future_loop_start = length_of_finite

    def _get_values(self, bdd):
        """
        Returns the values for all signals in a given BDD.

        This method returns the values for all signals in a given BDD. The
        information is assumed to be in the present-variables of the bdd.

        @param bdd: The bdd containing the signal values.
        @type bdd: L{BDD}
        @return: A dictionary mapping signal names to their values (0, 1, or
                 None, None means 'don't care').
        @rtype: dict<string, int>
        """

        values =  {}
        for var in self.utils.in_rel_out_vars:
            value = None
            (can_be_1, can_be_0) = self.utils.get_val(bdd, var, False)
            if can_be_1 and (not can_be_0):
                value = 1
            elif (not can_be_1) and can_be_0:
                value = 0
            values[var.name] = value
        return values

    def _get_causes(self, restrictions, user_selection = None):
        """
        Returns the standard value causes.

        This method returns the standard value causes for all signals given
        the bdds stored in the play engine. The information is assumed to be
        in the present-variables of the bdd. Four causes are distinguished:
         - USER_SELECTION: if the value was directly chosen by the user,
         - CONSEQUENCE_OF_USER_SELECTION: if some choice of the user also fixed
           this signal,
         - NO_OTHER_CHOICE: if safety constraints of the spec did not allow
           other values for the signal,
         - CHOSEN_ARBITRARY: if any value was allowed for the signal.

        @param restrictions: All restrictions to signal values due to safety
               properties of the specification.
        @type restrictions: L{BDD}
        @param user_selection: All restrictions to signal values due to user
               input.
        @type user_selection: L{BDD}
        @return: A dictionary mapping signal names to the causes for their
                 values.
        @rtype: dict<string, int>
        """

        if not user_selection:
            user_selection = BDD.ONE(self.utils.dd_mgr)
        causes = {}
        consequences = restrictions * user_selection
        for var in self.utils.in_rel_out_vars:
            # if none of the following cases matches it has to be
            # CHOSEN_ARBITRARY:
            causes[var.name] = ValueCause.CHOSEN_ARBITRARY
            can_be_1, can_be_0 = self.utils.get_val(consequences, var, False)
            # CONSEQUENCE_OF_USER_SELECTION has lowest priority (overwritten by
            # everything else):
            if can_be_1 ^ can_be_0:
                causes[var.name] = ValueCause.CONSEQUENCE_OF_USER_SELECTION
            can_be_1, can_be_0 = self.utils.get_val(restrictions, var, False)
            if can_be_1 ^ can_be_0:
                causes[var.name] = ValueCause.NO_OTHER_CHOICE
            can_be_1, can_be_0 = self.utils.get_val(user_selection, var, False)
            # USER_SELECTION has highest priority (overwrites everything else):
            if can_be_1 ^ can_be_0:
                causes[var.name] = ValueCause.USER_SELECTION
        return causes


    def _find_state_in_graph(self, state_bdd):
        """
        Returns the name of the state in the graph.

        @param state_bdd: A bdd representing the state of the play.
        @type state_bdd: L{BDD}
        @return: The name of the state in the graph.
        @rtype: string
        """

        if not self.graph:
            return None
        name = None
        for graph_state in self.graph:
            if (graph_state.bdd * state_bdd).isNotZero():
                if name:
                    # If the state matches more than one states in the graph,
                    # we return None:
                    return None
                else:
                    name = graph_state.name
        return name



class PlayHistoryEntry(object):
    """
    An entry in the play history.

    This class stores all information corresponding to a certain step in a
    normal play or a counterplay.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self):
        """
        Constructor.
        """

        #: All restrictions on signal values in the particular state.
        #: @type L{BDD}
        self.state_bdd = None

        #: All restrictions on signal values that were done by the user.
        #: @type L{BDD}
        self.user_selection_bdd = None

        #: All values of signals that are completely arbitrarily chosen.
        #: @type L{BDD}
        self.chosen_bdd = None

        #: The values of all signals.
        #:
        #: It is a dictionary mapping signal names to their values (0, 1, or
        #: None, None means 'don't care').
        #: @type: dict<string, int>
        self.values = {}

        #: The value causes of all signals.
        #:
        #: It is a dictionary mapping signal names to their value causes
        #: (USER_SELECTION, CHOSEN_ARBITRARY, NO_OTHER_CHOICE, or
        #: CONSEQUENCE_OF_USER_SELECTION)
        #: @type: dict<string, int>
        self.causes = {}

        #: The decimal value of the ix variables in the time step.
        #: @type: int
        self.decimal_ix = None

        #: The decimal value of the jx variables in the time step.
        #: @type: int
        self.decimal_jx = None

        #: The index of the onion ring in the time step.
        #: @type: int
        self.onion_ring = None

        #: The name of the state in the graph in the time step.
        #: @type: int
        self.state_name = None

    def get_product_bdd(self):
        """
        Returns a bdd with all restritions on signal values for this step.

        @return: A bdd with all restritions on signal values for this step.
        @rtype: L{BDD}
        """
        return self.state_bdd * self.user_selection_bdd * self.chosen_bdd

    #: A bdd with all restritions on signal values for this step.
    #: @type: L{BDD}
    product_bdd = property(get_product_bdd)



class WinLoseEvidence(object):
    """
    An evidence that tells you, who has won the play.

    This class represents an evidence that tells you, which of the two players
    (environment or system) has won the play. This is easy to check. All
    safety constraints are ensured by the play engine. Hence, we only have to
    check, which of the players managed to fulfill its fairness constraints.
    This class is also alble to generate a string that explains the verdict.
    """

    def __init__(self, sys_fair_met_in_steps, env_fair_met_in_steps):
        """
        Constructor.

        @param sys_fair_met_in_steps: The fairness conditions of the system
               that are fulfilled in the loop as a list of lists. The outer
               list iterates of the fairness conditions. The inner list
               contains the time steps (counting starts with 0) in which the
               fairness condition is fulfilled.
        @type sys_fair_met_in_steps: list<list<int>>
        @param env_fair_met_in_steps: The fairness conditions of the environment
               that are fulfilled in the loop as a list of lists. The outer
               list iterates of the fairness conditions. The inner list
               contains the time steps (counting starts with 0) in which the
               fairness condition is fulfilled.
        @type env_fair_met_in_steps: list<list<int>>
        """
        self.sys_fair_met_in_steps = sys_fair_met_in_steps
        self.env_fair_met_in_steps = env_fair_met_in_steps

    def has_env_won(self):
        """
        Returns True if the environment has won and False otherwise.

        @return: True if the environment has won and False otherwise.
        @rtype: bool
        """

        return self.all_env_fair_fulfilled and not self.all_sys_fair_fulfilled

    #: True if the environment has won and False otherwise.
    #: @type: bool
    env_won = property(has_env_won)

    def has_sys_won(self):
        """
        Returns True if the system has won and False otherwise.

        @return: True if the system has won and False otherwise.
        @rtype: bool
        """
        return not self.has_env_won()

    #: True if the system has won and False otherwise.
    #: @type: bool
    sys_won = property(has_sys_won)


    def are_all_env_fair_fulfilled(self):
        """
        Returns True iff all environment fairness constraints are fulfilled.

        This method returns True if all environment fairness constraints are
        fulfilled in some state of the loop and False otherwise.

        @return: True iff all environment fairness constraints are fulfilled.
        @rtype: bool
        """

        for env_fair_fulfilled in self.env_fair_met_in_steps:
            if env_fair_fulfilled == []:
                return False
        return True

    #: True iff all environment fairness constraints are fulfilled.
    #: @type: bool
    all_env_fair_fulfilled = property(are_all_env_fair_fulfilled)

    def are_all_sys_fair_fulfilled(self):
        """
        Returns True iff all system fairness constraints are fulfilled.

        This method returns True if all system fairness constraints are
        fulfilled in some state of the loop and False otherwise.

        @return: True iff all system fairness constraints are fulfilled.
        @rtype: bool
        """

        for sys_fair_fulfilled in self.sys_fair_met_in_steps:
            if sys_fair_fulfilled == []:
                return False
        return True

    #: True iff all system fairness constraints are fulfilled.
    #: @type: bool
    all_sys_fair_fulfilled = property(are_all_sys_fair_fulfilled)


    def to_string(self):
        """
        Returns a string that explains the verdict.

        @return: A string that explains the verdict.
        @rtype: string
        """

        msg = "All safety constraints are enforced during the play.\n"
        msg += "For the fairness constraints, the situation is as following:\n"
        msg += self._ful_str("fairness_assumption", self.env_fair_met_in_steps)
        msg += self._ful_str("fairness_guarantee", self.sys_fair_met_in_steps)
        if not self.all_env_fair_fulfilled:
            msg += " -> not all assumptions are fulfilled\n"
        elif self.all_sys_fair_fulfilled and self.all_env_fair_fulfilled:
            msg += " -> all guaratees (and all assumptions) are fulfilled\n"
        else:
            msg += " -> all assumptions are fulfilled, but not all guaratees\n"


        return msg

    def _ful_str(self, fair_name, fair_met_in_steps):
        """
        Returns a string with steps where a certain fairness condition is met.

        @param fair_name: The name of the fairness constraint.
        @type fair_name: string
        @param fair_met_in_steps: The fairness conditions that are fulfilled
               in the loop as a list of lists. The outer list iterates of the
               fairness conditions. The inner list contains the time steps
               (counting starts with 0) in which the fairness condition is
               fulfilled.
        @type fair_met_in_steps: list<list<int>>
        @return: A string containing all time steps in which a certain fairness
                 condition is fulfilled.
        @rtype: string
        """

        msg = ""
        for fair_nr in range(0, len(fair_met_in_steps)):
            msg += "  %s[%d] " % (fair_name, fair_nr)
            if fair_met_in_steps[fair_nr] == []:
                msg += "is not fulfilled in any step of the loop\n"
            else:
                msg += "is fulfilled in the step(s): "
                for step in fair_met_in_steps[fair_nr]:
                    msg += "%d, " % (step+1)
                msg = msg[0:-2] + "\n"
        return msg


class ValueCause(object):
    """
    A class containing constants for different causes of values.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    #: A constant that indicates that a value was chosen by the user.
    #: @type: int
    USER_SELECTION = 0

    #: A constant that indicates that a value was chosen arbitrarily.
    #: @type: int
    CHOSEN_ARBITRARY = 1

    #: A constant that indicates that there was no other choice for this value.
    #: @type: int
    NO_OTHER_CHOICE = 2

    #: A constant that indicates that the value is a consequence of another
    #: user selection.
    #: @type: int
    CONSEQUENCE_OF_USER_SELECTION = 3


class BddToListOfDictTranslator(object):
    """
    Translates BDDs to lists of dictionaries.

    This class is able to translate a bdd into a list of dictionaries. Each
    dictionary in the list represents one minterm. Each dictionary maps signal
    names to their values. Signals that do not occur in the dictionary are
    'don't care'.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """
    def __init__(self, variables, next = False):
        """
        Constructor.

        @param variables: A list of variables that might occur in the BDD.
        @type variables: L{Variable} or L{TransitionVariableModel}
        @param next: False to translate the current values of the variables
               in the BDD and True to translate the next values.
        @type next: bool
        """

        #: A dictionary mapping variable names to BDDs.
        #: @type: dict<string, L{BDD}>
        self.variables = {}
        for var in variables:
            if isinstance(var, Variable):
                self.variables[var.name] = var.ps
                if next:
                    self.variables[var.name] = var.ns
            if isinstance(var, TransitionVariableModel):
                self.variables[var.name] = var.bdd

        #: The dd manager of the BDDs to translate.
        #: @type: DDManager
        self.dd_mgr = self.variables.values()[0].mgr

    def bdd_to_list_of_dicts(self, bdd):
        """
        Translates a BDD to lists of dictionaries.

        This method translates a bdd into a list of dictionaries. Each
        dictionary in the list represents one minterm. Each dictionary maps
        signal names to their values. Signals that do not occur in the
        dictionary are 'don't care'. This method is the inverse method to
        list_of_dicts_to_bdd().

        @param bdd: The BDD to translate.
        @type bdd: L{BDD}
        @return: A list of dictionaries representing the bdd.
        @rtype: list<dict<string, int>>
        """

        list_of_dicts = []
        list_of_minterms = self.compute_minterms(bdd)
        for minterm in list_of_minterms:
            minterm_dict = {}
            for var_name, var_bdd in self.variables.iteritems():
                value = self._get_value(minterm, var_bdd)
                if value != None:
                    minterm_dict[var_name] = value
            list_of_dicts.append(minterm_dict)
        return list_of_dicts

    def list_of_dicts_to_bdd(self, list_of_dicts):
        """
        Translates a lists of dictionaries into a BDD.

        This method translates a list of dictionaries into a bdd. Each
        dictionary in the list represents one minterm. Each dictionary maps
        signal names to their values. Signals that do not occur in the
        dictionary are 'don't care'. This method is the inverse method to
        bdd_to_list_of_dicts().

        @param list_of_dicts: The list of dictionaries to translate.
        @type list_of_dicts: list<dict<string, int>>
        @return: A BDD representing the list of dictionaries.
        @rtype: L{BDD}
        """

        resulting_bdd = BDD.ZERO(self.dd_mgr)
        for dictionary in list_of_dicts:
            resulting_bdd += self._dict_to_bdd(dictionary)
        return resulting_bdd

    def compute_minterms(self, bdd):
        """
        Computes the minterms of a bdd.

        This method computes and returns the minterms of a bdd (as printed
        by the method BDD.print_minterm()). It works recursively: All
        variables are examined. The bdd is split into a part where the variable
        is true and into a part where the variable is false. The minterms of
        the two parts are computed recursivly and merged into the resulting
        list.

        @param bdd: The bdd for which the minterms should be computed.
        @type bdd: L{BDD}
        @return: All minterms of the bdd.
        @rtype: list<L{BDD}>
        """

        if bdd.isZero():
            # One of the trivial cases where the recursion stops:
            return []

        for var in self.variables.values():
            if bdd.exists(var) != bdd:
                list_false = self.compute_minterms(bdd/(~var))
                for item in list_false:
                    item *= (~var)
                list_true = self.compute_minterms(bdd/var)
                for item in list_true:
                    item *= var
                list_false.extend(list_true)
                return list_false

        # The other trivial case where the recursion stops:
        return [BDD.ONE(bdd.mgr)]

    def _dict_to_bdd(self, dictionary):
        """
        Translates a dictionary into a BDD.

        This method translates a dictionaries into a bdd. The dictionary
        represents one minterm. It maps signal names to their values. Signals
        that do not occur in the dictionary are 'don't care'.

        @param dictionary: The dictionary to translate.
        @type list_of_dicts: dict<string, int>
        @return: A BDD representing the dictionary.
        @rtype: L{BDD}
        """

        bdd = BDD.ONE(self.dd_mgr)
        for var_name, var_bdd in self.variables.iteritems():
            if not var_name in dictionary.keys():
                continue
            if dictionary[var_name] == True or dictionary[var_name] == 1:
                bdd *= var_bdd
            elif dictionary[var_name] == False or dictionary[var_name] == 0:
                bdd *= ~var_bdd
        return bdd

    def _get_value(self, bdd, var):
        """
        Returns the value of a variable in a BDD.

        @param bdd: The BDD in which we want to know the value of a variable.
        @type bdd: L{BDD}
        @param var: The variable in question.
        @type var: L{BDD}
        @return: The value of the variable (0, 1, or None, None stands for
                 'don't care').
        @rtype: int
        """

        if (bdd * (~var)).isZero():
            return 1
        if (bdd * var).isZero():
            return 0
        return None

class StripeContainer(object):
    """
    Contains the trace stripes for all signals.

    This class stores the trace stripes for all input and output signals. The
    current time step (in the play) and the length of the finite stem are
    included as well.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self):
        """
        Constructor.
        """

        #: The stripes for all inputs.
        #: @type: list<L{TraceStripeModel}>
        self.in_stripes = None

        #: The stripes for all outputs.
        #: @type: list<L{TraceStripeModel}>
        self.out_stripes = None

        #: The length of the finite stem in the input trace.
        #: @type: int
        self.in_length_finite = None

        #: The length of the finite stem in the output trace.
        #: @type: int
        self.out_length_finite = None

        #: The overall length of the input trace.
        #: @type: int
        self.in_length = None

        #: The overall length of the output trace.
        #: @type: int
        self.out_length = None

        #: The current time step in the play (counting starts with 0).
        #: @type: int
        self.current_time_step = None

    def copy(self):
        """
        Returns a (shallow) copy of the StripeContainer.
        """

        res = StripeContainer()
        res.in_stripes = self.in_stripes
        res.out_stripes = self.out_stripes
        res.in_length_finite = self.in_length_finite
        res.out_length_finite = self.out_length_finite
        res.in_length = self.in_length
        res.out_length = self.out_length
        res.current_time_step = self.current_time_step
        return res

class HistoryTranslator(StripeContainer):
    """
    Translates a play history into a set of trace stripes.

    This class is able to translate a play history into a set of stripes.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, history):
        """
        Constructor.

        @param history: The play history to translate.
        @type history: L{PlayHistory}
        """

        StripeContainer.__init__(self)

        #: The play history to translate.
        #: @type: L{PlayHistory}
        self.history = history

        #: A module containing a lot of utility-functions.
        #: @type: L{SpecDebugUtils}
        self.utils = history.utils

    def compute(self, current_time_step):
        """
        Translates the history into a set of trace stripes.

        This method translates a play history into a set of trace stripes. The
        resulting stripes can then be read from the attributs of the
        superclass.

        @param current_time_step: The current time step in the play (counting
               starts with 0).
        @type current_time_step: int
        """

        self.current_time_step = current_time_step
        self.in_stripes = self._get_bool_stripes(self.utils.input_vars)
        self.out_stripes = self._get_bool_stripes(self.utils.relevant_out_vars)
        self.in_length = self.history.full_length
        self.out_length = self.history.full_length
        self.out_length_finite = self.history.loop_start
        self.in_length_finite = self.history.loop_start

    def _get_bool_stripes(self, variables):
        """
        Returns a set of boolean stripes.

        This method returns a set of boolean stripes, one for each passed
        variables.

        @param variables: The variables for which we want the trace stripes.
        @type variables: list<L{Variable}>
        @return: The trace stripes for the variables.
        @rtype: list<L{TraceStripeModel}>
        """

        stripes = []
        for var in variables:
            stripe = TraceStripeModel(var.name)
            stripe.set_boolean()
            for step_count in range(0, self.history.full_length):
                cause = self.history.get_entry(step_count).causes[var.name]
                value = self.history.get_entry(step_count).values[var.name]
                stripe.add_value((value, cause))
            stripes.append(stripe)
        return stripes



    def _get_state_stripes(self, decimal_jx_minus_1):
        """
        Returns non boolean stripes for the ix and the jx variables.

        This method returns a non-boolean stripe for the ix-variables and a
        non-boolean stripe for the jx-variables (if they exist).

        @param decimal_jx_minus_1: True if 1 should be added to the jx
               variables, False otherwise.
        @type decimal_jx_minus_1: bool
        @return: The stripes for the ix and the jx variables.
        @rtype: list<L{TraceStripeModel}>
        """

        state_stripes = []
        jx_vars = self.history.utils.jx_variables
        ix_vars = self.history.utils.ix_variables

        if ix_vars != None and len(ix_vars) > 0:
            stripe = TraceStripeModel("ix")
            for step_count in range(0, self.history.length):
                val = self.history.get_entry(step_count).decimal_ix
                stripe.add_value((val, ValueCause.NO_OTHER_CHOICE))
            state_stripes.append(stripe)

        if jx_vars != None and len(jx_vars) > 0:
            stripe = TraceStripeModel("jx")
            for step_count in range(0, self.history.length):
                val = self.history.get_entry(step_count).decimal_jx
                if decimal_jx_minus_1 and val != None and val > 0:
                    val = val - 1
                elif decimal_jx_minus_1 and val == 0:
                    val = "?"
                stripe.add_value((val, ValueCause.NO_OTHER_CHOICE))
            state_stripes.append(stripe)

        return state_stripes


class PlayHistoryTranslator(HistoryTranslator):
    """
    Translates a history of a normal play into a set of trace stripes.

    This class is able to translate a history of a normal play into a set
    of stripes.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, history):
        """
        Constructor.

        @param history: The play history to translate.
        @type history: L{PlayHistory}
        """

        HistoryTranslator.__init__(self, history)

    def compute(self, current_time_step):
        """
        Translates the history into a set of trace stripes.

        This method translates a play history into a set of trace stripes. The
        resulting stripes can then be read from the attributs of the
        superclass.

        @param current_time_step: The current time step in the play (counting
               starts with 0).
        @type current_time_step: int
        """

        super(PlayHistoryTranslator, self).compute(current_time_step)

        # in the normal play, the state is an output:
        self.out_stripes.extend(self._get_state_stripes(False))

class CounterplayHistoryTranslator(HistoryTranslator):
    """
    Translates a history of a counter-play into a set of trace stripes.

    This class is able to translate a history of a counter-play into a set
    of stripes.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, history):
        """
        Constructor.

        @param history: The play history to translate.
        @type history: L{PlayHistory}
        """

        HistoryTranslator.__init__(self, history)

    def compute(self, current_time_step):
        """
        Translates the history into a set of trace stripes.

        This method translates a counterplay history into a set of trace
        stripes. The resulting stripes can then be read from the attributs of
        the superclass.

        @param current_time_step: The current time step in the counterplay
               (counting starts with 0).
        @type current_time_step: int
        """

        # Counterplays might have a countertrace, so there might be signal
        # values in the future of the current state. These are here computed:
        self.history.update_future()

        super(CounterplayHistoryTranslator, self).compute(current_time_step)

        # In the counterplay, the state in an input:
        self.in_stripes.extend(self._get_state_stripes(True))

        # If there are onion rings, we add them as an additional stripe:
        if self.history.onion_rings:
            self.in_stripes.append(self._get_jx_change_stripe())

        # If we have a graph, we add the state of the graph as an additional
        # stripe as well:
        if self.history.graph:
            self.in_stripes.append(self._get_graph_state_stripe())

        # We might have 2 loops: a loop in the countertrace and another loop
        # might be definded by the user. For the inputs, we take the larger
        # one:
        loop1 = self.history.future_loop_start
        loop2 = self.history.loop_start
        self.in_length_finite = self._min_not_None(loop1, loop2)

    def _get_jx_change_stripe(self):
        """
        Returns a stripe that tells us how often jx might change.

        This method returns a stripe that contains the maximal number of
        changes of the jx variables in the future of the play.

        @return: A stripe that tells us how often jx might change.
        @rtype: L{TraceStripeModel}
        """

        stripe = TraceStripeModel("jx changes")
        for step_count in range(0, self.history.length):
            val = self.history.get_entry(step_count).onion_ring
            stripe.add_value((val, ValueCause.NO_OTHER_CHOICE))
        return stripe

    def _get_graph_state_stripe(self):
        """
        Returns a stripe that contains the name of the state in the graph.

        This method returns a stripe that contains for each time step the name
        of the state in the graph.

        @return: A stripe that contains the name of the state in the graph.
        @rtype: L{TraceStripeModel}
        """

        stripe = TraceStripeModel("state in graph")
        for step_count in range(0, self.history.length):
            val = self.history.get_entry(step_count).state_name
            stripe.add_value((val, ValueCause.NO_OTHER_CHOICE))
        return stripe

    def _min_not_None(self, elem1, elem2):
        """
        Returns the minimum of two elements, avoiding None

        This helper method returns the minimum of two elements. Both elements
        might be None. In this case, the other element should be returned.

        @param elem1: The first element.
        @type elem1: int
        @param elem2: The second element.
        @type elem2: int
        @return: The minimum of two elements, avoiding None
        @rtype: int
        """

        if elem1 == None:
            return elem2
        if elem2 == None:
            return elem1
        if elem1 < elem2:
            return elem1
        else:
            return elem2


class TraceToVCDTranslator(object):
    """
    Translates a set of traces into Value Change Dump format.

    This class is able to translate a set of traces into Value Change Dump
    format.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    def __init__(self, traces):
        """
        Constructor.

        @param traces: A set of traces to translate.
        @type traces: list<L{TraceModel}>
        """

        #: The set of traces to translate.
        #: @type: list<L{TraceModel}>
        self.traces = traces

    def to_file(self, filename):
        """
        Writes the translation result into a file.

        @param filename: The name of the file to write the translation result
               to.
        @type filename: string
        """

        file = open(filename, 'w')
        file.write(self.to_string())
        file.close()

    def to_string(self):
        """
        Translates all traces into Value Change Dump format.

        @return: The translation result (in Value Change Dump format).
        @rtype: string
        """

        res = ""
        res += "$date "+ datetime.now().ctime() +" $end\n"
        res += "$version RAST $end\n"
        res += "$timescale 1ps $end\n"
        for trace in self.traces:
            res += "$scope module "+ str(trace.name) + " $end\n"
            res += self._get_var_defs(trace)
            res += "$upscope $end\n"
        res += "$enddefinitions $end\n"
        res += self._get_values()
        return res

    def _get_var_defs(self, trace):
        """
        Returns a string containing all variable definitions for a trace.

        @param trace: The trace for which you want the variable definitions.
        @type trace: L{TraceModel}
        @return: A string containing all variable definitions for a trace.
        @rtype: string
        """

        res = ""
        iter = trace.get_iter_first()
        while iter:
            stripe = trace.get_value(iter, 0)
            name = stripe.get_name().replace(" ", "_")
            if stripe.is_boolean():
                res += "$var wire 1 " + name + " " + name + " $end\n"
            else:
                res += "$var integer 32 " + name + " " + name + " $end\n"
            iter = trace.iter_next(iter)
        return res

    def _get_values(self):
        """
        Returns a string containing all values of all signals of all traces.

        This method returns a string containing all values of all signals of
        all traces in all time steps (in Value Change Dump format).

        @return: A string containing all values of all signals of all traces.
        @rtype: string
        """

        res = ""
        nr_of_steps = 0
        for trace in self.traces:
            if trace.get_max_steps() > nr_of_steps:
                nr_of_steps = trace.get_max_steps()

        for step in range(0, nr_of_steps):
            res += "#%d\n" %step
            for trace in self.traces:
                res += self._get_values_for_step(step, trace)
        res += "#%d\n" %nr_of_steps
        return res

    def _get_values_for_step(self, step, trace):
        """
        Returns a string containing the values of all signals in a certain step.

        This method returns a string containing the values of all signals of
        a certain trace in a certain time step (in Value Change Dump format).

        @return: A string containing the values of all signals in a certain
                 step.
        @rtype: string
        """

        res = ""
        iter = trace.get_iter_first()
        while iter:
            stripe = trace.get_value(iter, 0)
            name = stripe.get_name().replace(" ", "_")
            val = None
            if step < stripe.get_steps():
                val, cause = stripe.get_value_at_step(step)
            if stripe.is_boolean() and val == None:
                res += "x%s\n" % name
            elif stripe.is_boolean():
                res += "%d%s\n" % (val, name)
            else:
                res += "%s %s\n" % (self._int_to_bool(val), name)
            iter = trace.iter_next(iter)
        return res

    def _int_to_bool(self, val):
        """
        Returns the boolean string representation of a positive integer.

        @return: The boolean string representation of a positive integer.
        @rtype: string
        """

        if val == None or not isinstance(val, int) or val < 0:
            return "bx"

        # The built in function bin(x) does what we want, but it is only
        # available in python >= 2.6 (with return "b%s" % bin(val)).
        # We do not want to rely on this python version and hence implement it
        # manually:
        if val == 0:
            return "b0"
        res = ""
        while val > 0:
            res = str(val % 2) + res
            val = val >> 1
        return "b"+res

class Helper(object):
    """
    A class containing help messages.

    Putting the long help messages into an own class makes the code more
    readable.

    @author: Robert Koenighofer <robert.koenighofer@student.tugraz.at>
    @version: 1.0.0
    """

    #: A help message that explains realizability.
    #: @type: string
    REAL_MSG = "I.e., there is a system that implements the specification. " \
        + "I will now synthesize such a system. "

    #: A help message that explains unrealizability.
    #: @type: string
    UNREAL_MSG = "I.e., no system can be constructed that implements the " \
        + "specification. Given an arbitrary system, the environment can " \
        + "provide inputs so that the system violates the specification. " \
        + "A specification can only be realizable if for each " \
        + "input trace, an output trace can be found so that the combination " \
        + "of the traces fulfills the specification. Additionally, the " \
        + "outputs in a certain time step may only depend on past and " \
        + "present inputs. " \
        + "So either your guarantees are too restrictive or the assumptions " \
        + "about the environment are too weak. The problem will be pointed " \
        + "out by the following steps."

    #: A help message that explains satisfiability.
    #: @type: string
    SAT_MSG = "That means: There exists a trace of inputs and outputs so " \
        + "that the specification is fulfilled. This is good, but your goal " \
        + "should be to obtain realizable specification. Realizability is a "\
        + "stronger condition than satisfiability."

    #: A help message that explains unsatisfiability.
    #: @type: string
    UNSAT_MSG = "That means: There exists no trace of inputs and outputs so " \
        + "that the specification is fulfilled. This is even worse than " \
        + "having an unrealizable specification. The problem will be pointed " \
        + "out by the following steps."

    #: A help message that explains what the minimizer did.
    #: @type: string
    MIN_DONE_MSG = "I have computed an unrealizable core. I removed all " \
        + "guarantees that are irrelevant for your unrealizability problem. " \
        + "Irrelevant means: Even if you would not have to fulfill these "\
        + "(irrelevant) guarantees, you could not implement the " \
        + "specification. I also removed output signals that are irrelevant " \
        + "for your unrealizability problem. For output signals, irrelevance " \
        + "means: even if you would be allowed to choose the values for the " \
        + "(irrelevant) signals completely arbitrarily in every time step, " \
        + "you would not be able to implement the specification. \n" \
        + "IMPORTANT: We will play the countergame on the simplified spec, " \
        + "i.e., you do not have to fulfill irrelevant guarantees and you " \
        + "can choose values for irrelevant signals completely arbitrarily. " \
        + "Choosing values completely arbitrarily is of course no big " \
        + "challenge, so you do not have to choose values for irrelevant " \
        + "outputs at all."

    #: A help message that explains what countertraces are.
    #: @type: string
    COUNTERTRACE_MSG = "A countertrace is an infinite trace of inputs for " \
        + "which no trace of outputs exists, so that the spec is fulfilled. " \
        + "Such a countertrace explains unrealizability much simpler than a " \
        + "counterstrategy, because the moves of the environment are " \
        + "independent of the moves of the system. Unfortunately, such a " \
        + "countertrace does not always exist. And even if one exists, its " \
        + "computation is expensive (exponential blow-up of the state space). "\
        + "Hence, we use a heuristic to find such a countertrace. "
    
    #: A help message that explains the graph.
    #: @type: string
    GRAPH_MSG = "The vertices in the graph correspond to possible states in " \
        + "in the game. The edges represent transitions that are allowed by " \
        + "the safety requirements. Values for inputs and outputs are " \
        + "written to the edges. Hence, this graph can be seen as a " \
        + "'cheat sheet' for the interactive game. It allows the user to see " \
        + "how the environment will react to her outputs. The user might " \
        + "discard some choices for output values a priori. This speeds up " \
        + "the process of understanding why a specification is unrealizable."

    #: A help message that explains what to do with the graph.
    #: @type: string
    GRAPH_DONE_MSG = "Graphs were written to 'game_data/graph.dot' and " \
        + "'game_data/graph_with_signals.dot'. You can produce pictures of " \
        + "the graphs by typing: 'dot -Tpdf -o ./graph.pdf ./graph.dot' for " \
        + "example. Detailed information to the graphs was written to " \
        + "'game_data/graph.info'. In the interactive game, I will tell you " \
        + "in which state of the graph we are for every time step."

    #: A help message that explains how the game works.
    #: @type: string
    GAME_MSG = "With the interactive game, you can test the system I " \
        + "synthesized. The game is played in the following way: You are " \
        + "in the role of the environment and I am in the role of the system. "\
        + "We start in the initial state. For every time step, you have to " \
        + "to choose values for the inputs first. This is done by right " \
        + "clicking on the signal values in the input trace. When you are " \
        + "done for this time step, click on 'Next Step'. Then I will choose " \
        + "values for the outputs following my strategy. The next time step" \
        + "starts. The current time step is always marked with red letters. " \
        + "I will enforce the safety constraints of the spec during the play. "\
        + "The following colors are used for the waveforms: \n" \
        + " - Black: Used if this is the only signal value fulfilling the " \
        + "safety constraints.\n" \
        + " - Red: Used for user selections. \n" \
        + " - Blue: If the signal value is a consequence of some user " \
        + "selection for other signals.\n" \
        + " - Green: If the signal value was chosen completely arbitrarily.\n" \
        + "With 'Previous Step', you can go one step back to choose other " \
        + "input values for the previous time step. You can put time steps " \
        + "into the infinite loop by right clicking in the input trace. "\
        + "When you have finished, click on 'Done'. I will find out the " \
        + "winner and explain explain this verdict.\n" \
        + "One more detail: There is an output stripe called 'jx'. It " \
        + "contains the index of the safety guarantee that is fulfilled next " \
        + "by me (the system)."

    #: A help message that explains how the countergame works.
    #: @type: string
    COUNTERGAME_MSG = "With the countergame, cou can find out why your " \
        + "specification is unrealizable. We will swap the roles: You are " \
        + "in the role of the system and I am in the role of the environment. "\
        + "In every time step, I will find inputs following my " \
        + "counterstrategy. Then you have to choose values for the outputs by "\
        + "right clicking in the output trace. With my counterstrategy, I " \
        + "will find inputs so that you do not have a chance to find outputs " \
        + "that fulfill the specification. Failing to fulfill the spec, " \
        + "you will find out where the guarantees are too restrictive for the "\
        + "specification to be realizable, or where the assumptions about the "\
        + "environment are too less restrictive. \n"\
        + "When you are done with choosing outputs for a time step, click on "\
        + "'Next Step'. The next time step will be started and I will choose "\
        + "inputs for this next step. The current time step is always marked "\
        + "with red letters. I will enforce the safety constraints of the " \
        + "spec during the play. The following colors are used for the " \
        + "waveforms: \n" \
        + " - Black: Used if this is the only signal value fulfilling the " \
        + "safety constraints.\n" \
        + " - Red: Used for user selections. \n" \
        + " - Blue: If the signal value is a consequence of some user " \
        + "selection for other signals.\n" \
        + " - Green: If the signal value was chosen completely arbitrarily.\n" \
        + "With 'Previous Step', you can go one step back to choose other " \
        + "output values for the previous time step. You can put time steps " \
        + "into the infinite loop by right clicking in the output "\
        + "trace. When you have finished, click on 'Done'. I will find out " \
        + "the winner and explain explain this verdict.\n" \
        + "One more detail: There are a few special input stripes. 'ix' " \
        + "contains the index of the safety assumption that is fulfilled next "\
        + "by me (the environment). 'jx' contains the index of the safety " \
        + "guarantee which I think you won't be able to fulfill. (The stripe " \
        + "'jx changes' contains the number of times I might change jx in the "\
        + "future of the play.) Hence, when you try to fulfill the spec, you "\
        + "can focus on fulfilling the fairness guarantee with index 'jx'."

    #: A help message that explains how automata are used in the game.
    #: @type: string
    ATM_MSG = "The current state in the game will also be shown in the " \
        + "automata of your spec. It is highlighted with yellow. Edges that " \
        + "are still possible in the current state of the game are " \
        + "highlighted with yellow as well. You can click on highlighted " \
        + "edges in order to ensure that this edge is taken in the game."

    #: A help message that explains how to specify design intents.
    #: @type: string
    DI_MSG = "The trace from the play is used as a starting point to specify " \
        + "some design intent. This is useful if you observe behavior that " \
        + "does not match your (informal) design intent when simulating the " \
        + "system. You can change signal values to match your expectations. "\
        + "The trace representing this desired behaviour is then turned into " \
        + "an additional guarantee automatically.\n" \
        + "When specifying some design intent, you can edit every signal in " \
        + "every time step (by right clicking on the signals). You can also " \
        + "insert or remove time steps and of course you can specify the "\
        + "finite stem and the infinite loop of the traces. Click on 'Done' " \
        + "when you are finished. The trace will then be translated into an " \
        + "automaton that represents a guarantee. For all inputs that " \
        + "match the specified input trace, the guarantee requires the " \
        + "outputs to match the specified output trace. (There are no " \
        + "additional restrictions for the outputs if the inputs do not "\
        + "comply with the specified input trace)."

    #: A help message that briefly explains the VCD format.
    #: @type: string
    VCD_MSG = "VCD (Value Change Dump) is a format for signal traces. It was " \
        + "defined along with Verilog in the IEEE Standard 1364-1995. It can " \
        + "be opened by most Trace Viewers (e.g. by the free tool 'gtkwave'). "\
        + "The colors illustrating the causes of the values and the infinite " \
        + "loops are not included in the VCD-dump (as there is no possibility "\
        + "to do so). Export the traces as 'png' or 'jpeg' if the colors are " \
        + "important."
