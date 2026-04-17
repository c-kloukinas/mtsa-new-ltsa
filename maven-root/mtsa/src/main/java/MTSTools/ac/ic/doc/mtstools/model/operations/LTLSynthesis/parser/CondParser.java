package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser de condiciones booleanas sobre APs (formato tipo SPOT/HOA).
 * Acepta nombres entre comillas, identificadores bare o índices numéricos.
 * Devuelve un BoolExpr con APs ya resueltos a su índice en la lista de APs dada.
 */
public final class CondParser {

    private final String s;
    private final List<String> aps;   // orden estable; índice en esta lista = apIndex
    private int i;

    private CondParser(String s, List<String> aps) {
        this.s = s;
        this.aps = aps;
        this.i = 0;
    }

    public static BoolExpr parse(String s, List<String> aps) {
        CondParser p = new CondParser(s, aps);
        BoolExpr e = p.parseOr();
        p.skipWs();
        if (p.i != p.s.length()) {
            throw new IllegalArgumentException(
                    "Entrada no consumida en pos " + p.i + ": '" + s + "'");
        }
        return e;
    }

    // OR ::= AND ('|' AND)*
    private BoolExpr parseOr() {
        List<BoolExpr> parts = new ArrayList<>();
        parts.add(parseAnd());
        while (peek('|')) {
            consume('|');
            parts.add(parseAnd());
        }
        return parts.size() == 1 ? parts.get(0) : BoolExpr.ofOr(parts);
    }

    // AND ::= NOT ('&' NOT)*
    private BoolExpr parseAnd() {
        List<BoolExpr> parts = new ArrayList<>();
        parts.add(parseNot());
        while (peek('&')) {
            consume('&');
            parts.add(parseNot());
        }
        return parts.size() == 1 ? parts.get(0) : BoolExpr.ofAnd(parts);
    }

    // NOT ::= '!' NOT | ATOM
    private BoolExpr parseNot() {
        skipWs();
        if (peek('!')) {
            consume('!');
            return BoolExpr.ofNot(parseNot());
        }
        return parseAtom();
    }

    // ATOM ::= 't' | 'f' | '(' OR ')' | '"name"' | bareIdent | number
    private BoolExpr parseAtom() {
        skipWs();
        if (i >= s.length()) {
            throw new IllegalArgumentException("Atom esperado al final de '" + s + "'");
        }
        char c = s.charAt(i);

        if (c == '(') {
            consume('(');
            BoolExpr e = parseOr();
            skipWs();
            if (!peek(')')) {
                throw new IllegalArgumentException("Esperaba ')' en pos " + i + ": '" + s + "'");
            }
            consume(')');
            return e;
        }

        if (c == '"') {
            i++; // abre comillas
            int start = i;
            while (i < s.length() && s.charAt(i) != '"') i++;
            if (i >= s.length()) {
                throw new IllegalArgumentException("Comilla sin cerrar en '" + s + "'");
            }
            String name = s.substring(start, i);
            i++; // cierra comillas
            return BoolExpr.ofAp(resolveApIndex(name));
        }

        // 't' o 'f' (constantes booleanas), pero sólo si no son parte de un identificador más largo
        if ((c == 't' || c == 'f') && !isIdentChar(peekAt(i + 1))) {
            i++;
            return c == 't' ? BoolExpr.ofTrue() : BoolExpr.ofFalse();
        }

        // identificador bare o número
        if (isIdentStart(c)) {
            int start = i;
            while (i < s.length() && isIdentChar(s.charAt(i))) i++;
            String token = s.substring(start, i);

            // Si es enteramente numérico → índice
            if (token.chars().allMatch(Character::isDigit)) {
                int idx = Integer.parseInt(token);
                if (idx < 0 || idx >= aps.size()) {
                    throw new IllegalArgumentException(
                            "Índice de AP fuera de rango: " + idx + " (aps=" + aps.size() + ")");
                }
                return BoolExpr.ofAp(idx);
            }
            // Si no, es un nombre bare
            return BoolExpr.ofAp(resolveApIndex(token));
        }

        throw new IllegalArgumentException(
                "Atom inesperado en pos " + i + " ('" + c + "'): '" + s + "'");
    }

    private int resolveApIndex(String name) {
        int idx = aps.indexOf(name);
        if (idx < 0) {
            throw new IllegalArgumentException(
                    "AP desconocida: '" + name + "'. APs conocidas: " + aps);
        }
        return idx;
    }

    // ---- helpers léxicos ----
    private void skipWs() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    private boolean peek(char c) {
        skipWs();
        return i < s.length() && s.charAt(i) == c;
    }

    private void consume(char c) {
        skipWs();
        if (i >= s.length() || s.charAt(i) != c) {
            throw new IllegalArgumentException(
                    "Esperaba '" + c + "' en pos " + i + ": '" + s + "'");
        }
        i++;
    }

    private char peekAt(int pos) {
        return pos < s.length() ? s.charAt(pos) : '\0';
    }

    private static boolean isIdentStart(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private static boolean isIdentChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }
}