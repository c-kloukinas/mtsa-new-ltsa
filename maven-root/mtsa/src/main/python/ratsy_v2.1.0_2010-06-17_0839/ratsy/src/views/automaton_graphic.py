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

import gtk
import math
from math import pi, sqrt
import cairo

import pango
import pangocairo
import re

#import helper functions
from models.automaton_editor import Vector2D
from utils.mathutils import testPointNearSegment, \
    calcCircleRayIntersection



class AutomatonGraphic (object):

    """
    This class draws an automaton to a cairo context. The
    cairo context may be set before drawing and released afterwards.
    """

    # TODO possibly store the automaton

    def __init__(self, graphic_ctx):
        self.gc = graphic_ctx
        pass
    
    def findClickedStates(self, automaton, pos):
        """
        Returns a list of all states that are clicked on at pos
        """
        # check each state if it has been clicked on,
        # storing the results in a list

        self.gc.startClickTest()
        
        near_list = []
        for state in automaton.states:
            graphic = StateGraphic(self.gc, state)
            if graphic.testClicked(pos):
                near_list.append(state)
                pass
            pass
        self.gc.stopClickTest()
        
        return near_list
    
    def findClickedEdges(self, automaton, pos):
        """
        Return a list of all edges that are clicked on at pos
        """

        self.gc.startClickTest()
        near_list = []
        for edge in automaton.edges:
            if self.createEdgeGraphic(edge).testClicked(pos):
                near_list.append(edge)
                pass
            pass
        self.gc.stopClickTest()
                        
        return near_list


    def findClickedWaypoints(self, automaton, pos):
        """
        Return a list of clicked waypoints
        """

        self.gc.startClickTest()
        near_list = []
        for edge in automaton.edges:
            graphic = self.createEdgeGraphic(edge)
            # one edge may contain more than one clicked waypoint
            near_list.extend(graphic.getClickedWaypoints(pos))
            pass
        for state in automaton.states:
            graphic = self.createStateGraphic(state)
            near_list.extend(graphic.getClickedWaypoints(pos))
            pass

        self.gc.stopClickTest()

        return near_list

    def findClickedSegment(self, edge, pos):
        """
        Return the index of the clicked segment of a segment edge. This wont
        work with circulare edges
        """
        self.gc.startClickTest()
        ret =  self.createEdgeGraphic(edge).getClickedSegment(pos)
        self.gc.stopClickTest()
        return ret
        

    def setup_context(self, ctx, x, y, width, height):
        """
        Setup the context for drawing
        """
        # clipping, background color
        ctx.rectangle(x, y, width, height)
        ctx.set_source_rgb(1.0, 1.0, 1.0)
        ctx.fill_preserve()
        ctx.clip()

        # store ctx for drawing
        self.gc.setCairoCtx(ctx)

        pass
        
    def createEdgeGraphic(self, edge):
        # choose an appropriate EdgeGraphic
        if edge.dst is None:
            return DefaultEdgeGraphic(self.gc, edge)
        if edge.src == edge.dst:
            return CircleEdgeGraphic(self.gc, edge)
        return SegmentEdgeGraphic(self.gc, edge)

    def createStateGraphic(self, state):
        return StateGraphic(self.gc, state)

    def release_context(self):
        self.gc.releaseCairoCtx()
        pass

    def drawAutomaton(self, automaton):
        """
        Draws the automaton to a previously set cairo context
        """
        assert self.gc.cairo_ctx
        
        for state in automaton.states:
            self.createStateGraphic(state).draw()
            pass
        
        for edge in automaton.edges:
            self.createEdgeGraphic(edge).draw()
        
        pass
    
    pass

