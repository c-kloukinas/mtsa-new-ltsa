package MTSSynthesis.controller.gr.time.comparator;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import com.microsoft.z3.*;
import org.apache.commons.lang.Validate;

import java.math.BigDecimal;
import java.util.*;

/**
 * Created by ezecastellano on 8/10/17.
 */
public class MySMT {

    private Context z3;
    private BoolExpr z3True;
    private RealExpr z3Zero;
    private Tactic quantifierElimination;
    private Tactic simplify;

    private Map<String, RealExpr> tempVar;
    private String tempPrefix;
    private Long tempId;

    private Set<RealExpr> clocks;
    private Set<RealExpr> parameters;

    RealExpr delta;

    public MySMT(){
        try{
            z3 = new Context();
            z3Zero = z3.MkReal(0);
            z3True = z3.MkTrue();
            quantifierElimination = z3.MkTactic("qe"); // quantifier elimination
            simplify = z3.MkTactic("ctx-solver-simplify");
            delta = z3.MkRealConst("D31t4");

            tempVar = new HashMap<>();
            tempPrefix = "T3mpV4r";
            tempId = 0L;

            clocks = new HashSet<>();
            parameters = new HashSet<>();
        } catch (Z3Exception e1) {
            e1.printStackTrace();
            throw new RuntimeException("Could not create Z3 Context or variable.");
        }
    }

    public BoolExpr nonNegative(RealExpr variable){
        try {
            return z3.MkLe(Zero(),variable);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not create an expression that says that the following variable is non negative: " + String.valueOf(variable));
        }
    }

    public BoolExpr True(){
        return z3True;
    }

    private RealExpr Zero(){
        return z3Zero;
    }

    public BoolExpr equalZero(RealExpr expr){
        try {
            return z3.MkEq(expr, Zero());
        } catch (Z3Exception e) {
            throw new RuntimeException("It couldn't make a Z3 that says that the following expression is equal to zero:  " + expr);
        }
    }

    public BoolExpr and(BoolExpr[] expressions){
        Validate.isTrue(expressions.length > 1);
        try{
            return z3.MkAnd(expressions);
        }catch(Z3Exception e){
            throw new RuntimeException("It couldn't make an AND operator using Z3 for the given expressions:  " + expressions);
        }
    }

    public BoolExpr and(BoolExpr left, BoolExpr right){
        Validate.notNull(left);
        Validate.notNull(right);
        BoolExpr[] expr = new BoolExpr[2];
        expr[0] = left;
        expr[1] = right;
        return and(expr);
    }

    public BoolExpr equal(ArithExpr left, ArithExpr right){
        try {
            return z3.MkEq(left,right);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate a left equal operator: " + String.valueOf(left) + " == " + String.valueOf(right));
        }
    }

    public BoolExpr lessEqualThan(ArithExpr left, ArithExpr right){
        try {
            return z3.MkLe(left,right);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate a left equal operator: " + String.valueOf(left) + " <= " + String.valueOf(right));
        }
    }


    public BoolExpr lessThan(ArithExpr left, ArithExpr right){
        try {
            return z3.MkLt(left,right);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate a left equal operator: " + String.valueOf(left) + " < " + String.valueOf(right));
        }
    }

    public BoolExpr greaterThan(ArithExpr left, ArithExpr right){
        try {
            return z3.MkGt(left,right);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate a left equal operator: " + String.valueOf(left) + " > " + String.valueOf(right));
        }
    }


    public BoolExpr notEqual(ArithExpr left, ArithExpr right){
        try {
            return z3.MkNot(z3.MkEq(left,right));
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate a left equal operator: " + String.valueOf(left) + " != " + String.valueOf(right));
        }
    }


    public BoolExpr greaterEqualThan(ArithExpr right, ArithExpr left) {
        try {
            return z3.MkGe(left,right);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate a left equal operator: " + String.valueOf(left) + " >= " + String.valueOf(right));
        }
    }


    public ArithExpr multiply(ArithExpr left, ArithExpr right) {
        ArithExpr[] expressions = new ArithExpr[2];
        expressions[0] = left;
        expressions[1] = right;
        try {
            return z3.MkMul(expressions);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate the add operation: " + String.valueOf(left) + " == " + String.valueOf(right));
        }

    }

    public ArithExpr add(ArithExpr left, ArithExpr right) {
        ArithExpr[] add = new ArithExpr[2];
        add[0] = left;
        add[1] = right;
        try {
            return z3.MkAdd(add);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate the add operation: " + String.valueOf(left) + " == " + String.valueOf(right));
        }
    }


    public ArithExpr divide(ArithExpr right, ArithExpr left) {
        try {
            return z3.MkDiv(right,left);
        } catch (Z3Exception e) {
            throw new RuntimeException("It could not generate the division operation: " + String.valueOf(left) + " / " + String.valueOf(right));
        }
    }

    public Pair<Status, Model> check(List<BoolExpr> truth, BoolExpr question){
        try{
            Solver solver = z3.MkSolver();
            for (BoolExpr boolExpr : truth) {
                try{
                    solver.Assert(boolExpr);
                }catch (Exception e){
                    System.out.println("Qué pasó??");
                }

            }
            solver.Assert(question);
            Status status = solver.Check();
            Model model = null;
            if(status.equals(Status.SATISFIABLE)){
                model = solver.Model();
            }
            solver.Dispose();
            return new Pair<Status,Model>(status,model);
        }catch (Z3Exception e){
            throw new RuntimeException("Z3 while exception while trying to check the satisfiability of " + question + " \n given the following facts: " + truth);
        }
    }

