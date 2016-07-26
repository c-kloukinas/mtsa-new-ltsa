package MTSA2RATSY.util;

import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.signal.Signal;

public class RATSYFormulaConstants {
	public static String STATE_PREFIX		= "s_";
	public static String FLUENT_PREFIX		= "f_";	
	//dummy signals
	public static Signal ONE_SIGNAL		= new Signal("1", true);
	public static Signal ZERO_SIGNAL	= new Signal("0", true);
	public static Signal TRUE_SIGNAL	= new Signal("TRUE", true);
	public static Signal FALSE_SIGNAL	= new Signal("FALSE", true);
	//system turn signal
	public static Signal SYSTEM_TURN_SIGNAL	= new Signal("sys_turn", false);
	//operators
	public static Operator EQUAL_OPERATOR	= new Operator("=");
	public static Operator AND_OPERATOR		= new Operator("&amp;&amp;");
	public static Operator OR_OPERATOR		= new Operator("||");
	public static Operator IMPLIES_OPERATOR	= new Operator("-&gt;");
	public static Operator NEXT_OPERATOR	= new Operator("X");
	public static Operator ALWAYS_OPERATOR	= new Operator("G");
	public static Operator EVENTUALLY_OPERATOR= new Operator("F");
	public static Operator EMPTY_OPERATOR	= new Operator(" ");
	public static Operator NEGATION_OPERATOR	= new Operator("!");
}
