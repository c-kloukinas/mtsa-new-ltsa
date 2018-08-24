package ltsa.lts;

import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Stack;
import java.util.Vector;

/* -----------------------------------------------------------------------*/

public class LabelSet {
    boolean isConstant=false;
    Vector labels;     // list of unevaluates ActionLabelss, null if this is a constant set
    Vector<String> actions;    // list of action names for an evaluated constant set
    Stack guard;

    static Hashtable constants; // hashtable of constant sets, <string,LabelSet>

    public LabelSet(Symbol s, Vector<ActionLabels> lbs) {
        labels = lbs;
        if(constants.put(s.toString(),this)!=null) {
            Diagnostics.fatal("duplicate set definition: "+s,s);
        }
        actions = getActions(null);  // name must be null here
        isConstant=true;
        labels = null;
    }
    public LabelSet(Symbol s, Vector<ActionLabels> lbs, Stack guard) {
        labels = lbs;
        this.guard = guard;
        if(constants.put(s.toString(),this)!=null) {
            Diagnostics.fatal("duplicate set definition: "+s,s);
        }
        actions = getActions(null);  // name must be null here
        isConstant=true;
        labels = null;
    }


    public LabelSet(Vector lbs) {
        labels = lbs;
    }

    public Vector<String> getActions(Hashtable params) {
        Vector<String> actions2 = getActions(null,params);
		return actions2;
    }

    public Vector<String> getActions(Hashtable locals, Hashtable params) {
      if (isConstant) return actions;
      if (labels ==null) return null;
      Vector<String> v = new Vector<String>();
      Hashtable dd = new Hashtable(); // detect and discard duplicates
      Hashtable mylocals = locals!=null?(Hashtable)locals.clone() : new Hashtable();
      Enumeration<ActionLabels> e = labels.elements();
      Hashtable myparams = params!=null?(Hashtable)params.clone() : new Hashtable();
      while (e.hasMoreElements()) {
         ActionLabels l = e.nextElement();
         l.initContext(mylocals,myparams);
         while(l.hasMoreNames()) {
            String s = l.nextName();
            if (!dd.containsKey(s)
                    && (guard==null ||  Expression.evaluate(guard,mylocals,myparams).intValue()!=0)
                    && (l.guard==null ||  Expression.evaluate(l.guard,mylocals,myparams).intValue()!=0)){
                v.addElement(s);
                dd.put(s,s);
            }
         }
         l.clearContext();
      }
      return v;
    }

    // >>> AMES: Enhanced Modularity
    public static Hashtable getConstants() {
    	return constants;
    }
    // <<< AMES

}
