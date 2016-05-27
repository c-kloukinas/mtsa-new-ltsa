package MTSSynthesis.controller.gr.time.model;

import ltsa.lts.Symbol;

import java.util.Stack;

/**
 * Created by ezecastellano on 26/05/16.
 */
public class LogicExpression {
    Symbol operand;
    Stack<Symbol> right;
    Stack<Symbol> left;

    public LogicExpression(Symbol operand, Stack<Symbol> right, Stack<Symbol> left){
        this.operand = operand;
        this.right = right;
        this.left = left;
    }

    public Stack<Symbol> getRight() {
        return right;
    }

    public Stack<Symbol> getLeft() {
        return left;
    }

    public Symbol getOperand() {
        return operand;
    }

    @Override
    public String toString() {
        return "(" + right.toString() + ") " + operand.toString() +"( "+ left.toString() +"" ;
    }
}
