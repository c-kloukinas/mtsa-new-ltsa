package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

import java.util.List; /** Árbol booleano para la condición de cada arista. */
public class BoolExpr {
    public Kind kind() {
        return kind;
    }

    public BoolExpr child()            { return children.get(0); }
    public List<BoolExpr> children()   { return children; }  // ojo, choca con el nombre del campo
    public int apIndex()               { return apIndex; }

    enum Kind { TRUE, FALSE, AP, NOT, AND, OR }
    Kind kind;
    int apIndex;                         // solo si kind == AP; indexa en DPAInfo.aps
    List<BoolExpr> children;             // para NOT/AND/OR

    public static BoolExpr ofTrue()  { BoolExpr e = new BoolExpr(); e.kind = Kind.TRUE;  return e; }
    public static BoolExpr ofFalse() { BoolExpr e = new BoolExpr(); e.kind = Kind.FALSE; return e; }
    public static BoolExpr ofAp(int i) { BoolExpr e = new BoolExpr(); e.kind = Kind.AP; e.apIndex = i; return e; }
    public static BoolExpr ofNot(BoolExpr c) { BoolExpr e = new BoolExpr(); e.kind = Kind.NOT; e.children = List.of(c); return e; }
    public static BoolExpr ofAnd(List<BoolExpr> cs) { BoolExpr e = new BoolExpr(); e.kind = Kind.AND; e.children = cs; return e; }
    public static BoolExpr ofOr(List<BoolExpr> cs) { BoolExpr e = new BoolExpr(); e.kind = Kind.OR;  e.children = cs; return e; }
}
