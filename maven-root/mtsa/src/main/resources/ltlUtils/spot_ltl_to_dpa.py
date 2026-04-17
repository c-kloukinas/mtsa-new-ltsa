#!/usr/bin/env python3
"""
Script SPOT mejorado para convertir fórmula LTL a DPA
Con soporte para aceptación por estado y por transición
"""

import spot
import json
import sys
import re
import traceback


def ltl_to_dpa_json(formula_str):
    try:
        if not formula_str or not formula_str.strip():
            return {"error": "Empty formula"}

        print(f"DEBUG: Parsing formula: {formula_str}", file=sys.stderr)

        try:
            formula = spot.parse_formula(formula_str)
        except Exception as e:
            return {"error": f"Failed to parse formula: {str(e)}", "formula": formula_str}

        print(f"DEBUG: Formula parsed successfully", file=sys.stderr)

        # Traducir a DPA con aceptación por estado (parity, determinista, completo)
        try:
            # Paso 1: traducir a determinista
            aut = spot.translate(formula, 'deterministic', 'complete')
            ap_names = [ap.ap_name() for ap in aut.ap()]

            # Paso 2: convertir a parity + state-based
            dpa = spot.to_parity(aut)
            dpa = spot.sbacc(dpa)

            # Paso 3: si quedó Büchi con 1 set, expandir a 2 colores manualmente
            if dpa.num_sets() <= 1:
                print(f"DEBUG: Büchi con {dpa.num_sets()} set(s), expandiendo a parity 2 colores", file=sys.stderr)
                dpa = force_two_color_parity(dpa)

            print(f"DEBUG: Final acceptance: {dpa.get_acceptance()}", file=sys.stderr)
            print(f"DEBUG: Final num sets: {dpa.num_sets()}", file=sys.stderr)
            print(f"DEBUG: Final state-based: {dpa.prop_state_acc().is_true()}", file=sys.stderr)

        except Exception as e:
            return {"error": f"Failed to translate to DPA: {str(e)}", "formula": formula_str}

        print(f"DEBUG: DPA created with {dpa.num_states()} states", file=sys.stderr)

        state_acc = dpa.prop_state_acc().is_true()
        print(f"DEBUG: State-based acceptance: {state_acc}", file=sys.stderr)
        print(f"DEBUG: Acceptance: {dpa.get_acceptance()}", file=sys.stderr)

        # Extraer número de colores de la acceptance condition
        num_sets = dpa.num_sets()
        print(f"DEBUG: Number of acceptance sets: {num_sets}", file=sys.stderr)

        automaton_info = {
            "formula": formula_str,
            "num_states": dpa.num_states(),
            "num_edges": dpa.num_edges(),
            "acceptance": str(dpa.get_acceptance()),
            "num_acceptance_sets": num_sets,
            "is_deterministic": dpa.is_deterministic(),
            "is_state_acc": state_acc,
            "aps": ap_names,   #uso la lista guardada, NO dpa.ap()
            "states": [],
            "transitions": []
        }

        # Extraer estados con su aceptación
        for state in range(dpa.num_states()):
            state_info = {
                "id": state,
                "is_initial": (state == 0)
            }

            if state_acc:
                # En state-based acceptance, todas las transiciones salientes de un
                # estado comparten la misma marca. Tomamos la primera.
                acc_value = -1
                for edge in dpa.out(state):
                    mark_str = str(edge.acc)
                    print(f"DEBUG: State {state}, edge mark raw = '{mark_str}'", file=sys.stderr)
                    acc_value = extract_acceptance_set(edge.acc)
                    break  # todas las salientes tienen la misma marca

                if acc_value == -1:
                    # Estado sin transiciones salientes (no debería pasar con 'complete')
                    print(f"DEBUG: WARNING - State {state} has no outgoing edges", file=sys.stderr)
                    acc_value = 0

                state_info["acceptance"] = acc_value
            else:
                state_info["acceptance"] = None  # la aceptación está en las transiciones

            automaton_info["states"].append(state_info)

        # Extraer transiciones
        for state in range(dpa.num_states()):
            for edge in dpa.out(state):
                condition_formula = extract_condition_formula(edge.cond, dpa)

                trans_info = {
                    "source": edge.src,
                    "target": edge.dst,
                    "condition": condition_formula,
                    "condition_raw": str(edge.cond),
                }

                if state_acc:
                    # Redundante con el estado, pero lo incluimos para compatibilidad
                    trans_info["acceptance"] = extract_acceptance_set(edge.acc)
                else:
                    trans_info["acceptance"] = extract_acceptance_set(edge.acc)

                automaton_info["transitions"].append(trans_info)

        print(f"DEBUG: Extracted {len(automaton_info['transitions'])} transitions", file=sys.stderr)

        # Resumen de prioridades
        if state_acc:
            prios = [s["acceptance"] for s in automaton_info["states"]]
            print(f"DEBUG: State priorities: {prios}", file=sys.stderr)

        return automaton_info

    except Exception as e:
        print(f"DEBUG: Unexpected error: {e}", file=sys.stderr)
        traceback.print_exc(file=sys.stderr)
        return {"error": f"Unexpected error: {str(e)}", "formula": formula_str}


