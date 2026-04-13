#!/usr/bin/env python3
"""
SPOT: LTL -> DPA (parity, state-based, deterministic, colored)
Emite JSON con condiciones de arista como ÁRBOL booleano estructurado.
"""

import spot
import json
import sys


def formula_to_tree(f, ap_index):
    """
    Convierte un spot.formula (condición booleana sobre APs) a un árbol JSON
    compatible con la clase BoolExpr de Java.

    ap_index: dict str(ap) -> índice en la lista de APs del autómata
    """
    k = f.kind()  # spot.op.*

    if k == spot.op_tt:
        return {"kind": "TRUE"}
    if k == spot.op_ff:
        return {"kind": "FALSE"}
    if k == spot.op_ap:
        name = f.ap_name()
        return {"kind": "AP", "apIndex": ap_index[name], "apName": name}
    if k == spot.op_Not:
        return {"kind": "NOT", "children": [formula_to_tree(f[0], ap_index)]}
    if k == spot.op_And:
        return {"kind": "AND",
                "children": [formula_to_tree(f[i], ap_index) for i in range(f.size())]}
    if k == spot.op_Or:
        return {"kind": "OR",
                "children": [formula_to_tree(f[i], ap_index) for i in range(f.size())]}
    if k == spot.op_Xor:
        # a XOR b  ==  (a & !b) | (!a & b)
        a = formula_to_tree(f[0], ap_index)
        b = formula_to_tree(f[1], ap_index)
        return {"kind": "OR", "children": [
            {"kind": "AND", "children": [a, {"kind": "NOT", "children": [b]}]},
            {"kind": "AND", "children": [{"kind": "NOT", "children": [a]}, b]},
        ]}
    if k == spot.op_Implies:
        a = formula_to_tree(f[0], ap_index)
        b = formula_to_tree(f[1], ap_index)
        return {"kind": "OR", "children": [{"kind": "NOT", "children": [a]}, b]}
    if k == spot.op_Equiv:
        a = formula_to_tree(f[0], ap_index)
        b = formula_to_tree(f[1], ap_index)
        return {"kind": "OR", "children": [
            {"kind": "AND", "children": [a, b]},
            {"kind": "AND", "children": [{"kind": "NOT", "children": [a]},
                                         {"kind": "NOT", "children": [b]}]},
        ]}

    raise ValueError(f"Operador booleano no soportado en condición de arista: {f}")


def cond_bdd_to_tree(cond_bdd, bdict, ap_index):
    """Convierte la BDD de SPOT de una condición de arista a árbol JSON."""
    f = spot.bdd_to_formula(cond_bdd, bdict)
    return formula_to_tree(f, ap_index)


def extract_state_priority(dpa, state):
    """
    Para un DPA con aceptación state-based + colored, todas las aristas salientes
    de un mismo estado tienen la misma marca de aceptación, y esa marca es c(q).
    Devolvemos esa prioridad, o 0 si el estado no tiene salientes (no debería pasar).
    """
    for edge in dpa.out(state):
        return _mark_to_int(edge.acc)
    return 0


def _mark_to_int(acc):
    """
    mark_t -> entero de prioridad.
    En un autómata colored + state-based, acc tiene exactamente un color.
    """
    sets = list(acc.sets())  # lista de enteros con los colores en la marca
    if not sets:
        return 0
    return sets[0]


def ltl_to_dpa_json(formula_str):
    try:
        formula = spot.parse_formula(formula_str)

        # Traducir a DPA determinista, parity, STATE-BASED y COLORED
        # (colored = cada estado/arista tiene exactamente un color -> c(q) bien definida)
        dpa = spot.translate(formula, 'parity', 'deterministic',
                             'state-based-acceptance', 'colored')

        bdict = dpa.get_dict()
        aps = [str(ap) for ap in dpa.ap()]
        ap_index = {name: i for i, name in enumerate(aps)}

        # Prioridades por estado
        priority_by_state = [extract_state_priority(dpa, q)
                             for q in range(dpa.num_states())]
        max_priority = max(priority_by_state) if priority_by_state else 0

        info = {
            "formula": formula_str,
            "numStates": dpa.num_states(),
            "numEdges": dpa.num_edges(),
            "acceptanceCondition": str(dpa.get_acceptance()),
            "isDeterministic": bool(dpa.is_deterministic()),
            "aps": aps,
            "priorityByState": priority_by_state,
            "maxPriority": max_priority,
            "states": [
                {"id": q,
                 "isInitial": (q == dpa.get_init_state_number()),
                 "priority": priority_by_state[q]}
                for q in range(dpa.num_states())
            ],
            "transitions": [
                {
                    "source": int(e.src),
                    "target": int(e.dst),
                    "condition": cond_bdd_to_tree(e.cond, bdict, ap_index),
                    "acceptance": _mark_to_int(e.acc),
                }
                for q in range(dpa.num_states())
                for e in dpa.out(q)
            ],
        }
        return info

    except Exception as ex:
        return {"error": str(ex)}


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(json.dumps({"error": "LTL formula required"}))
        sys.exit(1)
    print(json.dumps(ltl_to_dpa_json(sys.argv[1]), indent=2))