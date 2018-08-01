package ltsa.parser;

import com.creativewidgetworks.goldparser.engine.ParserException;
import com.creativewidgetworks.goldparser.engine.Reduction;
import com.creativewidgetworks.goldparser.parser.GOLDParser;
import com.creativewidgetworks.goldparser.parser.ProcessRule;
import com.creativewidgetworks.goldparser.parser.Variable;
import ltsa.parser.ReductionHandler;

@ProcessRule(rule = {
        "<Mtsa> ::= <Statements>",
        "<Statements> ::= <Statement> <Statements>",
        "<Statements> ::= <Statement>",
        "<Statement> ::= <Import>",
        "<Statement> ::= <Menu>",
        "<Statement> ::= <Const Def>",
        "<Statement> ::= <Range Def>",
        "<Statement> ::= <Fluent Def>",
        "<Statement> ::= <Assertion Def>",
        "<Statement> ::= <Set Def>",
        "<Statement> ::= <Composition Def>",
        "<Statement> ::= <Goal Def>",
        "<Label> ::= Ident",
        "<Label> ::= <Set>",
        "<Label> ::= <Label> '.' Ident",
        "<Labels> ::= <Labels> ',' <Label>",
        "<Labels> ::= <Label>",
        "<Labels> ::= <Label> '.' <Set>",
        "<Import> ::= import UpperIdent '=' String",
        "<Menu> ::= menu UpperIdent '=' <Label>",
        "<Range Def> ::= range UpperIdent '=' <Range>",
        "<Range> ::= <Exp> '..' <Exp>",
        "<Const Def> ::= const UpperIdent '=' <Exp>",
        "<Exp> ::= <Exp2>",
        "<Exp> ::= <Exp> '==' <Exp2>",
        "<Exp> ::= <Exp> '!=' <Exp2>",
        "<Exp> ::= <Exp> '>=' <Exp2>",
        "<Exp> ::= <Exp> '<=' <Exp2>",
        "<Exp> ::= <Exp> '>' <Exp2>",
        "<Exp> ::= <Exp> '<' <Exp2>",
        "<Exp2> ::= <Exp3>",
        "<Exp2> ::= <Exp2> '+' <Exp3>",
        "<Exp2> ::= <Exp2> '-' <Exp3>",
        "<Exp3> ::= <Exp4>",
        "<Exp3> ::= <Exp3> '*' <Exp4>",
        "<Exp3> ::= <Exp3> '/' <Exp4>",
        "<Exp3> ::= <Exp3> '%' <Exp4>",
        "<Exp4> ::= Ident",
        "<Exp4> ::= UpperIdent",
        "<Exp4> ::= Number",
        "<Exp4> ::= '(' <Exp> ')'",
        "<Fluent Def> ::= fluent UpperIdent '=' '<' <Fluent Set> ',' <Fluent Set> '>'",
        "<Fluent Set> ::= Ident",
        "<Fluent Set> ::= <Set Exp>",
        "<Set Def> ::= set UpperIdent '=' <Set Exp>",
        "<Set Exp> ::= <Set>",
        "<Set Exp> ::= <Set Exp> '\' <Set>",
        "<Set Exp> ::= <Set Exp> '+' <Set>",
        "<Set> ::= UpperIdent",
        "<Set> ::= '{' <Labels> '}'",
        "<Assertion Def> ::= <Assertion Kind> <Assertion>",
        "<Assertion Kind> ::= assert",
        "<Assertion Kind> ::= constraint",
        "<Assertion Kind> ::= 'ltl_property'",
        "<Assertion> ::= UpperIdent '=' <Ltl Exp> <Assertion Suffix>",
        "<Assertion Suffix> ::= '+' <Set>",
        "<Assertion Suffix> ::= ",
        "<Lts States> ::= <Lts States> ',' <Lts State>",
        "<Lts States> ::= <Lts State>",
        "<Lts State Label> ::= UpperIdent <Indexes>",
        "<Indexes> ::= <Index> <Indexes>",
        "<Indexes> ::= ",
        "<Index> ::= '[' <Exp> ']'",
        "<Index> ::= '[' Ident ':' UpperIdent ']'",
        "<Index> ::= '[' Ident ':' <Range> ']'",
        "<Lts State> ::= <Lts State Label> '=' '(' <Lts Transitions> ')'",
        "<Lts State> ::= <Lts State Label> '=' <Lts State Label>",
        "<Lts Transitions> ::= <Lts Transition>",
        "<Lts Transitions> ::= <Lts Transitions> '|' <Lts Transition>",
        "<Lts Transition> ::= <Lts Transition Prefix> <Lts Trace> '->' <Lts State Label>",
        "<Lts Transition Prefix> ::= when '(' <Exp> ')'",
        "<Lts Transition Prefix> ::= ",
        "<Lts Trace> ::= <Lts Trace Label>",
        "<Lts Trace> ::= <Lts Trace> '->' <Lts Trace Label>",
        "<Lts Trace Label> ::= <Lts Simple Trace Label>",
        "<Lts Trace Label> ::= <Lts Trace Label> '.' <Lts Simple Trace Label>",
        "<Lts Simple Trace Label> ::= <Label> <Indexes>",
        "<Lts Simple Trace Label> ::= <Index>",
        "<Composition Def> ::= <Composition Kind> <Composition> '.'",
        "<Composition Kind> ::= clousure",
        "<Composition Kind> ::= abstract",
        "<Composition Kind> ::= deterministic",
        "<Composition Kind> ::= minimal",
        "<Composition Kind> ::= compose",
        "<Composition Kind> ::= property",
        "<Composition Kind> ::= optimistic",
        "<Composition Kind> ::= pessimistic",
        "<Composition Kind> ::= component",
        "<Composition Kind> ::= controller",
        "<Composition Kind> ::= starenv",
        "<Composition Kind> ::= plant",
        "<Composition Kind> ::= checkCompatibility",
        "<Composition Kind> ::= probabilistic",
        "<Composition Kind> ::= mdp",
        "<Composition Kind> ::= ",
        "<Composition> ::= <Lts States>",
        "<Composition> ::= '||' UpperIdent '=' '(' <Composition Exp> ')' <Composition Suffix>",
        "<Composition Suffix> ::= '~' '{' UpperIdent '}'",
        "<Composition Suffix> ::= '@' <Set>",
        "<Composition Suffix> ::= ",
        "<Composition Exp> ::= <Composition Exp2>",
        "<Composition Exp> ::= <Composition Exp> '||' <Composition Exp2>",
        "<Composition Exp> ::= <Composition Exp> '++' <Composition Exp2>",
        "<Composition Exp> ::= <Composition Exp> '+ca' <Composition Exp2>",
        "<Composition Exp> ::= <Composition Exp> '+cr' <Composition Exp2>",
        "<Composition Exp2> ::= UpperIdent",
        "<Composition Exp2> ::= Ident <Indexes> ':' UpperIdent",
        "<Composition Exp2> ::= <Index> <Indexes> ':' UpperIdent",
        "<Goal Def> ::= controllerSpec UpperIdent '=' '{' <Goal Body> '}'",
        "<Goal Body> ::= <Goal Safety> <Goal Failure> <Goal Assumption> <Goal Liveness> <Goal Controllable>",
        "<Goal Safety> ::= safety '=' <Goal Exp>",
        "<Goal Safety> ::= ",
        "<Goal Failure> ::= failure '=' <Goal Exp>",
        "<Goal Failure> ::= ",
        "<Goal Assumption> ::= assumption '=' <Goal Exp>",
        "<Goal Assumption> ::= ",
        "<Goal Liveness> ::= liveness '=' <Goal Exp>",
        "<Goal Liveness> ::= ",
        "<Goal Controllable> ::= controllable '=' <Goal Exp>",
        "<Goal Exp> ::= '{' <Goal Exp2> '}'",
        "<Goal Exp2> ::= UpperIdent",
        "<Goal Exp2> ::= <Goal Exp2> ',' UpperIdent",
        "<Goal Exp2> ::= ",
        "<Ltl Exp> ::= <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '||' <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '++' <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '+ca' <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '+cr' <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> U <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> W <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '->' <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '<->' <Ltl Exp2>",
        "<Ltl Exp> ::= <Ltl Exp> '&&' <Ltl Exp2>",
        "<Ltl Exp2> ::= <Label>",
        "<Ltl Exp2> ::= '!' <Ltl Exp2>",
        "<Ltl Exp2> ::= X <Ltl Exp2>",
        "<Ltl Exp2> ::= '<>' <Ltl Exp2>",
        "<Ltl Exp2> ::= '[]' <Ltl Exp2>",
        "<Ltl Exp2> ::= '(' <Ltl Exp> ')'"
})

/**
 * Rule handler for the rules.
 */
public class RuleHandler extends Reduction {
    private GOLDParser theParser;

    public RuleHandler(GOLDParser parser) {
        theParser = parser;  // Save so execute() has access.
        Reduction reduction = parser.getCurrentReduction();
        if (reduction != null) {
            Variable result = ReductionHandler.execute(reduction);
            this.setValue(result);
            // Insert your code here
        } else {
            parser.raiseParserException(getClass().getSimpleName() + " expected to find a current reduction object.");
        }
    }


    @Override
    public void execute() throws ParserException {

        // Insert your code here
        // Creo que esto no lo voy a usar porque voy a popular los diccionarios arriba con el switch
    }
}