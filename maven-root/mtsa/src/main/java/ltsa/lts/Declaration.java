package ltsa.lts;

import java.io.File;
import java.math.BigDecimal;
import java.util.*;
import java.util.Map.Entry;


/* -----------------------------------------------------------------------*/

public abstract class Declaration {
    public final static int TAU = 0;
    public final static int TAU_MAYBE = 1;
    public final static int ERROR = -1;
    public final static int STOP = 0;
    public final static int SUCCESS = 1;

    public void explicitStates(StateMachine m) {
    }

    ;

    public void crunch(StateMachine m) {
    }

    ; // makes sure aliases refer to the same state

    public void transition(StateMachine m) {
    }

    ;
}

/* -----------------------------------------------------------------------*/

/* -----------------------------------------------------------------------*/


/* -----------------------------------------------------------------------*/

class SeqProcessRef {
    Symbol name;
    Vector actualParams;

    static LTSOutput output;

    SeqProcessRef(Symbol n, Vector params) {
        name = n;
        actualParams = params;
    }

    CompactState instantiate(Hashtable locals, Hashtable constants) {
        //compute parameters
        Vector<Value> actuals = paramValues(locals, constants);
        String refname = (actuals == null) ? name.toString() : name.toString() + StateMachine.paramString(actuals);
        // have we already compiled it?
        CompactState mach = LTSCompiler.compiled.get(refname);
        if (mach == null) {
            // we have not got one so first see if its a defined process
            ProcessSpec p = (ProcessSpec) LTSCompiler.processes.get(name.toString());
            if (p != null) {
                p = p.myclone();
                if (actualParams != null) {  //check that parameter arity is correct
                    if (actualParams.size() != p.parameters.size())
                        Diagnostics.fatal("actuals do not match formal parameters", name);
                }
                StateMachine one = new StateMachine(p, actuals);
                mach = one.makeCompactState();
                output.outln("-- compiled:" + mach.name);
            }
        }
        if (mach == null) {
            CompositionExpression ce = (CompositionExpression) LTSCompiler.composites.get(name.toString());
            if (ce != null) {
                CompositeState cs = ce.compose(actuals);
                mach = cs.create(output);
            }
        }
        if (mach != null) {
            LTSCompiler.compiled.put(mach.name, mach);  // add to compiled processes
            if (!mach.isSequential())
                Diagnostics.fatal("process is not sequential - " + name, name);
            return mach.myclone();
        }
        Diagnostics.fatal("process definition not found- " + name, name);
        return null;
    }

    private Vector<Value> paramValues(Hashtable locals, Hashtable constants) {
        if (actualParams == null) return null;
        Enumeration e = actualParams.elements();
        Vector<Value> v = new Vector<Value>();
        while (e.hasMoreElements()) {
            Stack stk = (Stack) e.nextElement();
            v.addElement(Expression.getValue(stk, locals, constants));
        }
        return v;
    }

}


/* -----------------------------------------------------------------------*/
class ProbabilisticChoiceElement extends ChoiceElement {
    Map<BigDecimal, List<StateExpr>> probabilisticChoices = new HashMap<BigDecimal, List<StateExpr>>();    // Map<BigDecimal, StateExpr>
    int bundle = ProbabilisticTransition.NO_BUNDLE;

    public ProbabilisticChoiceElement(ChoiceElement elem) {
        this.action = elem.action;
        this.guard = elem.guard;
        this.stateExpr = elem.stateExpr;
    }

    public void addProbabilisticChoice(BigDecimal prob, int bundle, StateExpr stateEx) {
        this.bundle = bundle;

        List<StateExpr> probTrans = probabilisticChoices.get(prob);
        if (probTrans == null) {
            probTrans = new ArrayList<StateExpr>();
            probabilisticChoices.put(prob, probTrans);
        }
        probTrans.add(stateEx);
    }

    private void add(int from, Hashtable locals, StateMachine m, ActionLabels action) {
        action.initContext(locals, m.constants);
        while (action.hasMoreNames()) {
            String s = action.nextName();
            Symbol e = new Symbol(Symbol.IDENTIFIER, s);
            if (!m.alphabet.containsKey(s))
                m.alphabet.put(s, m.eventLabel.label());
            endProbabilisticTransition(from, e, locals, m);
        }
        action.clearContext();
    }

    private void endProbabilisticTransition(int from, Symbol e, Hashtable locals, StateMachine m) {
        for (Object o1 : probabilisticChoices.entrySet()) {
            Entry entry = (Entry) o1;
            Collection stExCol = (Collection) entry.getValue();
            for (Object o2 : stExCol) {
                StateExpr stEx = (StateExpr) o2;
                // stEx.endTransition(from, e, locals, m);
                stEx.endProbabilisticTransition(from, e, locals, m,
                        (BigDecimal) entry.getKey(), bundle);
            }
        }
    }

    private void add(int from, Hashtable locals, StateMachine m, String s) {
        Symbol e = new Symbol(Symbol.IDENTIFIER, s);
        if (!m.alphabet.containsKey(s))
            m.alphabet.put(s, m.eventLabel.label());
        // stateExpr.endTransition(from, e, locals, m);
        for (Object obj : probabilisticChoices.entrySet()) {
            Entry entry = (Entry) obj;
            StateExpr stEx = (StateExpr) entry.getValue();
            stEx.endTransition(from, e, locals, m);
        }
    }

    @Override
    public void addTransition(int from, Hashtable locals, StateMachine m) {
        if (guard == null || Expression.evaluate(guard, locals, m.constants).intValue() != 0) {
            if (action != null) {
                add(from, locals, m, action);
            }
        }
    }

    @Override
    public ChoiceElement myclone() {
        ChoiceElement ce = new ChoiceElement();
        ce.guard = guard;
        if (action != null)
            ce.action = action.myclone();
        if (stateExpr != null)
            ce.stateExpr = stateExpr.myclone();
        return ce;
    }
}
