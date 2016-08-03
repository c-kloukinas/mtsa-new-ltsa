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
Contains the views of the game.
"""

from gtkmvc.view import View
from views.trace import TraceView
from utils import globals

import os.path
import gtk


class GameView (View):
    """
    The view for the game.
    """

    #: The name of the glade file.
    #: @type: string.
    GLADE_FILE = os.path.join(globals.GLADE_DIR, "game.glade")

    def __init__(self, ctrl):
        """
        Constructor.

        @param ctrl: The controller for this view.
        @type ctrl: L{GameCtrl}
        """

        # vbox_top is the name of the top level widget (see the glade file):
        View.__init__(self, ctrl, self.GLADE_FILE, "vbox_top")

        #: The view for the input trace.
        #: @type: L{TraceView}
        self.in_trace = TraceView(ctrl.in_trace_ctrl)

        #: The view for the output trace.
        #: @type: L{TraceView}
        self.out_trace = TraceView(ctrl.out_trace_ctrl)

        # configuring the scrollbars:
        out_wid = self.out_trace.get_top_widget()
        in_wid = self.in_trace.get_top_widget()
        out_wid.set_policy(gtk.POLICY_AUTOMATIC, gtk.POLICY_ALWAYS)
        in_wid.set_policy(gtk.POLICY_AUTOMATIC, gtk.POLICY_ALWAYS)

        # adding the TraceViews to the 'vpaned' (see the glade file):
        self['vpaned'].add(self.in_trace.get_top_widget())
        self['vpaned'].add(self.out_trace.get_top_widget())

        #: A popup message.
        #: @type: gtk.MessageDialog
        self.popup = None

        #: The view for the log window.
        #: @type: L{GameLogView}
        self.log = GameLogView(ctrl.log_ctrl)

    def show_message_popup(self, message_type, message):
        """
        Displays a popup message.

        @param message_type: The type of the message: gtk.MESSAGE_INFO,
               gtk.MESSAGE_WARNING, gtk.MESSAGE_QUESTION or gtk.MESSAGE_ERROR.
        @type message_type: int
        @param message: An arbitrary message.
        @type message: string
        """

        # vbox_top is the name of the top level widget (see the glade file):
        top_window=self['vbox_top'].get_toplevel()
        self.popup = gtk.MessageDialog(top_window,
                        gtk.DIALOG_MODAL | gtk.DIALOG_DESTROY_WITH_PARENT,
                        message_type,
                        gtk.BUTTONS_CLOSE,
                        message)
        self.popup.connect('delete_event',self.close_message_popup)
        self.popup.connect('close', self.close_message_popup)
        self.popup.connect('response', self.close_message_popup)
        self.popup.show()

    def close_message_popup(self, dialog = None, event = None):
        """
        Destroys the popup message

        @param dialog: A dialog if the method is called by the delete_event.
        @type dialog: gtk.Window
        @param event: The event if the method is called by the delete_event.
        @type event: GdkEvent
        """

        self.popup.destroy()

    def snapshot_traces(self):
        """
        Makes a snapshot of the input trace and the output trace.

        This method makes a snapshot of the input trace and the output trace
        and returns the snapshot as a gtk.gdk.Pixbuf. The traces are put
        into an own window for the snapshot so that nothing is hidden.

        @return: A snapshot of the input trace and the output trace.
        @rtype: gtk.gdk.Pixbuf
        """


        # putting the traces into an own window (without scrollbars):
        snap_window = gtk.Window(type=gtk.WINDOW_TOPLEVEL)
        snap_window.set_title("snapshot")
        in_trace_widget = self.in_trace['treeview']
        out_trace_widget = self.out_trace['treeview']
        self.in_trace['sw_top'].remove(in_trace_widget)
        self.out_trace['sw_top'].remove(out_trace_widget)
        vpaned = gtk.VPaned()
        snap_window.add(vpaned)
        vpaned.add(in_trace_widget)
        vpaned.add(out_trace_widget)
        vpaned.set_property("visible", True)
        snap_window.set_resizable(True)
        snap_window.show()

        # making a snapshot of the new window:
        snapshot_pixmap = snap_window.get_snapshot(None)
        (width, height) = snapshot_pixmap.get_size()
        snapshot_pixbuf = gtk.gdk.Pixbuf.get_from_drawable(
              gtk.gdk.Pixbuf(gtk.gdk.COLORSPACE_RGB, True, 8, width, height),
              snapshot_pixmap,
              gtk.gdk.colormap_get_system(),
              0, 0, 0, 0, width, height)

        # putting the traces back again and destroying the window:
        vpaned.remove(in_trace_widget)
        vpaned.remove(out_trace_widget)
        self.in_trace['sw_top'].add(in_trace_widget)
        self.out_trace['sw_top'].add(out_trace_widget)
        snap_window.destroy()

        return snapshot_pixbuf

class GameLogView (View):
    """
    The view for the log window of the game.
    """

    #: The name of the glade file.
    #: @type: string.
    GLADE_FILE = os.path.join(globals.GLADE_DIR, "game.glade")

    def __init__(self, ctrl):
        """
        Constructor.

        @param ctrl: The controller for this view.
        @type ctrl: L{GameLogCtrl}
        """

        View.__init__(self, ctrl, self.GLADE_FILE, "log_window")