class GraphicContext (object):

    """
    Class to store graphic parameters associated with
    the drawing of the automaton
    """
    
    def __init__(self, scale):
        self.cairo_ctx = None
        self._automaton = None

        self.scale = scale
        self.gridsize = 0.0
        
        self.min_width = 0
        self.min_height = 0

        self._click_point = None
        self._clicked = False
        self._click_test = False
        pass

    # hooks to determine the size of the drawn area
    def _fill_hook(self):
        """
        Hook method for the proxied cairo methods
        """
        x1, y1, x2, y2 = self.cairo_ctx.fill_extents()
        self.updateSize(x2, y2)
        if self._click_point and self._click_test:
            x, y = self._click_point
            if self.cairo_ctx.in_fill(x, y):
                self._clicked = True
                pass
            pass
        pass

    def _stroke_hook(self):
        """
        Hook method for the proxied cairo methods
        """
        x1, y1, x2, y2 = self.cairo_ctx.stroke_extents()
        self.updateSize(x2, y2)
        if self._click_point and self._click_test:
            x, y = self._click_point
            if self.cairo_ctx.in_stroke(x, y):
                self._clicked = True
                pass
            pass
        pass

    # PROXY methods for the cairo context
    def fill(self):
        """
        Proxy method for the cairo context.
        Calls the _fill_hook method to do size calculations and click tests
        """
        self._fill_hook()
        self.cairo_ctx.fill()
        pass

    def fill_preserve(self):
        """
        Proxy method for the cairo context.
        Calls the _fill_hook method to do size calculations and click tests
        """
        self._fill_hook()
        self.cairo_ctx.fill_preserve()
        pass

    def stroke(self):
        """
        Proxy method for the cairo context.
        Calls the _stroke_hook method to do size calculations and click tests
        """
        self._stroke_hook()
        self.cairo_ctx.stroke()
        pass

    def stroke_preserve(self):
        """
        Proxy method for the cairo context.
        Calls the _stroke_hook method to do size calculations and click tests
        """
        self._stroke_hook()
        self.cairo_ctx.stroke_preserve()
        pass

    def updateSize(self, width, height):
        """
        Notify the context about a minimum size to view
        all objects. This information can later be used
        to set the size accordingly
        """
        self.min_width = max(width, self.min_width)
        self.min_height = max(height, self.min_height)
        return

    def resetSize(self):
        """
        Reset the current minimum size to zero
        """
        self.min_width = 0
        self.min_height = 0
        return

    def resetClickTest(self, pos = None):
        """
        Reset the status and optionally the position of the click test.
        Immediately after this method wasClicked() will return False.
        If pos is set, the position to test is reset to pos.
        """
        if pos:
            self._click_point = pos
            pass
        self._clicked = False
        pass

    def startClickTest(self, pos = None):
        """
        Initialize the cairo context to do a click test.
        Any drawing commands proxied during a click test will
        not be drawn but checked against pos instead. If pos is inside the affected area for any command
        wasClicked() will return true
        The position to test may be reset with resetClickTest()
        During a click test the cairo context may not be set or released.
        """
        s = cairo.ImageSurface(cairo.FORMAT_RGB24, 10, 10)
        self.setCairoCtx(cairo.Context(s))
        self.cairo_ctx.set_line_width(self.linewidth * 4.0)
        self._click_point = pos
        self._click_test = True
        pass
    
    def stopClickTest(self):
        """
        Stops the click test and releases the temporary cairo context
        """
        self._click_test = False
        self._click_point = None
        self.releaseCairoCtx()
        pass

    def wasClicked(self):
        """
        Returns true if any drawing command would have affected the
        position set with startClickTest or resetClickTest since
        the last reset of the test.
        """
        return self._clicked
    
    
    def getMinWidth(self):
        return int(self.min_width / self.scale)
    def getMinHeight(self):
        return int(self.min_height / self.scale)
    
    def _getScale(self):
        return self._scale
    def _setScale(self, scale):
        self._scale = scale

        # calculate the parameters for drawing from the scaling
        self.radius = 25.0
        self.wp_radius = self.radius / 8.0
        self.linewidth = 2.5
        self.arrowlen = 7.5
        self.arrowwidth = 4.0

        self.setupFont()
        return
    scale = property(_getScale, _setScale)

    def setGridsize(self, value):
        """
        Set the gridsize in multiples of linewidth,
        zero means no grid
        """
        self.gridsize = float(value) * self.linewidth
        pass

    def translatePosition(self, x, y):
        """
        Translate from absolute coordinates (as sent by button click
        events) to coordinates used by the automaton
        """
        return (x * self.scale, y * self.scale)
    
    # The following methods should only be called from
    # the class AutomatonGraphic
    
    def setCairoCtx(self, ctx):
        """
        Set the cairo context for later drawing. Also sets
        up scaling, etc.
        """
        if ctx == None:
            return self.releaseCairoCtx()

        if self._click_test:
            raise ValueError("Click test is running, stop it to do normal drawing")
        
        self.cairo_ctx = ctx
        ctx.save()

        # set up scaling
        ctx.scale(1/self.scale, 1/self.scale)
        ctx.set_line_width(self.linewidth)

        # not necessary any more (pango handles the font)
        #ctx.set_font_size(self.radius * 0.5)        
        pass

    def releaseCairoCtx(self):
        """
        Release the cairo context
        """
        if self.cairo_ctx == None:
            return

        if self._click_test:
            raise ValueError("Click test is running, stop it to do normal drawing")
        
        self.cairo_ctx.restore()
        self.cairo_ctx = None
        pass

    def setupFont(self):
        """
        Internal method used to set up the font
        """
        self.font_description = pango.FontDescription()
        self.font_description.set_family("serif")
        self.font_description.set_weight(400)
        self.font_description.set_absolute_size(self.radius * self.scale * pango.SCALE * 0.5)
        pass
    
    pass



