package ltsa.parser;

import com.creativewidgetworks.goldparser.engine.Reduction;
import com.creativewidgetworks.goldparser.parser.Variable;

import java.util.Hashtable;

import static ltsa.parser.RuleConstants.RULE_CONSTDEF_CONST_UPPERIDENT_EQ;
import static ltsa.parser.RuleConstants.RULE_EXP4_NUMBER;

public class ReductionHandler {

    private static Hashtable _cs;
    private static Hashtable _ps;
    private static Hashtable _ex;

    public static void initialize(Hashtable cs, Hashtable ps, Hashtable ex) {
        _cs = cs;
        _ps = ps;
        _ex = ex;
    }

    public static Variable execute(Reduction reduction) {
        switch (reduction.getParent().getTableIndex()) {
            case RULE_EXP4_NUMBER:
                Object o = reduction.get(0).getData();
                Variable v = new Variable(o);
                return v;

            case RULE_CONSTDEF_CONST_UPPERIDENT_EQ:
                //agregarlo a cs
                String name = reduction.get(1).getData().toString();
                Variable value = reduction.get(3).asReduction().getValue();
                _cs.put(name, value.asString());
                break;

            default:
                //continue;

        }
        return null;
    }
}
