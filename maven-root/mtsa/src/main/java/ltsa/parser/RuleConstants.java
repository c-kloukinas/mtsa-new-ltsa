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
    final int RULE_LABEL_DOT_IDENT = 14;  // <Label> ::= <Label> '.' Ident
    final int RULE_LABELS_COMMA = 15;  // <Labels> ::= <Labels> ',' <Label>
    final int RULE_LABELS = 16;  // <Labels> ::= <Label>
    final int RULE_LABELS_DOT = 17;  // <Labels> ::= <Label> '.' <Set>
    final int RULE_IMPORT_IMPORT_UPPERIDENT_EQ_STRING = 18;  // <Import> ::= import UpperIdent '=' String
    final int RULE_MENU_MENU_UPPERIDENT_EQ = 19;  // <Menu> ::= menu UpperIdent '=' <Label>
    final int RULE_RANGEDEF_RANGE_UPPERIDENT_EQ = 20;  // <Range Def> ::= range UpperIdent '=' <Range>
    final int RULE_RANGE_DOTDOT = 21;  // <Range> ::= <Exp> '..' <Exp>
    final int RULE_CONSTDEF_CONST_UPPERIDENT_EQ = 22;  // <Const Def> ::= const UpperIdent '=' <Exp>
    final int RULE_EXP = 23;  // <Exp> ::= <Exp2>
    final int RULE_EXP_EQEQ = 24;  // <Exp> ::= <Exp> '==' <Exp2>
    final int RULE_EXP_EXCLAMEQ = 25;  // <Exp> ::= <Exp> '!=' <Exp2>
    final int RULE_EXP_GTEQ = 26;  // <Exp> ::= <Exp> '>=' <Exp2>
    final int RULE_EXP_LTEQ = 27;  // <Exp> ::= <Exp> '<=' <Exp2>
    final int RULE_EXP_GT = 28;  // <Exp> ::= <Exp> '>' <Exp2>
    final int RULE_EXP_LT = 29;  // <Exp> ::= <Exp> '<' <Exp2>
    final int RULE_EXP2 = 30;  // <Exp2> ::= <Exp3>
    final int RULE_EXP2_PLUS = 31;  // <Exp2> ::= <Exp2> '+' <Exp3>
    final int RULE_EXP2_MINUS = 32;  // <Exp2> ::= <Exp2> '-' <Exp3>
    final int RULE_EXP3 = 33;  // <Exp3> ::= <Exp4>
    final int RULE_EXP3_TIMES = 34;  // <Exp3> ::= <Exp3> '*' <Exp4>
    final int RULE_EXP3_DIV = 35;  // <Exp3> ::= <Exp3> '/' <Exp4>
    final int RULE_EXP3_PERCENT = 36;  // <Exp3> ::= <Exp3> '%' <Exp4>
    final int RULE_EXP4_IDENT = 37;  // <Exp4> ::= Ident
    final int RULE_EXP4_UPPERIDENT = 38;  // <Exp4> ::= UpperIdent
    final int RULE_EXP4_NUMBER = 39;  // <Exp4> ::= Number
    final int RULE_EXP4_LPAREN_RPAREN = 40;  // <Exp4> ::= '(' <Exp> ')'
    final int RULE_FLUENTDEF_FLUENT_UPPERIDENT_EQ_LT_COMMA_GT = 41;  // <Fluent Def> ::= fluent UpperIdent '=' '<' <Fluent Set> ',' <Fluent Set> '>'
    final int RULE_FLUENTSET_IDENT = 42;  // <Fluent Set> ::= Ident
    final int RULE_FLUENTSET = 43;  // <Fluent Set> ::= <Set Exp>
    final int RULE_SETDEF_SET_UPPERIDENT_EQ = 44;  // <Set Def> ::= set UpperIdent '=' <Set Exp>
    final int RULE_SETEXP = 45;  // <Set Exp> ::= <Set>
    final int RULE_SETEXP_BACKSLASH = 46;  // <Set Exp> ::= <Set Exp> '\' <Set>
    final int RULE_SETEXP_PLUS = 47;  // <Set Exp> ::= <Set Exp> '+' <Set>
    final int RULE_SET_UPPERIDENT = 48;  // <Set> ::= UpperIdent
    final int RULE_SET_LBRACE_RBRACE = 49;  // <Set> ::= '{' <Labels> '}'
    final int RULE_ASSERTIONDEF = 50;  // <Assertion Def> ::= <Assertion Kind> <Assertion>
    final int RULE_ASSERTIONKIND_ASSERT = 51;  // <Assertion Kind> ::= assert
    final int RULE_ASSERTIONKIND_CONSTRAINT = 52;  // <Assertion Kind> ::= constraint
    final int RULE_ASSERTIONKIND_LTL_PROPERTY = 53;  // <Assertion Kind> ::= 'ltl_property'
    final int RULE_ASSERTION_UPPERIDENT_EQ = 54;  // <Assertion> ::= UpperIdent '=' <Ltl Exp> <Assertion Suffix>
    final int RULE_ASSERTIONSUFFIX_PLUS = 55;  // <Assertion Suffix> ::= '+' <Set>
    final int RULE_ASSERTIONSUFFIX = 56;  // <Assertion Suffix> ::=
    final int RULE_LTSSTATES_COMMA = 57;  // <Lts States> ::= <Lts States> ',' <Lts State>
    final int RULE_LTSSTATES = 58;  // <Lts States> ::= <Lts State>
    final int RULE_LTSSTATELABEL_UPPERIDENT = 59;  // <Lts State Label> ::= UpperIdent <Indexes>
    final int RULE_INDEXES = 60;  // <Indexes> ::= <Index> <Indexes>
    final int RULE_INDEXES2 = 61;  // <Indexes> ::=
    final int RULE_INDEX_LBRACKET_RBRACKET = 62;  // <Index> ::= '[' <Exp> ']'
    final int RULE_INDEX_LBRACKET_IDENT_COLON_UPPERIDENT_RBRACKET = 63;  // <Index> ::= '[' Ident ':' UpperIdent ']'
    final int RULE_INDEX_LBRACKET_IDENT_COLON_RBRACKET = 64;  // <Index> ::= '[' Ident ':' <Range> ']'
    final int RULE_LTSSTATE_EQ_LPAREN_RPAREN = 65;  // <Lts State> ::= <Lts State Label> '=' '(' <Lts Transitions> ')'
    final int RULE_LTSSTATE_EQ = 66;  // <Lts State> ::= <Lts State Label> '=' <Lts State Label>
    final int RULE_LTSTRANSITIONS = 67;  // <Lts Transitions> ::= <Lts Transition>
    final int RULE_LTSTRANSITIONS_PIPE = 68;  // <Lts Transitions> ::= <Lts Transitions> '|' <Lts Transition>
    final int RULE_LTSTRANSITION_MINUSGT = 69;  // <Lts Transition> ::= <Lts Transition Prefix> <Lts Trace> '->' <Lts State Label>
    final int RULE_LTSTRANSITIONPREFIX_WHEN_LPAREN_RPAREN = 70;  // <Lts Transition Prefix> ::= when '(' <Exp> ')'
    final int RULE_LTSTRANSITIONPREFIX = 71;  // <Lts Transition Prefix> ::=
    final int RULE_LTSTRACE = 72;  // <Lts Trace> ::= <Lts Trace Label>
    final int RULE_LTSTRACE_MINUSGT = 73;  // <Lts Trace> ::= <Lts Trace> '->' <Lts Trace Label>
    final int RULE_LTSTRACELABEL = 74;  // <Lts Trace Label> ::= <Lts Simple Trace Label>
    final int RULE_LTSTRACELABEL_DOT = 75;  // <Lts Trace Label> ::= <Lts Trace Label> '.' <Lts Simple Trace Label>
    final int RULE_LTSSIMPLETRACELABEL = 76;  // <Lts Simple Trace Label> ::= <Label> <Indexes>
    final int RULE_LTSSIMPLETRACELABEL2 = 77;  // <Lts Simple Trace Label> ::= <Index>
    final int RULE_COMPOSITIONDEF_DOT = 78;  // <Composition Def> ::= <Composition Kind> <Composition> '.'
    final int RULE_COMPOSITIONKIND_CLOUSURE = 79;  // <Composition Kind> ::= clousure
    final int RULE_COMPOSITIONKIND_ABSTRACT = 80;  // <Composition Kind> ::= abstract
    final int RULE_COMPOSITIONKIND_DETERMINISTIC = 81;  // <Composition Kind> ::= deterministic
    final int RULE_COMPOSITIONKIND_MINIMAL = 82;  // <Composition Kind> ::= minimal
    final int RULE_COMPOSITIONKIND_COMPOSE = 83;  // <Composition Kind> ::= compose
    final int RULE_COMPOSITIONKIND_PROPERTY = 84;  // <Composition Kind> ::= property
    final int RULE_COMPOSITIONKIND_OPTIMISTIC = 85;  // <Composition Kind> ::= optimistic
    final int RULE_COMPOSITIONKIND_PESSIMISTIC = 86;  // <Composition Kind> ::= pessimistic
    final int RULE_COMPOSITIONKIND_COMPONENT = 87;  // <Composition Kind> ::= component
    final int RULE_COMPOSITIONKIND_CONTROLLER = 88;  // <Composition Kind> ::= controller
    final int RULE_COMPOSITIONKIND_STARENV = 89;  // <Composition Kind> ::= starenv
    final int RULE_COMPOSITIONKIND_PLANT = 90;  // <Composition Kind> ::= plant
    final int RULE_COMPOSITIONKIND_CHECKCOMPATIBILITY = 91;  // <Composition Kind> ::= checkCompatibility
    final int RULE_COMPOSITIONKIND_PROBABILISTIC = 92;  // <Composition Kind> ::= probabilistic
    final int RULE_COMPOSITIONKIND_MDP = 93;  // <Composition Kind> ::= mdp
    final int RULE_COMPOSITIONKIND = 94;  // <Composition Kind> ::=
    final int RULE_COMPOSITION = 95;  // <Composition> ::= <Lts States> //TODO: o son stateDef o son compositions Falta regla upperident de
    final int RULE_COMPOSITION_PIPEPIPE_UPPERIDENT_EQ_LPAREN_RPAREN = 96;  // <Composition> ::= '||' UpperIdent '=' '(' <Composition Exp> ')' <Composition Suffix>
    final int RULE_COMPOSITIONSUFFIX_TILDE_LBRACE_UPPERIDENT_RBRACE = 97;  // <Composition Suffix> ::= '~' '{' UpperIdent '}'
    final int RULE_COMPOSITIONSUFFIX_AT = 98;  // <Composition Suffix> ::= '@' <Set>
    final int RULE_COMPOSITIONSUFFIX = 99;  // <Composition Suffix> ::=
    final int RULE_COMPOSITIONEXP = 100;  // <Composition Exp> ::= <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PIPEPIPE = 101;  // <Composition Exp> ::= <Composition Exp> '||' <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PLUSPLUS = 102;  // <Composition Exp> ::= <Composition Exp> '++' <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PLUSCA = 103;  // <Composition Exp> ::= <Composition Exp> '+ca' <Composition Exp2>
    final int RULE_COMPOSITIONEXP_PLUSCR = 104;  // <Composition Exp> ::= <Composition Exp> '+cr' <Composition Exp2>
    final int RULE_COMPOSITIONEXP2_UPPERIDENT = 105;  // <Composition Exp2> ::= UpperIdent
    final int RULE_COMPOSITIONEXP2_IDENT_COLON_UPPERIDENT = 106;  // <Composition Exp2> ::= Ident <Indexes> ':' UpperIdent
    final int RULE_COMPOSITIONEXP2_COLON_UPPERIDENT = 107;  // <Composition Exp2> ::= <Index> <Indexes> ':' UpperIdent
    final int RULE_GOALDEF_CONTROLLERSPEC_UPPERIDENT_EQ_LBRACE_RBRACE = 108;  // <Goal Def> ::= controllerSpec UpperIdent '=' '{' <Goal Body> '}'
    final int RULE_GOALBODY = 109;  // <Goal Body> ::= <Goal Safety> <Goal Failure> <Goal Assumption> <Goal Liveness> <Goal Controllable>
    final int RULE_GOALSAFETY_SAFETY_EQ = 110;  // <Goal Safety> ::= safety '=' <Goal Exp>
    final int RULE_GOALSAFETY = 111;  // <Goal Safety> ::=
    final int RULE_GOALFAILURE_FAILURE_EQ = 112;  // <Goal Failure> ::= failure '=' <Goal Exp>
    final int RULE_GOALFAILURE = 113;  // <Goal Failure> ::=
    final int RULE_GOALASSUMPTION_ASSUMPTION_EQ = 114;  // <Goal Assumption> ::= assumption '=' <Goal Exp>
    final int RULE_GOALASSUMPTION = 115;  // <Goal Assumption> ::=
    final int RULE_GOALLIVENESS_LIVENESS_EQ = 116;  // <Goal Liveness> ::= liveness '=' <Goal Exp>
    final int RULE_GOALLIVENESS = 117;  // <Goal Liveness> ::=
    final int RULE_GOALCONTROLLABLE_CONTROLLABLE_EQ = 118;  // <Goal Controllable> ::= controllable '=' <Goal Exp>
    final int RULE_GOALEXP_LBRACE_RBRACE = 119;  // <Goal Exp> ::= '{' <Goal Exp2> '}'
    final int RULE_GOALEXP2_UPPERIDENT = 120;  // <Goal Exp2> ::= UpperIdent
    final int RULE_GOALEXP2_COMMA_UPPERIDENT = 121;  // <Goal Exp2> ::= <Goal Exp2> ',' UpperIdent
    final int RULE_GOALEXP2 = 122;  // <Goal Exp2> ::=
    final int RULE_LTLEXP = 123;  // <Ltl Exp> ::= <Ltl Exp2>
    final int RULE_LTLEXP_PIPEPIPE = 124;  // <Ltl Exp> ::= <Ltl Exp> '||' <Ltl Exp2>
    final int RULE_LTLEXP_PLUSPLUS = 125;  // <Ltl Exp> ::= <Ltl Exp> '++' <Ltl Exp2>
    final int RULE_LTLEXP_PLUSCA = 126;  // <Ltl Exp> ::= <Ltl Exp> '+ca' <Ltl Exp2>
    final int RULE_LTLEXP_PLUSCR = 127;  // <Ltl Exp> ::= <Ltl Exp> '+cr' <Ltl Exp2>
    final int RULE_LTLEXP_U = 128;  // <Ltl Exp> ::= <Ltl Exp> U <Ltl Exp2>
    final int RULE_LTLEXP_W = 129;  // <Ltl Exp> ::= <Ltl Exp> W <Ltl Exp2>
    final int RULE_LTLEXP_MINUSGT = 130;  // <Ltl Exp> ::= <Ltl Exp> '->' <Ltl Exp2>
    final int RULE_LTLEXP_LTMINUSGT = 131;  // <Ltl Exp> ::= <Ltl Exp> '<->' <Ltl Exp2>
    final int RULE_LTLEXP_AMPAMP = 132;  // <Ltl Exp> ::= <Ltl Exp> '&&' <Ltl Exp2>
    final int RULE_LTLEXP2 = 133;  // <Ltl Exp2> ::= <Label>
    final int RULE_LTLEXP2_EXCLAM = 134;  // <Ltl Exp2> ::= '!' <Ltl Exp2>
    final int RULE_LTLEXP2_X = 135;  // <Ltl Exp2> ::= X <Ltl Exp2>
    final int RULE_LTLEXP2_LTGT = 136;  // <Ltl Exp2> ::= '<>' <Ltl Exp2>
    final int RULE_LTLEXP2_LBRACKETRBRACKET = 137;  // <Ltl Exp2> ::= '[]' <Ltl Exp2>
    final int RULE_LTLEXP2_LPAREN_RPAREN = 138;  // <Ltl Exp2> ::= '(' <Ltl Exp> ')'
}
