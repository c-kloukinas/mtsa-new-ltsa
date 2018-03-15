package ltsa.parser;

public interface RuleConstants {
    final int RULE_MTSA = 0;  // <Mtsa> ::= <Statements>
    final int RULE_STATEMENTS = 1;  // <Statements> ::= <Statement> <Statements>
    final int RULE_STATEMENTS2 = 2;  // <Statements> ::= <Statement>
    final int RULE_STATEMENT = 3;  // <Statement> ::= <Import>
    final int RULE_STATEMENT2 = 4;  // <Statement> ::= <Menu>
    final int RULE_STATEMENT3 = 5;  // <Statement> ::= <Const Def>
    final int RULE_STATEMENT4 = 6;  // <Statement> ::= <Range Def>
    final int RULE_STATEMENT5 = 7;  // <Statement> ::= <Fluent Def>
    final int RULE_STATEMENT6 = 8;  // <Statement> ::= <Assertion Def>
    final int RULE_STATEMENT7 = 9;  // <Statement> ::= <Set Def>
    final int RULE_STATEMENT8 = 10;  // <Statement> ::= <Composition Def>
    final int RULE_STATEMENT9 = 11;  // <Statement> ::= <Goal Def>
    final int RULE_LABEL_IDENT = 12;  // <Label> ::= Ident
    final int RULE_LABEL = 13;  // <Label> ::= <Set>
    final int RULE_LABELS_COMMA = 14;  // <Labels> ::= <Labels> ',' <Label>
    final int RULE_LABELS = 15;  // <Labels> ::= <Label>
    final int RULE_IMPORT_IMPORT_UPPERIDENT_EQ_STRING = 16;  // <Import> ::= import UpperIdent '=' String
    final int RULE_MENU_MENU_UPPERIDENT_EQ = 17;  // <Menu> ::= menu UpperIdent '=' <Label>
    final int RULE_RANGEDEF_RANGE_UPPERIDENT_EQ = 18;  // <Range Def> ::= range UpperIdent '=' <Range>
    final int RULE_RANGE_DOTDOT = 19;  // <Range> ::= <Exp> '..' <Exp>
    final int RULE_CONSTDEF_CONST_UPPERIDENT_EQ = 20;  // <Const Def> ::= const UpperIdent '=' <Exp>
    final int RULE_EXP = 21;  // <Exp> ::= <Exp2>
    final int RULE_EXP_EQEQ = 22;  // <Exp> ::= <Exp> '==' <Exp2>
    final int RULE_EXP_EXCLAMEQ = 23;  // <Exp> ::= <Exp> '!=' <Exp2>
    final int RULE_EXP_GTEQ = 24;  // <Exp> ::= <Exp> '>=' <Exp2>
    final int RULE_EXP_LTEQ = 25;  // <Exp> ::= <Exp> '<=' <Exp2>
    final int RULE_EXP_GT = 26;  // <Exp> ::= <Exp> '>' <Exp2>
    final int RULE_EXP_LT = 27;  // <Exp> ::= <Exp> '<' <Exp2>
    final int RULE_EXP2 = 28;  // <Exp2> ::= <Exp3>
    final int RULE_EXP2_PLUS = 29;  // <Exp2> ::= <Exp2> '+' <Exp3>
    final int RULE_EXP2_MINUS = 30;  // <Exp2> ::= <Exp2> '-' <Exp3>
    final int RULE_EXP3 = 31;  // <Exp3> ::= <Exp4>
    final int RULE_EXP3_TIMES = 32;  // <Exp3> ::= <Exp3> '*' <Exp4>
    final int RULE_EXP3_DIV = 33;  // <Exp3> ::= <Exp3> '/' <Exp4>
    final int RULE_EXP3_PERCENT = 34;  // <Exp3> ::= <Exp3> '%' <Exp4>
    final int RULE_EXP4_IDENT = 35;  // <Exp4> ::= Ident
    final int RULE_EXP4_UPPERIDENT = 36;  // <Exp4> ::= UpperIdent
    final int RULE_EXP4_NUMBER = 37;  // <Exp4> ::= Number
    final int RULE_EXP4_LPAREN_RPAREN = 38;  // <Exp4> ::= '(' <Exp> ')'
    final int RULE_FLUENTDEF_FLUENT_UPPERIDENT_EQ_LT_COMMA_GT = 39;  // <Fluent Def> ::= fluent UpperIdent '=' '<' <Fluent Set> ',' <Fluent Set> '>'
    final int RULE_FLUENTSET_IDENT = 40;  // <Fluent Set> ::= Ident
    final int RULE_FLUENTSET = 41;  // <Fluent Set> ::= <Set Exp>
    final int RULE_SETDEF_SET_UPPERIDENT_EQ = 42;  // <Set Def> ::= set UpperIdent '=' <Set Exp>
    final int RULE_SETEXP = 43;  // <Set Exp> ::= <Set>
    final int RULE_SETEXP_BACKSLASH = 44;  // <Set Exp> ::= <Set Exp> '\' <Set>
    final int RULE_SETEXP_PLUS = 45;  // <Set Exp> ::= <Set Exp> '+' <Set>
    final int RULE_SET_UPPERIDENT = 46;  // <Set> ::= UpperIdent
    final int RULE_SET_LBRACE_RBRACE = 47;  // <Set> ::= '{' <Labels> '}'
    final int RULE_ASSERTIONDEF = 48;  // <Assertion Def> ::= <Assertion Kind> <Assertion>
    final int RULE_ASSERTIONKIND_ASSERT = 49;  // <Assertion Kind> ::= assert
    final int RULE_ASSERTIONKIND_CONSTRAINT = 50;  // <Assertion Kind> ::= constraint
    final int RULE_ASSERTIONKIND_LTL_PROPERTY = 51;  // <Assertion Kind> ::= 'ltl_property'
    final int RULE_ASSERTION_UPPERIDENT_EQ = 52;  // <Assertion> ::= UpperIdent '=' <Ltl Exp> <Assertion Suffix>
    final int RULE_ASSERTIONSUFFIX_PLUS = 53;  // <Assertion Suffix> ::= '+' <Set>
    final int RULE_ASSERTIONSUFFIX = 54;  // <Assertion Suffix> ::=
    final int RULE_LTSSTATES_COMMA = 55;  // <Lts States> ::= <Lts States> ',' <Lts State>
    final int RULE_LTSSTATES = 56;  // <Lts States> ::= <Lts State>
    final int RULE_LTSSTATELABEL_UPPERIDENT = 57;  // <Lts State Label> ::= UpperIdent <Indexes>
    final int RULE_INDEXES = 58;  // <Indexes> ::= <Index> <Indexes>
    final int RULE_INDEXES2 = 59;  // <Indexes> ::=
    final int RULE_INDEX_LBRACKET_RBRACKET = 60;  // <Index> ::= '[' <Exp> ']'
    final int RULE_INDEX_LBRACKET_IDENT_COLON_UPPERIDENT_RBRACKET = 61;  // <Index> ::= '[' Ident ':' UpperIdent ']'
    final int RULE_INDEX_LBRACKET_IDENT_COLON_RBRACKET = 62;  // <Index> ::= '[' Ident ':' <Range> ']'
    final int RULE_LTSSTATE_EQ_LPAREN_RPAREN = 63;  // <Lts State> ::= <Lts State Label> '=' '(' <Lts Transitions> ')'
    final int RULE_LTSSTATE_EQ = 64;  // <Lts State> ::= <Lts State Label> '=' <Lts State Label>
    final int RULE_LTSTRANSITIONS = 65;  // <Lts Transitions> ::= <Lts Transition>
    final int RULE_LTSTRANSITIONS_PIPE = 66;  // <Lts Transitions> ::= <Lts Transitions> '|' <Lts Transition>
    final int RULE_LTSTRANSITION_MINUSGT = 67;  // <Lts Transition> ::= <Lts Transition Prefix> <Lts Trace> '->' <Lts State Label>
    final int RULE_LTSTRANSITIONPREFIX_WHEN_LPAREN_RPAREN = 68;  // <Lts Transition Prefix> ::= when '(' <Exp> ')'
    final int RULE_LTSTRANSITIONPREFIX = 69;  // <Lts Transition Prefix> ::=
    final int RULE_LTSTRACE = 70;  // <Lts Trace> ::= <Lts Trace Label>
    final int RULE_LTSTRACE_MINUSGT = 71;  // <Lts Trace> ::= <Lts Trace> '->' <Lts Trace Label>
    final int RULE_LTSTRACELABEL = 72;  // <Lts Trace Label> ::= <Lts Simple Trace Label>
    final int RULE_LTSTRACELABEL_DOT = 73;  // <Lts Trace Label> ::= <Lts Trace Label> '.' <Lts Simple Trace Label>
    final int RULE_LTSSIMPLETRACELABEL = 74;  // <Lts Simple Trace Label> ::= <Label> <Indexes>
    final int RULE_LTSSIMPLETRACELABEL2 = 75;  // <Lts Simple Trace Label> ::= <Index>
    final int RULE_COMPOSITIONDEF_DOT = 76;  // <Composition Def> ::= <Composition Kind> <Composition> '.'
    final int RULE_COMPOSITIONKIND_CLOUSURE = 77;  // <Composition Kind> ::= clousure
    final int RULE_COMPOSITIONKIND_ABSTRACT = 78;  // <Composition Kind> ::= abstract
    final int RULE_COMPOSITIONKIND_DETERMINISTIC = 79;  // <Composition Kind> ::= deterministic
    final int RULE_COMPOSITIONKIND_MINIMAL = 80;  // <Composition Kind> ::= minimal
    final int RULE_COMPOSITIONKIND_COMPOSE = 81;  // <Composition Kind> ::= compose
    final int RULE_COMPOSITIONKIND_PROPERTY = 82;  // <Composition Kind> ::= property
    final int RULE_COMPOSITIONKIND_OPTIMISTIC = 83;  // <Composition Kind> ::= optimistic
    final int RULE_COMPOSITIONKIND_PESSIMISTIC = 84;  // <Composition Kind> ::= pessimistic
    final int RULE_COMPOSITIONKIND_COMPONENT = 85;  // <Composition Kind> ::= component
    final int RULE_COMPOSITIONKIND_CONTROLLER = 86;  // <Composition Kind> ::= controller
    final int RULE_COMPOSITIONKIND_STARENV = 87;  // <Composition Kind> ::= starenv
    final int RULE_COMPOSITIONKIND_PLANT = 88;  // <Composition Kind> ::= plant
    final int RULE_COMPOSITIONKIND_CHECKCOMPATIBILITY = 89;  // <Composition Kind> ::= checkCompatibility
    final int RULE_COMPOSITIONKIND_PROBABILISTIC = 90;  // <Composition Kind> ::= probabilistic
    final int RULE_COMPOSITIONKIND_MDP = 91;  // <Composition Kind> ::= mdp
    final int RULE_COMPOSITIONKIND = 92;  // <Composition Kind> ::=
    final int RULE_COMPOSITION = 93;  // <Composition> ::= <Lts States>
    final int RULE_COMPOSITION_PIPEPIPE_UPPERIDENT_EQ_LPAREN_RPAREN = 94;  // <Composition> ::= '||' UpperIdent '=' '(' <Composition Exp> ')' <Composition Suffix>
    final int RULE_COMPOSITIONSUFFIX_TILDE_LBRACE_UPPERIDENT_RBRACE = 95;  // <Composition Suffix> ::= '~' '{' UpperIdent '}'
    final int RULE_COMPOSITIONSUFFIX_AT = 96;  // <Composition Suffix> ::= '@' <Set>
    final int RULE_COMPOSITIONSUFFIX = 97;  // <Composition Suffix> ::=
    final int RULE_COMPOSITIONEXP = 98;  // <Composition Exp> ::= <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PIPEPIPE = 99;  // <Composition Exp> ::= <Composition Exp> '||' <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PLUSPLUS = 100;  // <Composition Exp> ::= <Composition Exp> '++' <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PLUSCA = 101;  // <Composition Exp> ::= <Composition Exp> '+ca' <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PLUSCR = 102;  // <Composition Exp> ::= <Composition Exp> '+cr' <Composition Exp2>
    final int RULE_COMPOSITIONEXP2_UPPERIDENT = 103;  // <Composition Exp2> ::= UpperIdent
    final int RULE_COMPOSITIONEXP2_IDENT_COLON_UPPERIDENT = 104;  // <Composition Exp2> ::= Ident <Indexes> ':' UpperIdent
    final int RULE_COMPOSITIONEXP2_COLON_UPPERIDENT = 105;  // <Composition Exp2> ::= <Index> <Indexes> ':' UpperIdent
    final int RULE_GOALDEF_CONTROLLERSPEC_UPPERIDENT_EQ_LBRACE_RBRACE = 106;  // <Goal Def> ::= controllerSpec UpperIdent '=' '{' <Goal Body> '}'
    final int RULE_GOALBODY = 107;  // <Goal Body> ::= <Goal Safety> <Goal Failure> <Goal Assumption> <Goal Liveness> <Goal Controllable>
    final int RULE_GOALSAFETY_SAFETY_EQ = 108;  // <Goal Safety> ::= safety '=' <Goal Exp>
    final int RULE_GOALSAFETY = 109;  // <Goal Safety> ::=
    final int RULE_GOALFAILURE_FAILURE_EQ = 110;  // <Goal Failure> ::= failure '=' <Goal Exp>
    final int RULE_GOALFAILURE = 111;  // <Goal Failure> ::=
    final int RULE_GOALASSUMPTION_ASSUMPTION_EQ = 112;  // <Goal Assumption> ::= assumption '=' <Goal Exp>
    final int RULE_GOALASSUMPTION = 113;  // <Goal Assumption> ::=
    final int RULE_GOALLIVENESS_LIVENESS_EQ = 114;  // <Goal Liveness> ::= liveness '=' <Goal Exp>
    final int RULE_GOALLIVENESS = 115;  // <Goal Liveness> ::=
    final int RULE_GOALCONTROLLABLE_CONTROLLABLE_EQ = 116;  // <Goal Controllable> ::= controllable '=' <Goal Exp>
    final int RULE_GOALEXP_LBRACE_RBRACE = 117;  // <Goal Exp> ::= '{' <Goal Exp2> '}'
    final int RULE_GOALEXP2_UPPERIDENT = 118;  // <Goal Exp2> ::= UpperIdent
    final int RULE_GOALEXP2_COMMA_UPPERIDENT = 119;  // <Goal Exp2> ::= <Goal Exp2> ',' UpperIdent
    final int RULE_GOALEXP2 = 120;  // <Goal Exp2> ::=
    final int RULE_LTLEXP = 121;  // <Ltl Exp> ::= <Ltl Exp2>
    final int RULE_LTLEXP_PIPEPIPE = 122;  // <Ltl Exp> ::= <Ltl Exp> '||' <Ltl Exp2>
    final int RULE_LTLEXP_PLUSPLUS = 123;  // <Ltl Exp> ::= <Ltl Exp> '++' <Ltl Exp2>
    final int RULE_LTLEXP_PLUSCA = 124;  // <Ltl Exp> ::= <Ltl Exp> '+ca' <Ltl Exp2>
    final int RULE_LTLEXP_PLUSCR = 125;  // <Ltl Exp> ::= <Ltl Exp> '+cr' <Ltl Exp2>
    final int RULE_LTLEXP_U = 126;  // <Ltl Exp> ::= <Ltl Exp> U <Ltl Exp2>
    final int RULE_LTLEXP_W = 127;  // <Ltl Exp> ::= <Ltl Exp> W <Ltl Exp2>
    final int RULE_LTLEXP_MINUSGT = 128;  // <Ltl Exp> ::= <Ltl Exp> '->' <Ltl Exp2>
    final int RULE_LTLEXP_LTMINUSGT = 129;  // <Ltl Exp> ::= <Ltl Exp> '<->' <Ltl Exp2>
    final int RULE_LTLEXP_AMPAMP = 130;  // <Ltl Exp> ::= <Ltl Exp> '&&' <Ltl Exp2>
    final int RULE_LTLEXP2 = 131;  // <Ltl Exp2> ::= <Label>
    final int RULE_LTLEXP2_EXCLAM = 132;  // <Ltl Exp2> ::= '!' <Ltl Exp2>
    final int RULE_LTLEXP2_X = 133;  // <Ltl Exp2> ::= X <Ltl Exp2>
    final int RULE_LTLEXP2_LTGT = 134;  // <Ltl Exp2> ::= '<>' <Ltl Exp2>
    final int RULE_LTLEXP2_LBRACKETRBRACKET = 135;  // <Ltl Exp2> ::= '[]' <Ltl Exp2>
    final int RULE_LTLEXP2_LPAREN_RPAREN = 136;  // <Ltl Exp2> ::= '(' <Ltl Exp> ')'
}
