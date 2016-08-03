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

import math

class Vector2D( object ):
    """
    simple 2 dimensional vector
    """
    def __init__(self, x = 0.0, y = 0.0):
        self._x = float(x)
        self._y = float(y)
        pass

    def _getX(self):
        return self._x
    def _setX(self, x):
        self._x = float(x)
        pass
    x = property(_getX)

    def _getY(self):
        return self._y
    def _setY(self, y):
        self._y = float(y)
        pass
    y = property(_getY)

    def __add__(self, v):
        if not isinstance(v, Vector2D):
            return NotImplemented
        return Vector2D(self.x + v.x, self.y + v.y)

    def __abs__(self):
        return math.sqrt(self.x ** 2 + self.y ** 2)

    def __div__(self, q):
        return self * (1/float(q))

    def __rdiv__(self, q):
        return NotImplemented

    def __mul__(self, q):
        """
        Overloads: *
        Return the result of the dot product with
        q (if q is a vector), or of the multiplication with q
        """
        if isinstance(q, Vector2D):
            return (self.x * q.x + self.y * q.y)
        return Vector2D(self.x * float(q), self.y * float(q))

    def __rmul__(self, q):
        return self * q

    def __sub__(self, v):
        if not isinstance(v, Vector2D):
            return NotImplemented
        
        return self + (- v)

    def __neg__(self):
        return Vector2D(-self.x, -self.y)

    def __eq__(self, v):
        """
        Overloads: ==
        Returns true if both vectors have the same coordinates
        """
        if not isinstance(v, Vector2D):
            return NotImplemented
        return (self.x == v.x and self.y == v.y)

    def __ne__(self, v):
        """
        Overloads: !=
        Tests for inequality
        """
        return not ( self == v )

    def rotateRight(self):
        return Vector2D(self.y, - self.x)

    def rotateLeft(self):
        return (- self.rotateRight())

    def getQuadrant(self):
        """ Returns the quadrant the point is in (1, 2, 3 or 4)
        2 | 1
        -----
        3 | 4
        """
        if self.x >= 0:
            if self.y >= 0:
                return 1
            return 4
        if self.y >= 0:
            return 2
        return 3

    # TODO are those needed?
#    def __iadd__(self, v):
#        if not isinstance(v, Vector2D):
#            return NotImplemented

#        self.x += v.x
#        self.y += v.y
#        return self

#    def __isub__(self, v):
#        return self.__iadd__(-v)

#    def __imul__(self, q):
#        self.x *= q
#        self.y *= q
#        return self

#    def __idiv__(self, q):
#        return self.__imul__(1/q)


    def __iter__(self):
        yield self._x
        yield self._y
        return

    def __str__(self):
        return "Vector2D(%f / %f)" % (self._x, self._y)

    @staticmethod
    def polar(phi, radius = 1.0):
        """
        Convert polar coordinates into a Vector2D
        """
        return Vector2D(radius * math.cos(phi), radius * math.sin(phi))
    
    
    pass


#BEGIN HELPER FUNCTIONS
# these functions are used by AutomatonGraphic & Co
# to calculate various things

def testPointNearSegment(p1, p2, q, dist):
    """Return true iff the point q is not further than dist away from the segment
    defined by the start and end points p1 and p2"""
    
    # do a simple normal projection
    v1 = q - p1
    v2 = p2 - p1

    if abs(v2) == 0:
        return False

    v3 = q - p2

    # check if the point is above the segment at all
    # example:
    #   *      *
    # -----      -----
    #  OK        NOT OK
    if v2 * v1 < 0:
        return False
    if (-v2) * v3 < 0:
        return False

    # calculate the squared distance
    sqdist =  v1 * v1 - ((v1 * v2)**2) / (v2 * v2)

    if sqdist > dist ** 2:
        return False
    return True

def calcCircleRayIntersection(p1, p2, radius, offset = 0.0):
    """
    Calculate the position where the segment defined by positions
    p1 and p2 intersects the circle with center p1 and the given radius
    """

    dir = p2 - p1
    dist = abs(p2 - p1)

    # normalize the vector
    if dist == 0.0:
        # prevent division by zero
        dir = Vector2D(1.0, 0.0)
    else:
        dir = dir / dist

    return p1 + dir * (radius + offset)
#END HELPER FUNCTIONS
