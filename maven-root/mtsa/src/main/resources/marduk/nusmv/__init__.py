"""
NuSMV python wrapper package - 2007 Alessandro Mariotti, Marco Pensallorto 
"""
VERBOSE = False #True or False

if VERBOSE:
    print __doc__

__all__ = [
    'be',
    'bmc',
    'cmd',
    'compile',
    'dag',
    'dd',
    'enc',
    'ltl',
    'mc',
    'node',
    'opt',
    'parser',
    'prop',
    'rbc',
    'sat',
    'set',
    'simulate',
    'smgame',
    'trans',
    'globals',
    'utils'
 ]

if VERBOSE: print "Importing utils (lower level package)"
import utils
if VERBOSE: print "Importing sm (Main package)"
import  smgame
