#!/usr/bin/env python3
"""
Script SPOT para convertir fórmula LTL a DPA
Se comunica con Java vía JSON
"""

import spot
import json
import sys

def ltl_to_dpa_json(formula_str):
    """
    Convierte fórmula LTL a DPA y retorna como JSON
    Compatible con java.org.json.JSONObject
    """
    try:
        # Parsear fórmula LTL
        formula = spot.parse_formula(formula_str)

        # Traducir a autómata (DPA)
        dpa = spot.translate(formula)

        # Extraer información del autómata
        automaton_info = {
            "formula": formula_str,
            "num_states": dpa.num_states(),
            "num_edges": dpa.num_edges(),
            "acceptance": str(dpa.get_acceptance()),
            "is_deterministic": dpa.is_deterministic(),
            "aps": [str(ap) for ap in dpa.ap()],
            "states": [],
            "transitions": []
        }

        # Extraer estados
        for state in range(dpa.num_states()):
            automaton_info["states"].append({
                "id": state,
                "is_initial": (state == 0)
            })

        # Extraer transiciones
        for state in range(dpa.num_states()):
            for edge in dpa.out(state):
                automaton_info["transitions"].append({
                    "source": edge.src,
                    "target": edge.dst,
                    "condition": str(edge.cond),
                    "acceptance": int(edge.acc) if edge.acc else 0
                })

        return automaton_info

    except Exception as e:
        return {"error": str(e)}

if __name__ == "__main__":
    if len(sys.argv) < 2:
        result = {"error": "LTL formula required"}
    else:
        formula = sys.argv[1]
        result = ltl_to_dpa_json(formula)

    # Retornar como JSON a stdout
    print(json.dumps(result, indent=2))