class GraphicEntity (object):

    """
    Class representing an abstract drawable object
    """
    
    def __init__(self, graphic_ctx):
        # locally store the graphic context
        self.gc = graphic_ctx
        pass
    
    def draw(self):
        """
        Draw the Graphic Entity using the specified GraphicContext gc
        """
        # virtual
        assert self.gc.cairo_ctx != None
        pass

    def testClicked(self, p, dist = None):
        """
        Test if the Vector2D p is nearer than dist to the entity
        using the parameters from gc. The cairo context from gc is not
        usend and may be None
        """
        self.gc.resetClickTest(p)
        self.draw()
        return self.gc.wasClicked()

    def getClickedWaypoints(self, p, dist = None):
        """
        Return a list of waypoints associated with this entity that were clicked on
        """
        # virtual
        return []

    def parseMarkup(self, text):
        """
        Parse a string, highlighting any parameters of the form %{name} in it for pango.
        Returns a tuple (text, attr_list) that may be used with pango
        """
        pattern = "%{([A-Za-z_][A-Za-z0-9_]*)}"
        pattern = re.compile(pattern)
        attr_list = pango.AttrList()

        # string will be shortened by the replacements,
        # so this variable holds the necessary correction offset for indices
        
        # using a class as a workaround for an UnboundLocalError when trying to change
        # local variables inside repl
        class Correction:
            c = 0
            pass
        correction = Correction()

        def repl(match):
            replacement = match.expand("\\1")
            start = match.start() - correction.c
            end = match.start() - correction.c + len(replacement)
            #attr_list.insert(pango.AttrFamily("Monospace", start, end))
            attr_list.insert(pango.AttrWeight(pango.WEIGHT_BOLD, start, end))
            attr_list.insert(pango.AttrForeground(0, int(0.8*65535), 0, start, end))
            correction.c += match.end() - match.start() - len(replacement)
            return replacement

        result_text = re.sub(pattern, repl, text)
        return (result_text, attr_list)
    
    def drawLabel(self, pos, label, base = "center"):
        """
        Draw Label with the basepoint (center, topleft, bottomleft, etc) positioned at pos
        """
        ctx = self.gc.cairo_ctx
        assert(ctx != None)
        ctx.save()

        ctx = pangocairo.CairoContext(ctx)
        
        layout = ctx.create_layout()

        layout.set_font_description(self.gc.font_description)
        text, attr_list = self.parseMarkup(label)
        
        layout.set_text(text)
        layout.set_attributes(attr_list)

        width, height = layout.get_pixel_size()

        
        if base == "center":
            position = Vector2D(pos.x - width/2.0, pos.y - height/2.0)
        elif base == "topleft":
            position = pos
        elif base == "bottomleft":
            position = Vector2D(pos.x, pos.y - height)
        elif base == "topright":
            position = Vector2D(pos.x - width, pos.y)
        elif base == "bottomright":
            position = Vector2D(pos.x - width, pos.y - height)
        else:
            raise ArgumentError("invalid base")

        ctx.move_to(position.x, position.y)
        ctx.show_layout(layout)
        self.gc.fill()
        ctx.new_path()
        
        self.gc.cairo_ctx.restore()
        pass

    def drawArrowhead(self, taildir, headpos):
        """
        Draw an arrowhead at pos with its tail pointing to dir
        """
        ctx = self.gc.cairo_ctx
        assert(ctx != None)
                
        if taildir == headpos:
            taildir = headpos + Vector2D(1.0, 0.0)
        
        tail_head = headpos - taildir
        
        # length of the vector dir -> pos
        length = abs(tail_head)

        # point 1 is at the tail of the arrow
        p1 = headpos - tail_head / length * self.gc.arrowlen

        # the vector dir->pos is rotated by 90 degrees to the left and right
        p2 = p1 + tail_head.rotateRight() / length * (self.gc.arrowwidth / 2)
        p3 = p1 + tail_head.rotateLeft() / length * (self.gc.arrowwidth / 2)

        ctx.move_to(*headpos)
        ctx.line_to(*p2)
        ctx.line_to(*p3)
        ctx.close_path()
        self.gc.fill_preserve()
        self.gc.stroke()
        pass

    def drawWaypoint(self, wp):
        """
        Draw the WaypointModel wp
        """
        ctx = self.gc.cairo_ctx
        
        ctx.save()

        wp_position = self.alignWaypointToGrid(wp.position)

        # draw a small filled circle
        ctx.set_source_rgb(*wp.color)
        ctx.arc(wp_position.x, wp_position.y, self.gc.wp_radius, 0, 2*pi)
        self.gc.fill()

        ctx.restore()
        pass
    
    def alignToGrid(self, pos):
        """
        Align a point to the grid (if there is one).
        Returns the aligned point, or the original point if the is no grid
        """
        if self.gc.gridsize == 0.0:
            return pos
        
        gridsize = self.gc.gridsize
        x = pos.x / gridsize
        y = pos.y / gridsize
        return Vector2D(round(x) * gridsize,
                        round(y) * gridsize)


    def alignWaypointToGrid(self, pos):
        """
        Special version of alignToGrid that should be used for waypoint positions
        pos should be a Vector2D
        """
        return self.alignToGrid(pos)
    
    pass

