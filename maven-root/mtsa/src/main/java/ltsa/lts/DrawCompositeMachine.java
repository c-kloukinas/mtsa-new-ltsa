package ltsa.lts;
import javax.swing.*;
import java.awt.*;
import java.util.BitSet;

public class DrawCompositeMachine extends DrawMachine {

    public DrawCompositeMachine(CompactState m, JPanel p, Font fn, Font fl, boolean dn, boolean nl, int separation,
            int arcIncrement) {
        super(m, p, fn, fl, dn, nl, separation, arcIncrement);
        // TODO Auto-generated constructor stub
    }


    public void select(int last, int actionId, String actionName) {
        lastaction = actionName;
        
        EventState es = this.mach.states[this.selected];
        while (es != null) {
            if (es.event == actionId) {
                lastselected = selected;
                selected = es.next;
                es = null;
            } else {
                es = es.list;
            }
        }
    }
}