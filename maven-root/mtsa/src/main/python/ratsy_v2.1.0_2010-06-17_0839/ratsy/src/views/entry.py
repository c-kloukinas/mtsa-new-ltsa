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
from utils import globals
from gtkmvc.view import View


## ----------------------------------------------------------------------
class EntryView (View):
    """The base view class for creating and editing signals,
    requirements, etc."""

    GLADE_FILE = os.path.join(globals.GLADE_DIR, "entry.glade")

    def __init__(self, ctrl, top_widget_name, title, name):        
        View.__init__(self, ctrl, self.GLADE_FILE, top_widget_name)

        self.set_name(name)
        self['label_title'].set_markup("<big><b>%s</b></big>" % title)
        return

    def get_name(self): return self['entry_name'].get_text()
    def set_name(self, name):
        entry = self['entry_name']
        entry.set_text(name)
        entry.set_position(-1)        
        entry.select_region(0,-1)
        return

    def get_notes(self):
        buf = self['textview_notes'].get_buffer()
        start, end = buf.get_bounds()
        return buf.get_text(start, end, False)    

    def set_notes(self, notes):
        buf = self['textview_notes'].get_buffer()
        buf.set_text(notes)
        return

    def set_window_title(self): self.get_top_widget().set_title(self.get_name())

    def destroy(self): self.get_top_widget().destroy()
    
    pass # end of class
    

## ----------------------------------------------------------------------
class SignalView (EntryView):
    __BOOL_TXT = "boolean"
    __ENV_TXT = "E"
    __SYS_TXT = "S"

    def __init__(self, ctrl, title, name):                
        EntryView.__init__(self, ctrl, 'window_signal', title, name)

        self['image'].set_from_file(
            os.path.join(globals.IMAGES_DIR, "dialog/signal.png"))

        return

    def get_type(self):
        if self['rb_bool'].get_active(): return self.__BOOL_TXT
        return self.get_text_other()

    def get_kind(self):
        if self['rb_environment'].get_active(): return self.__ENV_TXT
        assert(self['rb_system'].get_active())
        return self.__SYS_TXT

    def get_text_other(self):
        buf = self['textview_what'].get_buffer()
        start, end = buf.get_bounds()
        return buf.get_text(start, end, False)        

    def set_type(self, text):
        ct = text.strip()
        if not ct or ct == self.__BOOL_TXT:
            self['rb_bool'].set_active(True)
            self['button_ok'].set_sensitive(True)
            return
        
        buf = self['textview_what'].get_buffer()
        buf.set_text(text)
        self['rb_other'].set_active(True)
        return

    def set_kind(self, kind):
        ct = kind.strip()
        if not ct or ct == self.__ENV_TXT:
            self['rb_environment'].set_active(True)
            return
        
        assert (ct == self.__SYS_TXT)
        self['rb_system'].set_active(True)
        return

    pass # end of class


## ----------------------------------------------------------------------
class PropertyView (EntryView):

    def __init__(self, ctrl, top_widget_name, title, name):        
        EntryView.__init__(self, ctrl, top_widget_name, title, name)
        return

    def get_property(self):
        buf = self['textview_what'].get_buffer()
        start, end = buf.get_bounds()
        return buf.get_text(start, end, False)    

    def set_property(self, text):
        buf = self['textview_what'].get_buffer()
        buf.set_text(text)
        return

    pass # end of class


## ----------------------------------------------------------------------
class RequirementView (PropertyView):
    __ASSUM_TXT = "A"
    __GUAR_TXT = "G"
    
    def __init__(self, ctrl, title, name):        
        PropertyView.__init__(self, ctrl, 'window_req', title, name)
        
        self['image'].set_from_file(
            os.path.join(globals.IMAGES_DIR, "dialog/req.png"))

        self['textview_params'].get_buffer().connect("changed", ctrl.on_automaton_params_changed)
        return

    def get_kind(self):
        if self['rb_assumption'].get_active(): return self.__ASSUM_TXT
        assert(self['rb_guarantee'].get_active())
        return self.__GUAR_TXT

    def set_kind(self, kind):
        ct = kind.strip()
        if not ct or ct == self.__GUAR_TXT:
            self['rb_guarantee'].set_active(True)
            return
        
        assert (ct == self.__ASSUM_TXT)
        self['rb_assumption'].set_active(True)
        return

    def get_automaton_name(self): return self['automaton_name'].get_text()
    def set_automaton_name(self, name):
        entry = self['automaton_name']
        entry.set_text(name)
        entry.set_position(-1)        
        entry.select_region(0,-1)
        return

    def enable_property_editing(self, enable = True):
        self['textview_what'].set_sensitive(enable)
        self['button_indent'].set_sensitive(enable)
        pass

    def enable_automaton_params_editing(self, enable = True):
        if enable:
            self['label_params'].show()
            self['scrolledwindow_params'].show()
        else:
            self['label_params'].hide()
            self['scrolledwindow_params'].hide()
            pass
        pass

    def get_automaton_params(self):
        buf = self['textview_params'].get_buffer()
        start, end = buf.get_bounds()
        return buf.get_text(start, end, False)
    def set_automaton_params(self, text):
        buf = self['textview_params'].get_buffer()
        buf.set_text(text)
        pass

    pass # end of class


## ----------------------------------------------------------------------
class PossibilityView (PropertyView):
    def __init__(self, ctrl, title, name):        
        PropertyView.__init__(self, ctrl, 'window_property', title, name)
        self['image'].set_from_file(
            os.path.join(globals.IMAGES_DIR, "dialog/poss.png"))
        return
    pass # end of class


## ----------------------------------------------------------------------
class AssertionView (PropertyView):
    def __init__(self, ctrl, title, name):        
        PropertyView.__init__(self, ctrl, 'window_property', title, name)
        self['image'].set_from_file(
            os.path.join(globals.IMAGES_DIR, "dialog/padlock.png"))
        return
    pass # end of class