class StateGraphic (GraphicEntity):

    def __init__(self, gc, state):
        GraphicEntity.__init__(self, gc)
        self.setState(state)
        pass

    def setState(self, state):
        self.state = state
        pass

    def getClickedWaypoints(self, pos, dist = None):
        if not self.areWaypointsVisible():
            return []
        self.gc.resetClickTest(pos)
        self.drawWaypoint(self.state.default_waypoint)
        if self.gc.wasClicked():
            return [ self.state.default_waypoint ]
        return []
        
        if dist is None:
            dist = 2.0
            pass

        if abs(self.alignWaypointToGrid(self.state.default_waypoint.position) - pos) <= self.gc.wp_radius + dist:
            return [ self.state.default_waypoint ]
        return []
    
    def draw(self):
        """
        Draw a circle representing the state,
        and an optional standard transition
        """
        GraphicEntity.draw(self)
        ctx = self.gc.cairo_ctx
        state = self.state
        
        ctx.save()

        state_position = self.alignToGrid(state.position)
        
        # draw a black circle, filled with light gray
        ctx.arc(state_position.x, state_position.y, self.gc.radius, 0, 2*pi)
        ctx.set_source_rgb(0.9,0.9,0.9)
        self.gc.fill_preserve()

        
        ctx.set_source_rgb(*state.color)
        self.gc.stroke()

        if state.accepting:
            ctx.arc(state_position.x, state_position.y, self.gc.radius - 2*self.gc.linewidth, 0, 2*pi)
            self.gc.stroke()
            pass
        
        self.drawLabel(state_position, state.name, "center")

        # if this is an initial state, draw an incoming arrow
        if state.initial:
            headpos = state_position - Vector2D(self.gc.radius + self.gc.linewidth, 0.0)
            taildir = headpos - Vector2D(1.0, 0.0)
            self.drawArrowhead(taildir, headpos)
            pass

        ctx.restore()
        pass

    def alignWaypointToGrid(self, pos):
        # keeps the distance between State and waypoint constant
        dist = pos - self.state.position
        return self.alignToGrid(self.state.position) + dist

    def areWaypointsVisible(self):
        """
        Return True if the waypoint should be shown
        """
        # visible if either the state or the waypoint is selected
        return (self.state.selected or self.state.default_waypoint.selected)

    
    pass
        