def force_two_color_parity(aut):
    """
    Para un autómata Büchi Inf(0) state-based, convierte a parity min even con 2 colores:
      - Estados que tienen marca {0} → color 0 (par, aceptante)
      - Estados sin marca → color 1 (impar, rechazante)
    """
    # Averiguar qué estados están en el acceptance set 0
    states_in_set0 = set()
    for s in range(aut.num_states()):
        for edge in aut.out(s):
            mark_str = str(edge.acc)
            if '{0}' in mark_str:
                states_in_set0.add(s)
            break  # state-based: una arista basta

    print(f"DEBUG: States in acceptance set 0: {states_in_set0}", file=sys.stderr)

    # Crear nuevo autómata con 2 acceptance sets
    new_aut = spot.make_twa_graph(aut.get_dict())
    new_aut.set_acceptance(2, spot.acc_code('parity min even 2'))
    new_aut.new_states(aut.num_states())
    new_aut.set_init_state(aut.get_init_state_number())

    for s in range(aut.num_states()):
        for edge in aut.out(s):
            if s in states_in_set0:
                new_aut.new_edge(edge.src, edge.dst, edge.cond, [0])
            else:
                new_aut.new_edge(edge.src, edge.dst, edge.cond, [1])

    new_aut.prop_state_acc(True)
    new_aut.prop_deterministic(True)
    new_aut.prop_complete(True)

    return new_aut


def extract_acceptance_set(mark):
    """
    Extrae el número de acceptance set de un mark_t de SPOT.
    Para parity, cada marca contiene exactamente un set: {0}, {1}, {2}, etc.
    Devuelve el entero del set, o -1 si la marca está vacía.
    """
    try:
        mark_str = str(mark)

        # Marca vacía
        if not mark_str or mark_str in ("{}", "", "0x0"):
            return -1

        # Extraer el número dentro de llaves: {0}, {1}, {2}...
        m = re.search(r'\{(\d+)\}', mark_str)
        if m:
            return int(m.group(1))

        # Fallback: buscar cualquier número
        m = re.search(r'(\d+)', mark_str)
        if m:
            return int(m.group(1))

        print(f"DEBUG: WARNING - Could not parse mark '{mark_str}'", file=sys.stderr)
        return -1

    except Exception as e:
        print(f"DEBUG: Warning converting mark_t: {e}", file=sys.stderr)
        return -1


def extract_condition_formula(bdd_condition, automaton):
    try:
        try:
            formula = spot.bdd_to_formula(bdd_condition, automaton.get_dict())
            if formula is not None:
                s = str(formula)
                s = re.sub(r'"([^"]+)"', r'\1', s)
                return s
        except:
            pass
        return str(bdd_condition)
    except Exception:
        return str(bdd_condition)


if __name__ == "__main__":
    try:
        if len(sys.argv) < 2:
            result = {"error": "LTL formula required"}
        else:
            formula = sys.argv[1]
            print(f"DEBUG: Starting conversion for: {formula}", file=sys.stderr)
            result = ltl_to_dpa_json(formula)

        json_output = json.dumps(result, indent=2)
        print(json_output)

    except Exception as e:
        print(f"DEBUG: Fatal error in main: {e}", file=sys.stderr)
        traceback.print_exc(file=sys.stderr)
        error_result = {"error": f"Fatal error: {str(e)}"}
        print(json.dumps(error_result))