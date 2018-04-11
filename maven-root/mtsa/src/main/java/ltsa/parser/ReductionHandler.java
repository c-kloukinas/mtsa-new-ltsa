package ltsa.parser;

import com.creativewidgetworks.goldparser.engine.Reduction;
import com.creativewidgetworks.goldparser.parser.Variable;
import ltsa.lts.Diagnostics;
import ltsa.lts.Expression;
import ltsa.lts.LabelSet;

import java.math.BigDecimal;
import java.util.Hashtable;

import static ltsa.parser.RuleConstants.*;

public class ReductionHandler {

    private static Hashtable _cs;
    private static Hashtable _ps;
    private static Hashtable _ex;

    public static void initialize(Hashtable cs, Hashtable ps, Hashtable ex) {
        init();
        _cs = cs;
        _ps = ps;
        _ex = ex;
    }

    private static void init() {
        Expression.constants = new Hashtable();
        LabelSet.constants = new Hashtable();
    }


    public static Variable execute(Reduction reduction) {
        int left;
        int right;
        int token;
        String name;
        Variable value;
        BigDecimal o;
        Object object;

        switch (reduction.getParent().getTableIndex()) {
            /*TODO: add to parser these options
            //case Symbol.BACKSLASH:
            //case Symbol.CIRCUMFLEX:
            //case Symbol.BITWISE_AND:
            //case Symbol.BITWISE_OR:
            //case Symbol.SHIFT_LEFT:
            //case Symbol.SHIFT_RIGHT:
            //case Symbol.AND:
            //case Symbol.OR:
            //case Symbol.POWER:
            */
            case RULE_EXP_LT:
            case RULE_EXP_LTEQ:
            case RULE_EXP_GT:
            case RULE_EXP_GTEQ:
            case RULE_EXP_EQEQ:
            case RULE_EXP_EXCLAMEQ:
                left = reduction.get(0).asReduction().getValue().asInt();
                right = reduction.get(2).asReduction().getValue().asInt();
                token = reduction.get(1).getTableIndex();
                //Variable[] res = {leftValue, rightValue};
                return compare(left, right, token);
            case RULE_EXP2_PLUS:
            case RULE_EXP2_MINUS:
            case RULE_EXP3_TIMES:
            case RULE_EXP3_DIV:
            case RULE_EXP3_PERCENT:
                left = reduction.get(0).asReduction().getValue().asInt();
                right = reduction.get(2).asReduction().getValue().asInt();
                token = reduction.get(1).getTableIndex();
                //Variable[] res = {leftValue, rightValue};
                return evaluate(left, right, token);
            case RULE_EXP4_NUMBER:
                o = new BigDecimal((String) reduction.get(0).getData());
                value = new Variable(o);
                return value;

            case RULE_CONSTDEF_CONST_UPPERIDENT_EQ:
                name = reduction.get(1).getData().toString();
                value = reduction.get(3).asReduction().getValue();
                constantDefinition(name, value);
                break;
            //case RULE_LTLEXP2_LPAREN_RPAREN:
            case RULE_EXP4_LPAREN_RPAREN:
                object = reduction.get(1).asReduction().getValue();
                value = new Variable(reduction.get(1).asReduction().getValue());
                return value;

            default:
                return new Variable(null);
                //return new Variable(reduction.getValue());
                //continue;

        }
        return null;
    }

    private static Variable compare(int left, int right, int token) {
        Boolean result = true;
        switch (token) {
            case SymbolConstants.SYMBOL_LT:
                result = left < right;
                break;
            case SymbolConstants.SYMBOL_GT:
                result = left > right;
                break;
            case SymbolConstants.SYMBOL_LTEQ:
                result = left <= right;
                break;
            case SymbolConstants.SYMBOL_GTEQ:
                result = left >= right;
                break;
            case SymbolConstants.SYMBOL_EQEQ:
                result = left == right;
                break;
            case SymbolConstants.SYMBOL_EXCLAMEQ:
                result = left != right;
                break;
        }
        return new Variable(result);
    }

    private static Variable evaluate(int left, int right, int token) {
        BigDecimal result = null;
        switch (token) {
            case SymbolConstants.SYMBOL_PLUS:
                result = new BigDecimal(left + right);
                break;
            case SymbolConstants.SYMBOL_MINUS:
                result = new BigDecimal(left - right);
                break;
            case SymbolConstants.SYMBOL_DIV:
                result = new BigDecimal(left / right);
                break;
            case SymbolConstants.SYMBOL_TIMES:
                result = new BigDecimal(left * right);
                break;
        }
        return new Variable(result);
    }

    private static void constantDefinition(String name, Variable value) {

        if (Expression.constants.put(name, value) != null) {
            Diagnostics.fatal("duplicate constant definition: " + name, name);
        }


    }

}

