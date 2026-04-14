#!/usr/bin/env python3
"""
Script SPOT mejorado para convertir fórmula LTL a DPA
Con mejor manejo de errores y debugging
"""

import spot
import json
import sys
import traceback

def ltl_to_dpa_json(formula_str):
    """
    Convierte fórmula LTL a DPA y retorna como JSON
    Con manejo robusto de errores
    """
    try:
        # Validar entrada
        if not formula_str or not formula_str.strip():
            return {"error": "Empty formula"}

        print(f"DEBUG: Parsing formula: {formula_str}", file=sys.stderr)

        # Parsear fórmula LTL
        try:
            formula = spot.parse_formula(formula_str)
        except Exception as e:
            return {
                "error": f"Failed to parse formula: {str(e)}",
                "formula": formula_str
            }

        print(f"DEBUG: Formula parsed successfully", file=sys.stderr)

        # Traducir a autómata (DPA)
        try:
            dpa = spot.translate(formula)
        except Exception as e:
            return {
                "error": f"Failed to translate to DPA: {str(e)}",
                "formula": formula_str
            }

        print(f"DEBUG: DPA created with {dpa.num_states()} states", file=sys.stderr)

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

        print(f"DEBUG: Extracting states and transitions", file=sys.stderr)

        # Extraer estados
        try:
            for state in range(dpa.num_states()):
                automaton_info["states"].append({
                    "id": state,
                    "is_initial": (state == 0)
                })
        except Exception as e:
            print(f"DEBUG: Error extracting states: {e}", file=sys.stderr)
            return {"error": f"Error extracting states: {str(e)}"}

        # Extraer transiciones con condiciones legibles
        try:
            for state in range(dpa.num_states()):
                for edge in dpa.out(state):
                    # Convertir condición BDD a fórmula legible
                    condition_formula = extract_condition_formula(edge.cond, dpa)

                    # Convertir mark_t a entero
                    acceptance_value = convert_mark_t_to_int(edge.acc)
                    automaton_info["transitions"].append({
                        "source": edge.src,
                        "target": edge.dst,
                        "condition": condition_formula,
                        "condition_raw": str(edge.cond),
                        "acceptance": acceptance_value
                    })
        except Exception as e:
            print(f"DEBUG: Error extracting transitions: {e}", file=sys.stderr)
            traceback.print_exc(file=sys.stderr)
            return {"error": f"Error extracting transitions: {str(e)}"}

        print(f"DEBUG: Extracted {len(automaton_info['transitions'])} transitions", file=sys.stderr)

        return automaton_info

    except Exception as e:
        print(f"DEBUG: Unexpected error: {e}", file=sys.stderr)
        traceback.print_exc(file=sys.stderr)
        return {
            "error": f"Unexpected error: {str(e)}",
            "formula": formula_str
        }


def extract_condition_formula(bdd_condition, automaton):
    """
    Extrae una fórmula legible de un BDD de SPOT
    """
    try:
        # Método 1: Convertir BDD a fórmula usando to_formula()
        formula_str = str(bdd_condition)
        if True:
            try:
                # SPOT puede convertir el BDD a una fórmula legible
                formula = spot.bdd_to_formula(bdd_condition, automaton.get_dict())
                if formula is not None:
                    return str(formula)
            except:
                pass

        # Método 2: Si Método 1 falla, usar representación del BDD
        return formula_str

    except Exception as e:
        return str(bdd_condition)


def convert_mark_t_to_int(mark):
    """
    Convierte un objeto mark_t de SPOT a entero
    """
    try:
        # Si es None o falsy, retornar 0
        if not mark:
            return 0

        # Convertir a string
        mark_str = str(mark)

        # Si es una marca vacía
        if mark_str == "{}" or mark_str == "" or mark_str == "0x0":
            return 0

        # Intentar extraer número del string
        import re

        # Buscar números hexadecimales (0x...)
        hex_match = re.search(r'0x([0-9a-fA-F]+)', mark_str)
        if hex_match:
            return int(hex_match.group(1), 16)

        # Buscar números decimales entre llaves {...}
        num_match = re.search(r'\{?(\d+)\}?', mark_str)
        if num_match:
            return int(num_match.group(1))

        # Si todo falla, retornar 0
        return 0

    except Exception as e:
        print(f"DEBUG: Warning converting mark_t: {e}", file=sys.stderr)
        return 0


if __name__ == "__main__":
    try:
        if len(sys.argv) < 2:
            result = {"error": "LTL formula required"}
        else:
            formula = sys.argv[1]
            print(f"DEBUG: Starting conversion for: {formula}", file=sys.stderr)
            result = ltl_to_dpa_json(formula)

        # Retornar como JSON a stdout
        json_output = json.dumps(result, indent=2)
        print(json_output)

    except Exception as e:
        print(f"DEBUG: Fatal error in main: {e}", file=sys.stderr)
        traceback.print_exc(file=sys.stderr)
        error_result = {"error": f"Fatal error: {str(e)}"}
        print(json.dumps(error_result))