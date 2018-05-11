package ltsa.lts;

import java.io.File;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;

public class ProcessSpec extends Declaration {
    Symbol name;
    Hashtable constants;
    Hashtable init_constants = new Hashtable();
    Vector parameters = new Vector();
    public Vector<StateDefn> stateDefns = new Vector<StateDefn>();
    LabelSet alphaAdditions;
    LabelSet alphaHidden;
    Vector alphaRelabel;
    boolean isProperty = false;
    boolean isMinimal = false;
    boolean isDeterministic = false;
    boolean isOptimistic = false;
    boolean isPessimistic = false;
    boolean isClousure = false;
    boolean isAbstract = false;
    boolean exposeNotHide = false;
    public boolean isController = false;

    public boolean isProbabilistic = false;
    public boolean isMDP = false;
    public boolean isStarEnv = false;
    public Symbol goal;
    public LabelSet actionsToErrorSet;

    File importFile = null;   // used if the process is imported from a .aut file

    public boolean imported() {
        return importFile != null;
    }

    public void setName(String name) {
        this.name = new Symbol(123, name);
    }

    public String getname() {
        constants = (Hashtable) init_constants.clone();
        StateDefn s = stateDefns.firstElement();
        name = s.name;
        if (s.range != null)
            Diagnostics.fatal("process name cannot be indexed", name);
        return s.name.toString();
    }

    public void explicitStates(StateMachine m) {
        Enumeration<StateDefn> e = stateDefns.elements();
        while (e.hasMoreElements()) {
            Declaration d = e.nextElement();
            d.explicitStates(m);
        }
    }

    public void addAlphabet(StateMachine m) {
        if (alphaAdditions != null) {
            Vector a = alphaAdditions.getActions(constants);
            Enumeration e = a.elements();
            while (e.hasMoreElements()) {
                String s = (String) e.nextElement();
                if (!m.alphabet.containsKey(s))
                    m.alphabet.put(s, m.eventLabel.label());
            }
        }
    }

    public void hideAlphabet(StateMachine m) {
        if (alphaHidden == null) {
            return;
        }
        m.hidden = alphaHidden.getActions(constants);
    }

    public void relabelAlphabet(StateMachine m) {
        if (alphaRelabel == null) return;
        m.relabels = new Relation();
        Enumeration e = alphaRelabel.elements();
        while (e.hasMoreElements()) {
            RelabelDefn r = (RelabelDefn) e.nextElement();
            r.makeRelabels(constants, m.relabels);
        }
    }

    public void crunch(StateMachine m) {
        Enumeration<StateDefn> e = stateDefns.elements();
        while (e.hasMoreElements()) {
            Declaration d = e.nextElement();
            d.crunch(m);
        }
    }

    public void transition(StateMachine m) {
        Enumeration<StateDefn> e = stateDefns.elements();
        while (e.hasMoreElements()) {
            Declaration d = e.nextElement();
            d.transition(m);
        }
    }

    public void doParams(Vector actuals) {
        Enumeration a = actuals.elements();
        Enumeration f = parameters.elements();
        while (a.hasMoreElements() && f.hasMoreElements())
            constants.put(f.nextElement(), a.nextElement());
    }

    public ProcessSpec myclone() {
        ProcessSpec p = new ProcessSpec();
        p.name = name;
        p.constants = (Hashtable) constants.clone();
        p.init_constants = init_constants;
        p.parameters = parameters;
        Enumeration<StateDefn> e = stateDefns.elements();
        while (e.hasMoreElements()) {
            p.stateDefns.addElement(e.nextElement().myclone());
        }

        p.alphaAdditions = alphaAdditions;
        p.alphaHidden = alphaHidden;
        p.alphaRelabel = alphaRelabel;
        p.isProperty = isProperty;
        p.isMinimal = isMinimal;
        p.isDeterministic = isDeterministic;
        p.exposeNotHide = exposeNotHide;
        p.importFile = importFile;
        p.isOptimistic = isOptimistic;
        p.isPessimistic = isPessimistic;
        p.isClousure = isClousure;
        p.isAbstract = isAbstract;
        p.exposeNotHide = exposeNotHide;
        p.isController = isController;
        p.isProbabilistic = isProbabilistic;
        p.isMDP = isMDP;
        p.isStarEnv = isStarEnv;

        return p;
    }

    public void errorAlphabet(StateMachine m) {
        if (actionsToErrorSet == null) {
            return;
        }
        m.actionsToErrorSet = actionsToErrorSet.getActions(constants);
    }

}