class EdgeGraphic (GraphicEntity):

    def __init__(self, gc, edge):
        GraphicEntity.__init__(self, gc)
        self.setEdge(edge)
        pass

    def setEdge(self, edge):
        self.edge = edge
        self.label_pos, self.label_base = self.calcLabelPosition()
        pass

    def draw(self):
        """
        Draw the edge (including edge, label, etc)
        """
        GraphicEntity.draw(self)
        
        ctx = self.gc.cairo_ctx
        ctx.save()

        ctx.set_source_rgb(*self.edge.color)
        ctx.set_line_join(cairo.LINE_JOIN_ROUND)

        self.drawEdge()
        
        if self.areWaypointsVisible():
            for wp in self.edge.waypoints:
                self.drawWaypoint(wp)
                pass
            pass

        label = "None"
        if self.edge.condition != None:
            label = self.edge.condition.makeLabel(self.edge.automaton.variables)
        self.drawLabel(self.label_pos, label, self.label_base)
        
        ctx.restore()
        pass

    def getClickedWaypoints(self, pos, dist = None):
        """
        Return a list of visible waypoints near pos
        """
        if not self.areWaypointsVisible():
            return []
        
        near_list = []    
        for wp in self.edge.waypoints:
            self.gc.resetClickTest(pos)
            self.drawWaypoint(wp)
            if self.gc.wasClicked():
                near_list.append(wp)
                pass
            pass
        return near_list


    # PRIVATE METHODS
    def drawEdge(self):
        """
        Draw the edge (without label, waypoints)
        """
        pass
    
    def calcStateWaypoint(self, gc, state, edge):
        """
        Calculates the point the edge should start/end in
        """
        if state == edge.src:
            start = self.alignToGrid(edge.src.position)
            end = self.alignToGrid(edge.dst.position)
            if len(edge.waypoints) > 0:
                end = self.alignWaypointToGrid(edge.waypoints[0].position)
                pass
        elif state == edge.dst:
            start = self.alignToGrid(edge.dst.position)
            end = self.alignToGrid(edge.src.position)
            if len(edge.waypoints) > 0:
                end = self.alignWaypointToGrid(edge.waypoints[len(edge.waypoints)-1].position)
                pass
        else:
            raise ArgumentError("state is not part of edge")
            pass

        return (calcCircleRayIntersection(start, end, gc.radius,
                                          gc.linewidth/2))
    
    def areWaypointsVisible(self):
        """
        Return True if the waypoints should be shown
        """

        # they are visible if either the edge or any waypoint is selected
        if self.edge.selected:
            return True
        for wp in self.edge.waypoints:
            if wp.selected:
                return True
            pass
        return False
    
    pass

class DefaultEdgeGraphic (EdgeGraphic):

    def __init__(self, gc, edge):
        EdgeGraphic.__init__(self, gc, edge)
        pass

    def setEdge(self, edge):
        EdgeGraphic.setEdge(self, edge)
        pass

    def draw(self):
        if self.edge.automaton.autocomplete and not self.edge.condition.bdd.isZero():
            return EdgeGraphic.draw(self)
    
    def calcLabelPosition(self):

        # calculate the normalized edge direction vector, and the edge length
        state_position = self.alignToGrid(self.edge.src.position)
        wp_position = self.alignWaypointToGrid(self.edge.waypoints[0].position)
        
        
        # calculate the normalized edge direction vector, and the edge length
        direction = wp_position - state_position
        length = abs(direction) - self.gc.radius
        direction /= abs(direction)

        # calculate the labelposition
        base_choices = [ "topright", "topleft", "topright", "topleft" ]
        turn_choices = [ 1.0, -1.0, -1.0, 1.0 ]
        choice = direction.getQuadrant() - 1
        base = base_choices[choice]
        turn = turn_choices[choice]

        label_position = state_position + direction * (length * self.edge.labelpos + self.gc.radius) + \
            turn * direction.rotateLeft() * self.gc.linewidth
        
        return (label_position, base)
    
    def drawEdge(self):
        ctx = self.gc.cairo_ctx

        # calculate the normalized edge direction vector, and the edge length
        state_position = self.alignToGrid(self.edge.src.position)
        wp_position = self.alignWaypointToGrid(self.edge.waypoints[0].position)
                
        direction = wp_position - state_position
        length = abs(direction) - self.gc.radius
        direction /= abs(direction)

        # draw the arrow
        ctx.move_to(*(state_position + direction * self.gc.radius))
        ctx.rel_line_to(*(direction * length))
        self.gc.stroke()
        self.drawArrowhead(state_position, state_position + direction * (length + self.gc.radius))
        
        # draw the default waypoint
        if self.areWaypointsVisible():
            self.drawWaypoint(self.edge.src.default_waypoint)
        pass

    def areWaypointsVisible(self):
        if self.edge.selected or self.edge.waypoints[0].selected:
            return True
        return False

    def alignWaypointToGrid(self, pos):
        # keeps the distance between src State and waypoint constant
        dist = pos - self.edge.src.position
        return self.alignToGrid(self.edge.src.position) + dist

    pass
        

