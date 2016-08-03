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


from gtkmvc.view import View
from views.trace import TraceView

import utils.globals

import os.path
import gtk


# ----------------------------------------------------------------------
class TraceCompactView (View):

    """The view of a single TraceView embedded within the outputs view in
    the PA view. Compact because there is a larger view of a trace
    into the traces view window."""

    GLADE_FILE = os.path.join(utils.globals.GLADE_DIR, "trace_compact.glade")

    def __init__(self, ctrl):
        """It is assumed ctrl contains the controller of the trace
        called 'trace'"""

        # registration is delayed until combobox is created and added:
        View.__init__(self, ctrl, self.GLADE_FILE, "hbox_top")
        
        self.trace = TraceView(ctrl.trace)
        self['hbox_top'].pack_start(self.trace.get_top_widget())
        return

    pass # end of class
