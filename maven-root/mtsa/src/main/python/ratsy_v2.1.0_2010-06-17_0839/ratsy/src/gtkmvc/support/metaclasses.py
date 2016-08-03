#  Author: Roberto Cavada <cavada@fbk.eu>
#
#  Copyright (c) 2005 by FBK-irst 
#
#  pygtkmvc is free software; you can redistribute it and/or
#  modify it under the terms of the GNU Lesser General Public
#  License as published by the Free Software Foundation; either
#  version 2 of the License, or (at your option) any later version.
#
#  pygtkmvc is distributed in the hope that it will be useful,
#  but WITHOUT ANY WARRANTY; without even the implied warranty of
#  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
#  Lesser General Public License for more details.
#
#  You should have received a copy of the GNU Lesser General Public
#  License along with this library; if not, write to the Free Software
#  Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA 02111-1307  USA.
#
#  For more information on pygtkmvc see <http://pygtkmvc.sourceforge.net>
#  or email to the RATSY Team <ratsy@list.fbk.eu>.
#  Please report bugs to <ratsy@list.fbk.eu>..

from metaclass_base import PropertyMeta
import types


class ObservablePropertyMeta (PropertyMeta):
    """Classes instantiated by this meta-class must provide a method named
    notify_property_change(self, prop_name, old, new)"""
    def __init__(cls, name, bases, dict):
        PropertyMeta.__init__(cls, name, bases, dict)
        return    
    
    def get_setter_source(cls, setter_name, prop_name):
        return """def %s(self, val): 
 old = self._prop_%s 
 self._prop_%s = val 
 self.notify_property_change('%s', old, val)
 return
""" % (setter_name, prop_name, prop_name, prop_name)

    pass #end of class



try:
    from gobject import GObjectMeta
    class ObservablePropertyGObjectMeta (ObservablePropertyMeta, GObjectMeta): pass
except:
    class ObservablePropertyGObjectMeta (ObservablePropertyMeta): pass
    pass