class SegmentEdgeGraphic (EdgeGraphic):

    def __init__(self, gc, edge):
        EdgeGraphic.__init__(self, gc, edge)
        pass

    def setEdge(self, edge):
        self.segment_points = self.getSegmentPathFromEdge(self.gc,
                                                          edge)
        EdgeGraphic.setEdge(self, edge)
        pass

    

    def getClickedSegment(self, pos, dist = None):
        """
        Return the index of the first segment near pos (distance <= linewidth)
        starting at 0, or -1 if pos is not near any segment
        """
        if dist == None:
            dist = self.gc.linewidth

        pointlist = self.segment_points

        startpos = pointlist[0]

        for i in range(1, len(pointlist)):
            if testPointNearSegment(startpos, pointlist[i], pos, dist):
                return i-1
            startpos = pointlist[i]

        return -1

    def drawEdge(self):
        ctx = self.gc.cairo_ctx

        pointlist = self.segment_points

        # draw the segments
        ctx.new_path()
        ctx.move_to(*pointlist[0])
        for p in pointlist:
            ctx.line_to(*p)
            pass
        self.gc.stroke()

        self.drawArrowhead(pointlist[-2], pointlist[-1])
        pass
    
    def getSegmentPathFromEdge(self, gc, edge):
        # returns a list of points of at least length 2 which describe
        # the segments that make up the edge

        # allowed number of waypoints [0, infinity)

        pointlist = []
        pointlist.append(self.calcStateWaypoint(gc, edge.src, edge))

        for wp in edge.waypoints:
            pointlist.append(self.alignWaypointToGrid(wp.position))
            pass

        pointlist.append(self.calcStateWaypoint(gc, edge.dst, edge))
        return pointlist

    def calcLabelPosition(self):
        
        edge = self.edge
        points = self.segment_points
        gc = self.gc

        # the integer portion of labelpos sets the segment
        # to attach the label to
        segment_index = int(math.floor(edge.labelpos))

        srcpos = points[segment_index]
        dstpos = points[segment_index + 1]

        # to prevent division by zero
        if dstpos == srcpos:
            dstpos = srcpos + Vector2D(gc.linewidth, 0)
            pass

        edge_vector = dstpos - srcpos
        base = ""
        factor = edge.labelpos - math.floor(edge.labelpos)

        # the reference point of the label depends on the quadrant the edge_vector is in
        base_choices = [ "topright", "topleft", "topright", "topleft" ]
        turn_choices = [ 1.0, -1.0, -1.0, 1.0 ]

        choice = edge_vector.getQuadrant() - 1
        base = base_choices[choice]
        turn = turn_choices[choice]

        # go a fraction of the way (factor) between srcpos and destpos
        # then step a small distance (linewidth) to the right
        label_position = srcpos + edge_vector * factor + (edge_vector.rotateLeft() / abs(edge_vector) * turn * gc.linewidth)

        return (label_position, base)
    
    pass