    public BoolExpr exist(BoolExpr formula) {
        try {
//            String randomName = deltaGenerator.getNextDelta();
//            RealExpr delta = z3.MkRealConst(randomName);

            //TODO: @ezecastellano: The list of allTimers contains all the possible realTime variables
            //we are using in all the timed automaton. It might improve the performance if we
            //only try to replace the ones that are in the expression.
            Expr[] from = new Expr[clocks.size()];
            Expr[] to = new Expr[clocks.size()];
            Expr[] tempTo = new Expr[clocks.size()];

            int i = 0;
            for (RealExpr clock : clocks) {
                from[i] = clock;
                to[i] = add(clock, delta);
                tempTo[i] = getTempConst();
                i++;
            }

            BoolExpr[] and = new BoolExpr[2];
            BoolExpr tmp = (BoolExpr) formula.Substitute(from,tempTo);
            and[0] = (BoolExpr) tmp.Substitute(tempTo,to);
            and[1] = z3.MkLe(Zero(), delta);
            Expr p = z3.MkAnd(and);

            Expr ex = z3.MkExists(new Expr[] {delta}, p, 1, null, null, null, null);

            Goal g = z3.MkGoal(true, true, false);
            g.Assert((BoolExpr)ex);

            ApplyResult a = quantifierElimination.Apply(g); // look at a.Subgoals

            BoolExpr[] result = new BoolExpr[a.Subgoals()[0].Formulas().length];
            i=0;
            for (BoolExpr boolExpr : a.Subgoals()[0].Formulas()) {
                result[i++] = boolExpr;
            }

            BoolExpr res = z3.MkAnd(result);
            a.Dispose();
            g.Dispose();
            p.Dispose();
            ex.Dispose();
            tmp.Dispose();
            i = 0;
            while(i<clocks.size()) {
                to[i++].Dispose();
            }
            tempId = 0L;
            return res;
        } catch (Z3Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public BoolExpr replaceByZero(BoolExpr phi, Set<RealExpr> expressions) {
        Expr[] from = new Expr[expressions.size()];
        Expr[] to = new Expr[expressions.size()];

        int i = 0;

        for (RealExpr expression : expressions) {
            from[i] = expression;
            to[i] = Zero();
            i++;
        }
        try {
            phi = (BoolExpr) phi.Substitute(from, to);
        } catch (Z3Exception e) {
            throw new RuntimeException("Could not substitute the variables of the following expression " + phi);
        }
        return phi;
    }

    private Expr getTempConst() throws Z3Exception {
        String name = tempPrefix + (tempId++);
        if(!tempVar.containsKey(name)){
            tempVar.put(name, z3.MkRealConst(name));
        }
        return tempVar.get(name);
    }

    public RealExpr initializeClockByName(String name){
        try{
            RealExpr clock = z3.MkRealConst(getClockName(name));
            clocks.add(clock);
            return clock;
        }catch (Z3Exception e){
            throw new RuntimeException("It could not initialize the clock of " + String.valueOf(name));
        }
    }

    public RealExpr initializeParameterByName(String name){
        try{
            RealExpr parameter = z3.MkRealConst(getParameterName(name));
            parameters.add(parameter);
            return parameter;
        }catch (Z3Exception e){
            throw new RuntimeException("It could not initialize the parameter of " + String.valueOf(name));
        }
    }

    private String getClockName(String name){
        return "X_" + name;

    }

    private String getParameterName(String name){
        return "P_" + name;
    }

    public void disposeContext(){
        z3.Dispose();
    }

    public void disposeAll() {
        //Free all variables
        try {
            for(String key : tempVar.keySet()){
                tempVar.get(key).Dispose();
            }
            for(RealExpr clock : clocks){
                clock.Dispose();
            }
            for(RealExpr parameter : parameters){
                parameter.Dispose();
            }
            quantifierElimination.Dispose();
            simplify.Dispose();
            delta.Dispose();
            z3True.Dispose();
            z3Zero.Dispose();
        } catch (Z3Exception e) {
            e.printStackTrace();
        }
        this.disposeContext();
    }

    public ArithExpr getReal(BigDecimal number) {
        try{
            return z3.MkReal(String.valueOf(number));
        }catch (Z3Exception e){
            throw new RuntimeException("It could not initialize a real variable for " + String.valueOf(number));
        }
    }

    public BoolExpr or(BoolExpr[] expressions) {
        try {
            return z3.MkOr(expressions);
        }catch(Z3Exception e){
            throw new RuntimeException("It could not create an or expression for the following expressions: " + String.valueOf(expressions));
        }
    }

    public boolean isSatisfiable(List<BoolExpr> expressions) {
        return check(expressions, True()).getFirst().equals(Status.SATISFIABLE);
    }

    public BoolExpr lessEqualZero(RealExpr clock) {
        return lessEqualThan(clock, Zero());
    }


    public BoolExpr simplify(BoolExpr expression){
        BoolExpr res = null;
        try {
            Goal g = z3.MkGoal(true, false, false);
            g.Assert(expression);
            ApplyResult ar = simplify.Apply(g);
            Goal[] subGoals = ar.Subgoals();
            BoolExpr[] formulas_0 = subGoals[0].Formulas();

            BoolExpr[] result = new BoolExpr[formulas_0.length];
            int i=0;
            for (BoolExpr boolExpr : formulas_0) {
                result[i++] = boolExpr;
            }

            res = z3.MkAnd(result);
            return res;
        } catch (Z3Exception e) {
            e.printStackTrace();
        }
        return res;
    }

}
