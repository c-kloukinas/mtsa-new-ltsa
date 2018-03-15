package ltsa.parser;

import com.creativewidgetworks.goldparser.engine.Reduction;

import static ltsa.parser.RuleConstants.*;

public class ReductionHandler {

    public static void execute(Reduction reduction) {
        switch (reduction.getParent().getTableIndex()) {
            case RULE_CONSTDEF_CONST_UPPERIDENT_EQ:
                //agregarlo a cs
                reduction.get(1).getData().toString();
            default:
                //continue;

        }
    }

}
