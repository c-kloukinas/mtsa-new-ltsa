package ltsa.parser;

import com.creativewidgetworks.goldparser.engine.Reduction;
import com.creativewidgetworks.goldparser.engine.Token;
import com.creativewidgetworks.goldparser.parser.Variable;
import ltsa.lts.*;
import ltsa.lts.util.LTSUtils;

import javax.swing.*;
import java.math.BigDecimal;
import java.util.Hashtable;
import java.util.Stack;
import java.util.Vector;

import static ltsa.lts.Expression.constants;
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
        Range.ranges = new Hashtable();
    }


    public static Variable execute(Reduction reduction) {
        int left;
        int right;
        int token;
        Object obj;
        Range r;
        //LabelSet ls;
        String name;
        Variable value;
        BigDecimal o;
        Object object;
        Vector<ActionLabels> vectorAction = new Vector<ActionLabels>();
        Vector<StateDefn> vectorSD = new Vector<StateDefn>();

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
            case RULE_SET_LBRACE_RBRACE:
                Vector<ActionName> leftSet = new Vector<>();
                Token result = reduction.get(1);
                switch (result.asString()) {
                    case "[Ident]":
                        leftSet.add((ActionName) result.asReduction().getValue().asObject());
                        return new Variable(leftSet);
                    default:
                        return result.asReduction().getValue();
                }
            case RULE_LABELS_DOT:
                Token leftObject = reduction.get(0);
                Vector<ActionName> leftSetAN = new Vector<>();
                switch (leftObject.asString()) {
                    case "[Ident]":
                        leftSetAN.add((ActionName) leftObject.asReduction().getValue().asObject());
                        break;
                    default:
                        leftSetAN = (Vector) reduction.get(0).asReduction().getValue().asObject();
                }

                Vector<ActionName> rightSet = (Vector) reduction.get(2).asReduction().getValue().asObject();

                String res;
                Vector resultVector = new Vector();
                ActionName aName = null;
                for (ActionName first : leftSetAN) {
                    for (ActionName second : rightSet) {
                        res = first.name + '.' + second.name;
                        aName = new ActionName(res);
                        resultVector.add(aName);
                    }
                }
                Variable variable = new Variable(resultVector);
                return variable;
            case RULE_SETEXP_BACKSLASH:
                //creo q esto es solo para procesos
                Object leftSet1 = reduction.get(0).asReduction().getValue().asObject();
                Object rightSet2 = reduction.get(2).asReduction().getValue().asObject();
                ActionSetExpr ae = new ActionSetExpr((LabelSet) leftSet1, (LabelSet) rightSet2);
                ae.initialise();
                return new Variable(ae);
            case RULE_SETDEF_SET_UPPERIDENT_EQ:
                name = reduction.get(1).getData().toString(); //Symbol...
                object = reduction.get(3).asReduction().getValue().asObject();
                return makeLabelSet(name, object, vectorAction); //creo que no hace falta devolver nada aca (idem const)
            case RULE_EXP4_LPAREN_RPAREN:
                object = reduction.get(1).asReduction().getValue();
                value = (Variable) object;
                return value;
            case RULE_EXP4_IDENT:
            case RULE_LABEL_IDENT:
                ActionName actionLabel = new ActionName(reduction.get(0).asString());
                Vector<ActionName> vec = new Vector<ActionName>();
                vec.addElement(actionLabel);
                return new Variable(vec);
            case RULE_LABELS_COMMA:
                object = reduction.get(0).asReduction().getValue().asObject();
                Object siguientes = reduction.get(2).asReduction().getValue().asObject();
                if(((Vector)object).size() == 1){
                    vectorAction = ((Vector) object);
                }else{
                    vectorAction.addAll((Vector)object);
                }
                vectorAction.addAll((Vector)siguientes);
                return new Variable(vectorAction);
            case RULE_LABEL_DOT_IDENT:
                Object labelIdent = reduction.get(0).asReduction().getValue().asObject();
                Object ident = reduction.get(2).asString();
                res = ((ActionName) labelIdent).name + '.' + ident;
                aName = new ActionName(res);
                return new Variable(aName);
            case RULE_SET_UPPERIDENT:
                String setName = reduction.get(0).getData().toString();
                LabelSet labelSet = (LabelSet) LabelSet.getConstants().get(setName);
                Vector<ActionName> resultVA = new Vector<>();
                for (String label : labelSet.getActions(null)) {
                    resultVA.add(new ActionName(label));
                }
                return new Variable(resultVA);
            case RULE_LTSTRACELABEL:
            case RULE_LTSTRACE:
                ChoiceElement choice3 = new ChoiceElement();
                choice3.action = (ActionLabels) reduction.get(0).asReduction().getValue().asObject();
                return new Variable(choice3);
            case RULE_LABELS:
                object = reduction.get(3).asReduction().getValue().asObject();
                vectorAction.addElement((ActionLabels) object);
                return new Variable(vectorAction);
            case RULE_LTSSTATES_COMMA:
                Object first = new Vector<>();
                Reduction firstLts = reduction.get(0).asReduction();
                if (firstLts.getValue() != null) {
                    first = firstLts.getValue().asObject();
                }
                StateDefn second = (StateDefn) reduction.get(2).asReduction().getValue().asObject();
                if (first instanceof Vector) {
                    ((Vector) first).add(second);
                    vectorSD = (Vector<StateDefn>) first;
                } else {
                    vectorSD.addElement((StateDefn) first);
                    vectorSD.addElement(second);
                }
                return new Variable(vectorSD);
            case RULE_LTSSTATES:
                vectorSD.addElement((StateDefn) reduction.get(1).asReduction().getValue().asObject());
                return new Variable(vectorSD);
            case RULE_COMPOSITION:
               //no entra aca nunca
            case RULE_LTSTRANSITIONS:
                Vector<ChoiceElement> vectorChoice = new Vector<ChoiceElement>();
                vectorChoice.addElement((ChoiceElement) reduction.get(0).asReduction().getValue().asObject());
                StateExpr stateExpr = new StateExpr();
                stateExpr.choices = vectorChoice;
                return new Variable(stateExpr);
            case RULE_LTSSTATE_EQ_LPAREN_RPAREN:
                //stateDefns
                StateDefn stateDef = new StateDefn();
                Reduction currentReduction = (Reduction) reduction.get(0).asReduction().getValue().asObject();
                Symbol symbol0 = new Symbol(123, currentReduction.get(0).getData().toString());
                ActionExpr actionExprExpr = ((ActionExpr) currentReduction.get(1).asReduction().getValue().asObject());
                stateDef.name = symbol0;
                stateDef.range = actionExprExpr;
                stateDef.stateExpr = new StateExpr();
                stateDef.stateExpr.choices = (Vector<ChoiceElement>) reduction.get(3).asReduction().getValue().asObject();

                return new Variable(stateDef);
            case RULE_LTSSTATE_EQ:
                Reduction firstLTS = (Reduction) reduction.get(0).asReduction().getValue().asObject();
                Reduction secondLTS = (Reduction) reduction.get(2).asReduction().getValue().asObject();

                stateDef = new StateDefn();

                currentReduction = firstLTS;
                symbol0 = new Symbol(123, currentReduction.get(0).getData().toString());
                actionExprExpr = ((ActionExpr) currentReduction.get(1).asReduction().getValue().asObject());
                stateDef.name = symbol0;
                stateDef.range = actionExprExpr;

                stateDef.stateExpr = new StateExpr();

                currentReduction = secondLTS;
                symbol0 = new Symbol(123, currentReduction.get(0).getData().toString());
                stateDef.stateExpr.name = symbol0;
                ActionExpr semi = ((ActionExpr) currentReduction.get(1).asReduction().getValue().asObject());

                if (semi != null) {
                    stateDef.stateExpr.expr = new Vector();
                    stateDef.stateExpr.expr.add(semi.expr);
                }

                return new Variable(stateDef);

            case RULE_LABEL:
                reduction.get(0).asReduction().getValue();
                break;
            case RULE_LTSSIMPLETRACELABEL:
                /*
                StateDefn stateDef = new StateDefn();
                Reduction currentReduction = (Reduction) reduction.get(0).asReduction().getValue().asObject();
                Symbol symbol0 = new Symbol(123, currentReduction.get(0).getData().toString());
                ActionExpr actionExprExpr = ((ActionExpr) currentReduction.get(1).asReduction().getValue().asObject());
                stateDef.name = symbol0;
                stateDef.range = actionExprExpr;
                stateDef.stateExpr = new StateExpr();
                stateDef.stateExpr.choices = (Vector<ChoiceElement>) reduction.get(3).asReduction().getValue().asObject();
                 */

/*

                //ActionExpr actionExpr1 = (ActionExpr) reduction.get(1).asReduction().getValue().asObject(); //todo: puede recibir un actioNRange
//                if (actionExpr1 != null) {
//                    ((ActionName) res1).addFollower(actionExpr1);
//                }

*/
                Vector<ChoiceElement> choices = new Vector<>();
                Object label = reduction.get(0).asReduction().getValue().asObject();
                for(int i = 0; i < ((Vector)label).size(); i++){
                    ((ActionName) ((Vector)label).get(i)).addFollower(((ActionRange) reduction.get(1).asReduction().getValue().asObject()));
                    ChoiceElement ch = new ChoiceElement();
                    ch.action = (ActionName) ((Vector)label).get(i);
                    choices.addElement(ch);
                }

                return new Variable(choices);

            case RULE_EXP4_UPPERIDENT:
                Symbol symbol = new Symbol(123, reduction.get(0).getData().toString()); //reduction.get(1).asReduction().getValue().asDouble()
                //ActionRange range = new ActionRange((Range) Range.ranges.get(symbol.toString()));
                //return new Variable(range);
                return new Variable(symbol);

            case RULE_LTSSTATELABEL_UPPERIDENT:
//                symbol = new Symbol(123, reduction.get(0).getData().toString());
//                actionExpr = (ActionExpr) reduction.get(1).asReduction().getValue().asObject();
//                StateDefn stateDefnRes = new StateDefn();
//                stateDefnRes.name = symbol;
//                stateDefnRes.range = actionExpr;
                return new Variable(reduction);
            case RULE_LTSTRANSITION_MINUSGT:
                StateExpr se = new StateExpr();
                currentReduction = (Reduction) reduction.get(3).asReduction().getValue().asObject();
                Symbol symbol2 = new Symbol(123, currentReduction.get(0).getData().toString());
                se.name = symbol2;
                semi = ((ActionExpr) currentReduction.get(1).asReduction().getValue().asObject());
                if (semi != null) {
                    se.expr = new Vector();
                    se.expr.add(semi.expr);
                }

                /*
                ChoiceElement choice = ((ChoiceElement) reduction.get(1).asReduction().getValue().asObject());

                if (choice.stateExpr != null) {
                    assignName(choice, se);
                } else {
                    choice.stateExpr = se;
                }*/

                Vector<ChoiceElement> vectorChoices = (Vector)reduction.get(1).asReduction().getValue().asObject();
                for(int i = 0; i < vectorChoices.size(); i++){
                    if (vectorChoices.get(i).stateExpr != null) {
                        assignName(vectorChoices.get(i), se);
                    } else {
                        vectorChoices.get(i).stateExpr = se;
                    }
                }

                return new Variable(vectorChoices);

                //Vector<Object> resultV = new Vector<>();
                //resultV.addElement(choice);
                //return new Variable(resultV);

            case RULE_LTSTRACE_MINUSGT:
                StateExpr se2 = new StateExpr();
                se2.choices = new Vector<ChoiceElement>();
                Object choice2 = reduction.get(2).asReduction().getValue().asObject();
                //if(choice2 instanceof ChoiceElement){
                  //  se2.choices.addElement((ChoiceElement)choice2);
                //}else{
                    for(int i = 0; i < ((Vector)choice2).size(); i++){
                        se2.choices.addElement((ChoiceElement)((Vector)choice2).get(i));
                    }
                //}


                /*choice = (ChoiceElement) reduction.get(0).asReduction().getValue().asObject();

                if (choice.stateExpr == null) {
                    choice.stateExpr = se2;
                } else {
                    choice.stateExpr.choices.iterator().next().stateExpr = se2;
                }

                return new Variable(choice);*/
                Vector<ChoiceElement> vectorChoic = (Vector)reduction.get(0).asReduction().getValue().asObject();

                for(int i = 0; i < vectorChoic.size(); i++){
                    if (vectorChoic.get(i).stateExpr == null) {
                        vectorChoic.get(i).stateExpr = se2;
                    } else {
                        vectorChoic.get(i).stateExpr.choices.iterator().next().stateExpr = se2;
                    }
                }

                return new Variable(vectorChoic);
            case RULE_COMPOSITIONKIND:
            case RULE_COMPOSITIONKIND_CLOUSURE:
            case RULE_COMPOSITIONKIND_ABSTRACT:
            case RULE_COMPOSITIONKIND_DETERMINISTIC:
            case RULE_COMPOSITIONKIND_MINIMAL:
            case RULE_COMPOSITIONKIND_COMPOSE:
            case RULE_COMPOSITIONKIND_PROPERTY:
            case RULE_COMPOSITIONKIND_OPTIMISTIC:
            case RULE_COMPOSITIONKIND_PESSIMISTIC:
            case RULE_COMPOSITIONKIND_COMPONENT:
            case RULE_COMPOSITIONKIND_CONTROLLER:
            case RULE_COMPOSITIONKIND_STARENV:
            case RULE_COMPOSITIONKIND_PLANT:
            case RULE_COMPOSITIONKIND_CHECKCOMPATIBILITY:
            case RULE_COMPOSITIONKIND_PROBABILISTIC:
            case RULE_COMPOSITIONKIND_MDP:
                String kind = "";
                if (reduction.size() > 0) {
                    kind = reduction.get(0).getData().toString();
                }
                return new Variable(kind);
            case RULE_COMPOSITION_PIPEPIPE_UPPERIDENT_EQ_LPAREN_RPAREN:
                name = reduction.get(1).getData().toString();
                obj = reduction.get(4).asReduction().getValue().asObject();
                CompositionExpression c = new CompositionExpression();
                c.setName(new Symbol(123, name));
                CompositeBody b = new CompositeBody();
                b.procRefs = (Vector<CompositeBody>) obj;
                c.body = b;
                if (_cs.put(name, c) != null) {
                    Diagnostics.fatal("duplicate composite definition: " + name, name);
                }
                return new Variable(c);
            case RULE_COMPOSITIONEXP_PIPEPIPE:
                Vector<CompositeBody> vector = new Vector<CompositeBody>();
                obj = reduction.get(0).asReduction().getValue().asObject();
                Object obj2 = reduction.get(2).asReduction().getValue().asObject();
                //asumo que los dos son singleton para empezar
                b = new CompositeBody();
                b.singleton = (ProcessRef) obj;
                vector.add(b);
                b = new CompositeBody();
                b.singleton = (ProcessRef) obj2;
                vector.add(b);
                return new Variable(vector);
            case RULE_COMPOSITIONEXP2_UPPERIDENT:
                name = reduction.get(0).getData().toString();
                ProcessRef processRef = new ProcessRef();
                processRef.name = new Symbol(123, name);
                return new Variable(processRef);
            case RULE_COMPOSITIONDEF_DOT:
                ProcessSpec pe = new ProcessSpec();
                obj = reduction.get(1).asReduction().getValue().asObject();

                if (obj instanceof Vector) {
                    pe.stateDefns = (Vector<StateDefn>) reduction.get(1).asReduction().getValue().asObject();
                } else if (obj instanceof CompositionExpression){
                   break;
                }
                else{
                    vectorSD.clear();
                    vectorSD.addElement((StateDefn) reduction.get(1).asReduction().getValue().asObject());
                    pe.stateDefns = vectorSD;
                }

                name = pe.getname();
                if (_ps.put(name, pe) != null) {
                    Diagnostics.fatal(
                            "Duplicate process definition: " + name, name);
                }
                return new Variable(pe);


                //aca tiene el nombre adelante, hay q agarrar el composite q viene y asignarle true en los kind q me llegan
//                return reduction.get(1).asReduction().getValue();
            case RULE_RANGEDEF_RANGE_UPPERIDENT_EQ:
                name = reduction.get(1).getData().toString();
                r = (Range) reduction.get(3).asReduction().getValue().asObject();

                if (Range.ranges.put(name, r) != null) {
                    Diagnostics.fatal("duplicate range definition: " + name, name);
                }
                break;
            case RULE_RANGE_DOTDOT:
                BigDecimal exp1 = objectToBigDecimal(reduction.get(0).asReduction().getValue().asObject());
                BigDecimal exp2 = objectToBigDecimal(reduction.get(2).asReduction().getValue().asObject());

                r = new Range();
                r.low = new Stack();
                r.low.push(new Symbol(125, exp1));
                r.high = new Stack();
                r.high.push(new Symbol(125, exp2));
                return (new Variable(r));
            case RULE_LTSTRANSITIONS_PIPE:
                Vector firstv = (Vector) reduction.get(0).asReduction().getValue().asObject();
                Vector secondv = (Vector) reduction.get(2).asReduction().getValue().asObject();
                stateExpr = new StateExpr();
                stateExpr.choices = new Vector<>();
                stateExpr.choices.addAll(firstv);
                stateExpr.choices.addAll(secondv);
                return new Variable(stateExpr.choices);
            case RULE_INDEX_LBRACKET_RBRACKET:
                Stack stack = new Stack();
                value = reduction.get(1).asReduction().getValue();
                obj = reduction.get(1).asReduction().getValue().asObject();
                if (obj != null) {
                    return value;
                }
                BigDecimal exp = value.asNumber();
                stack.push(new Symbol(125, exp));
                ActionExpr a = new ActionExpr(stack);
                return new Variable(a);
            case RULE_INDEXES:
                //ActionExpr actionExpr = (ActionExpr) reduction.get(0).asReduction().getValue().asObject();
                //return new Variable(actionExpr);
                return reduction.get(0).asReduction().getValue();
            default:
                return new Variable(null);
            //return new Variable(reduction.getValue());
            //continue;

        }
        return null;
    }

    private static void assignName(ChoiceElement choiceElement, StateExpr stateExpr) {
        StateExpr stateExpr2 = choiceElement.stateExpr;
        if (stateExpr2 != null) {
            Vector<ChoiceElement> choices = stateExpr2.choices;
            if(choices != null){
                for(int i = 0; i < choices.size(); i++){
                    assignName(choices.get(i), stateExpr);
                }
            }
        } else {
            choiceElement.stateExpr = stateExpr;
        }
    }


    public static Variable makeLabelSet(String name, Object object, Vector<ActionLabels> v) {
        Variable value;
        Symbol s = new Symbol(123, name);
        LabelSet ls;
        if (object instanceof ActionName) {
            v.addElement((ActionLabels) object);
            ls = new LabelSet(s, v);
        } else {
            ls = new LabelSet(s, (Vector<ActionLabels>) object);
        }
        value = new Variable(ls);
        return value;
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

    private static BigDecimal objectToBigDecimal(Object o){
        if(o instanceof BigDecimal) {
            return (BigDecimal)o;
        }else{
            //case symbol
            return new BigDecimal(Expression.constants.get(o.toString()).toString());
        }
    }


}

