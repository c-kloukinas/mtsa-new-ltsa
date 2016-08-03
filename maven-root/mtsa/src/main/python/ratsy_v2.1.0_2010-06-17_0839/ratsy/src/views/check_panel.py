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

import os.path
import utils.globals
from gtkmvc.view import View 

import gtk


## ----------------------------------------------------------------------
class CheckingPanelView (View):

    """The panel that is used to control the model checker"""

    GLADE_FILE = os.path.join(utils.globals.GLADE_DIR, "check_panel.glade")

    def __init__(self, ctrl):        
        View.__init__(self, ctrl, self.GLADE_FILE, "vbox_top")
        return

    def enable_inc_stuff(self, value):
        self['cb_inc'].set_sensitive(value)
        return
     
    def enable_inc_sbmc_stuff(self, value):
        self['cb_comp'].set_sensitive(value)
        self['cb_vu'].set_sensitive(value)
        return

    def enable_loop(self, value):
        for w in ('cb_loop', 'sb_loop'): self[w].set_sensitive(value)
        return

    pass # end of class
    
    
    

