package ltsa.lts;

import java.util.Hashtable;

public class StateDefn extends Declaration {
    public Symbol name;
    boolean accept = false;
    public ActionLabels range;  //use label with no name
    public StateExpr stateExpr;

    private void check_put(String s, StateMachine m) {
        if (m.explicit_states.containsKey(s))
            Diagnostics.fatal("duplicate definition -" + name, name);
        else
            m.explicit_states.put(s, m.stateLabel.label());
    }

    public void explicitStates(StateMachine m) {
        if (range == null) {
            String s = name.toString();
            if (s.equals("STOP") || s.equals("ERROR") || s.equals("END"))
                Diagnostics.fatal("reserved local process name -" + name, name);
            check_put(s, m);
        } else {
            Hashtable locals = new Hashtable();
            range.initContext(locals, m.constants);
            while (range.hasMoreNames()) {
                check_put(name.toString() + "." + range.nextName(), m);
            }
            range.clearContext();
        }
    }

    private void crunchAlias(StateExpr st, String n, Hashtable locals, StateMachine m) {
        String s = st.evalName(locals, m);
        Integer i = (Integer) m.explicit_states.get(s);
        if (i == null) {
            if (s.equals("STOP")) {
                m.explicit_states.put("STOP", i = m.stateLabel.label());
            } else if (s.equals("ERROR")) {
                m.explicit_states.put("ERROR", i = new Integer(Declaration.ERROR));
            } else if (s.equals("END")) {
                m.explicit_states.put("END", i = m.stateLabel.label());
            } else {
                m.explicit_states.put("ERROR", i = new Integer(Declaration.ERROR));
                Diagnostics.warning(s + " defined to be ERROR",
                        "definition not found- " + s, st.name);
            }
        }
        CompactState mach = null;
        if (st.processes != null)
            mach = st.makeInserts(locals, m);
        if (mach != null)
            m.preAddSequential((Integer) m.explicit_states.get(n), i, mach);
        else
            m.aliases.put(m.explicit_states.get(n), i);
    }

    public void crunch(StateMachine m) {
        if (stateExpr.name == null && stateExpr.boolexpr == null) return;
        Hashtable locals = new Hashtable();
        if (range == null)
            crunchit(m, locals, stateExpr, name.toString());
        else {
            range.initContext(locals, m.constants);
            while (range.hasMoreNames()) {
                String s = "" + name + "." + range.nextName();
                crunchit(m, locals, stateExpr, s);
            }
            range.clearContext();
        }
    }

    private void crunchit(StateMachine m, Hashtable locals, StateExpr st, String s) {
        if (st.name != null)
            crunchAlias(st, s, locals, m);
        else if (st.boolexpr != null) {
            if (Expression.evaluate(st.boolexpr, locals, m.constants).intValue() != 0)
                st = st.thenpart;
            else
                st = st.elsepart;
            if (st != null) crunchit(m, locals, st, s);
        }
    }

    public void transition(StateMachine m) {
        int from;
        if (stateExpr.name != null) return; //this is an alias definition
        Hashtable locals = new Hashtable();
        if (range == null) {
            from = ((Integer) m.explicit_states.get("" + name)).intValue();
            stateExpr.firstTransition(from, locals, m);
            if (accept) {
                if (!m.alphabet.containsKey("@"))
                    m.alphabet.put("@", m.eventLabel.label());
                Symbol e = new Symbol(Symbol.IDENTIFIER, "@");
                m.transitions.addElement(new Transition(from, e, from));
            }
        } else {
            range.initContext(locals, m.constants);
            while (range.hasMoreNames()) {
                from = ((Integer) m.explicit_states.get("" + name + "." + range.nextName())).intValue();
                stateExpr.firstTransition(from, locals, m);
            }
            range.clearContext();
        }
    }

    public StateDefn myclone() {
        StateDefn sd = new StateDefn();
        sd.name = name;
        sd.accept = accept;
        if (range != null)
            sd.range = range.myclone();
        if (stateExpr != null)
            sd.stateExpr = stateExpr.myclone();
        return sd;
    }


}