class CircleEdgeGraphic(EdgeGraphic):
    
    def __init__(self, gc, edge):
        assert(edge.src == edge.dst)
        EdgeGraphic.__init__(self, gc, edge)
        pass

    def setEdge(self, edge):
        # calculate the parameters

        self.center, self.radius, \
            self.start_angle, self.stop_angle, \
            self.stop_point, self.tangent_point = self.getCirclePathFromEdge(self.gc, edge)
        
        EdgeGraphic.setEdge(self, edge)
        pass

    def drawEdge(self):
        EdgeGraphic.drawEdge(self)
        
        ctx = self.gc.cairo_ctx

        ctx.new_path()
        ctx.arc(self.center.x, self.center.y,
                self.radius, self.start_angle, self.stop_angle)
        
        self.gc.stroke()
        
        self.drawArrowhead(self.tangent_point,
                           self.stop_point)

        pass

    
    def calcLabelPosition(self):

        factor = self.edge.labelpos
        labelpos = self.center + (self.radius + self.gc.linewidth ) * Vector2D.polar( self.start_angle
                                                                                      + (self.stop_angle - self.start_angle) * factor )
        
        base_choices = [ "topleft", "topright", "bottomright", "bottomleft" ]

        choice = (labelpos - self.center).getQuadrant() - 1
        base = base_choices[choice]

        return (labelpos, base)

    def alignWaypointToGrid(self, pos, edge = None):
        # keeps the distance between State and waypoint constant
        if edge is None:
            edge = self.edge
            pass

        dist = pos - edge.src.position
        return self.alignToGrid(edge.src.position) + dist

    
    def getCirclePathFromEdge(self, gc, edge):
        # return the tuple (center, radius, start_angle, stop_angle, stop_point, tangent_point) for the path
        # angle is in radians

        # allowed number of waypoints: [0,1]
        # only allowed when source and dest state are the same

        if edge.src != edge.dst:
            raise ArgumentError("Different states for source and dest")
        if len(edge.waypoints) > 1:
            raise ArgumentError("Only zero or one waypoint allowed")


        
        statepos = self.alignToGrid(edge.src.position)
        indentation_factor = 3.0 / 4.0
        if len(edge.waypoints) == 1:
            waypoint_position = self.alignWaypointToGrid(edge.waypoints[0].position,
                                                         edge)
            radiusdir = waypoint_position - statepos
            newlen = (gc.radius * indentation_factor + abs(radiusdir)) / 2.0
            radiusvector = radiusdir * newlen / abs(radiusdir)

            center = statepos + radiusvector
        else:
            center = statepos + 2 * gc.radius * Vector2D(1.0, 0.0)

        radius = abs(center - statepos) - gc.radius * indentation_factor


        # the start and stop angle satisfies:
        # a*cos(phi)+b*sin(phi) = deltax * cos(phi) + deltay * sin(phi) = (R^2 - r^2 - d^2) / (2*r) = K
        # where R is the radius of the state circle, r is the radius calculated above,
        # d is the distance of the centers of both circles, deltax and deltay are the
        # distanced between the centers in x and y direction resp.
        # obviously deltax^2 + deltay^2 = d^2

        R = gc.radius
        r = radius
        a = center.x - statepos.x
        b = center.y - statepos.y
        K = (R**2 - r**2 - a**2 - b**2) / (2*r)

        # solution of the above equation
        try:
            u1 = (a*K + sqrt(a**2 * K**2 + (a**2 + b**2) * (- K**2 + b**2)))/ (a**2 + b**2)
            u2 = (a*K - sqrt(a**2 * K**2 + (a**2 + b**2) * (- K**2 + b**2)))/ (a**2 + b**2)       

            if u1 == u2:
                u1 = u2 - 0.005
                pass
            start = math.acos(u2)
            stop = math.acos(u1)

            adj_start = False
            adj_stop = False

            # adjust if we got the wrong one
            if abs(abs(radius * Vector2D.polar(stop) + center - statepos) - gc.radius) > gc.linewidth / 10.0:
                adj_stop = True
                stop = - math.acos(u1)
                pass
            if abs(abs(radius * Vector2D.polar(start) + center - statepos) - gc.radius) > gc.linewidth / 10.0:
                adj_start = True
                start = - math.acos(u2)
                pass

            # swap start and stop in certain cases
            # this works, so don't touch it
            if (adj_start and adj_stop) or (adj_start and abs(start) < math.pi / 2) or (adj_stop and stop < - math.pi / 2):
                tmp = stop
                stop = start
                start = tmp
                pass
        except ValueError:
            # math domain error
            start = 0.0
            stop = 0.4

        if stop < start:
            stop += 2* math.pi
        
        stop_point = center + radius * Vector2D.polar(stop)
        tangent_point = stop_point + (stop_point - center).rotateRight()
        
        
        return (center, radius, start, stop, stop_point, tangent_point)
    
    pass




