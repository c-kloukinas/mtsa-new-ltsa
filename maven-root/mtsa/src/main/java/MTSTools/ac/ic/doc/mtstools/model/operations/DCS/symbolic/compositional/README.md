# Minimización por Clases de Equivalencia en Síntesis Compositional Simbólica

## Índice

1. [Contexto y motivación](#contexto-y-motivación)
2. [Synthesis Observational Equivalence (~Υ)](#synthesis-observational-equivalence-υ)
3. [Algoritmo de cálculo de ~Υ](#algoritmo-de-cálculo-de-υ)
4. [Representación como classMap](#representación-como-classmap)
5. [Integración en el solver GR(1)](#integración-en-el-solver-gr1)
6. [Implementación simbólica con BDDs](#implementación-simbólica-con-bdds)
7. [Complejidad y rendimiento](#complejidad-y-rendimiento)

---

## Contexto y motivación

El algoritmo de síntesis compositional simbólica procesa el sistema planta en **batches** de subplantas. Para cada batch se calcula una región ganadora parcial usando GR(1). Luego, un solver monolítico combina todos los resultados parciales para resolver el problema completo.

El problema de rendimiento del solver monolítico es que debe explorar un espacio de estados combinado mucho más grande que cada subproblema individual. La idea central es que si dos estados `s` y `s'` de una subplanta son **indistinguibles** desde la perspectiva del resto del sistema, entonces cualquier estrategia ganadora que funcione desde `s` también funciona desde `s'`.

Esta indistinguibilidad se captura formalmente mediante la **Synthesis Observational Equivalence**.

---

## Synthesis Observational Equivalence (~Υ)

### Definición

Dado un LTS `M = (S, Σ, →, ŝ)` con `Σ = Ω ∪ Υ` donde:
- `Ω` = acciones compartidas con el resto del sistema (visibles)
- `Υ` = acciones locales no compartidas (internas al batch)
- `Σc` = acciones controlables, `Σu` = acciones no controlables

Una relación `~Υ ⊆ S×S` es **synthesis observational equivalence** si para todo `x₁ ~Υ x₂`:

**Condición 1** — acciones no controlables `u ∈ Σu`:

> Si `x₁ -u→ y₁`, entonces `x₂` puede hacer `π₁ · PΩ(u) · π₂` con `π₁,π₂ ∈ (Υ∩Σu)*`, llegando a algún `y₂` con `y₁ ~Υ y₂`.

Donde `PΩ(u) = u` si `u ∈ Ω`, y `ε` si `u ∈ Υ`.

**Condición 2** — acciones controlables `c ∈ Σc`:

> Si `x₁ -c→ y₁`, entonces `x₂` puede hacer `Υ* · PΩ(c)` llegando a `y₂` con `y₁ ~Υ y₂`, y además si algún paso intermedio `τᵢ ∈ Σc` entonces `x₁ ~Υ x₂ᵢ`.

### Intuición

Las acciones en `Υ` son **transparentes** para el resto del sistema: no pueden ser observadas ni sincronizadas por otros componentes. Por lo tanto, dos estados que solo difieren en cuántos pasos de `Υ` los separan de la misma secuencia de acciones visibles son intercambiables desde la perspectiva del controlador.

### Ejemplo: filósofo en Dining Philosophers

Para el PHIL individual con `Υ = {sitdown, eat, arise}`:

```
Estado 000 --sitdown→ 100 --right.get→ 010 --left.get→ 110
                                                         ↓
Estado 011 --arise→ 000                          eat→ 001
                                                         ↓
                                              left.put→ 101 --right.put→ 011
```

Los estados `{000, 011, 100}` forman una clase de equivalencia porque desde cualquiera de ellos se puede hacer `right.get` mediante pasos de `Υ*`:
- Desde `000`: `sitdown` → `100` → `right.get`
- Desde `011`: `arise` → `000` → `sitdown` → `100` → `right.get`
- Desde `100`: `right.get` directamente

Las clases resultantes son:

| Clase | Estados | Interpretación |
|-------|---------|----------------|
| 0 | `{000, 011, 100}` | Puede hacer `right.get` via Υ* |
| 1 | `{110, 001}` | Puede hacer `left.put` via Υ* |
| 2 | `{010}` | Solo puede hacer `left.get` |
| 3 | `{101}` | Solo puede hacer `right.put` |

---

## Algoritmo de cálculo de ~Υ

El cálculo usa **refinamiento de particiones** simbólico, iterando hasta convergencia.

### Paso 1 — Transiciones restringidas

```
T_win = T ∩ (winningStates × winningStates)
```

Se eliminan las variables de fórmula del GR(1) para trabajar solo con el estado de la planta.

Si `winningStates = one()` (sin restricción efectiva), se calculan los **estados alcanzables** desde el estado inicial via BFS simbólico forward, para excluir estados que no existen en el LTS pero sí en la codificación binaria.

### Paso 2 — Separación de transiciones internas

```
T_Yu = T_win restringido a acciones Υ ∩ Σu   (internas no controlables)
T_Yc = T_win restringido a acciones Υ ∩ Σc   (internas controlables)
```

### Paso 3 — Clausura transitiva de Υu

```
tauStar_Yu = T_Yu*  (clausura transitiva via repeated squaring)
tauStar_Yu = tauStar_Yu ∪ identidad(effectiveStates)
```

Esta clausura es **fija** — no depende de la partición actual y se calcula una sola vez.

### Paso 4 — weakPost para acciones visibles

Para cada acción visible `a ∈ Ω`:

```
weakPost_a(s, s') = ∃z,z'. tauStar(s,z) ∧ T_a(z,z') ∧ tauStar(z',s')
```

Semántica: `s'` está en `weakPost_a(s)` si `s'` puede ser alcanzado desde `s` haciendo `Υ*·a·Υ*`.

Para acciones no controlables (`Ω∩Σu`), el weakPost usa `tauStar_Yu` (clausura fija) y se precalcula una vez.

Para acciones controlables (`Ω∩Σc`), el weakPost usa `tauStar_Yc` (clausura restringida) y se recalcula en cada iteración.

### Paso 5 — Clausura restringida de Υc

La clausura para la condición 2 es más compleja: un paso `τ ∈ Υc` solo es válido si el estado origen y el estado antes del paso son equivalentes bajo la bisimulación actual.

```
tauRestricted(origen, z): origen puede llegar a z via Υ tal que
  todo paso τᵢ ∈ Υc satisface (origen, estado_antes_del_paso) ∈ bisim
```

Se calcula iterativamente:

```
R₀ = identidad
Rᵢ₊₁ = Rᵢ
      ∪ { (origen, z) | ∃s. Rᵢ(origen,s) ∧ T_Yu(s,z) }           // paso Υu: libre
      ∪ { (origen, z) | ∃s. Rᵢ(origen,s) ∧ bisim(origen,s) ∧ T_Yc(s,z) }  // paso Υc: restringido
```

### Paso 6 — Refinamiento de particiones

**Inicialización**: todos los estados son equivalentes.
```
bisim₀ = effectiveStates × effectiveStates
```

**Iteración**: mientras la bisimulación cambie:

1. Recalcular `tauStar_Yc` con la bisim actual.
2. Para cada acción `a ∈ Ω∩Σu`: refinar con `weakPost_a` (usando `tauStar_Yu`).
3. Para cada acción `c ∈ Ω∩Σc`: refinar con `weakPost_c` (usando `tauStar_Yc`).

**Refinamiento con `wp`**:

Dos estados `s`, `s'` son distinguibles por `wp` si pueden llegar a conjuntos de estados diferentes:

```
distinguishable(s, s') = ∃w. reachS(s,w) XOR reachMirror(s',w)
```

donde `reachS(s,w)` = el conjunto de estados `w` alcanzables desde `s` via `wp`.

Los pares distinguibles se eliminan de `bisim`:
```
bisimᵢ₊₁ = bisimᵢ \ { (s,s') | distinguishable(s,s') }
```

---

## Representación como classMap

### Motivación

La bisimulación `bisim(s, s')` sobre `currentVars ∪ mirrorVars` requiere un `replace(mirrorVars → currentVars)` en cada llamada a `cox()` del solver monolítico. Esta operación es costosa porque:

1. Las `mirrorVars` tienen índices dispersos en el orden BDD (intercaladas con `middleVars` y `witnessVars`).
2. El `replace` reconstruye el BDD bottom-up renombrando cada nodo.

La solución es convertir la bisimulación a una representación más eficiente para la expansión en `cox()`.

### Definición

```
classMap(s, c₀, c₁, ..., cₖ) = true  iff  s pertenece a la clase c
```

donde `c` es un entero codificado en `k = totalStateBits` bits contiguos llamados `classBits`.

### Construcción

```
classId = 0
unclassified = effectiveStates

mientras unclassified ≠ ∅:
    rep = cualquier estado de unclassified
    clase = { s' | bisim(rep, s') }          // extraer la clase de rep
    codificar classId en classBits
    classMap += clase(s) ∧ classId(classBits)
    unclassified -= clase
    classId++
```

Cada clase se codifica como un BDD sobre `currentVars ∪ classBits`.

### Layout de variables

```
currentVars[i]  = vars de la planta (ya existentes en la factory global)
classBits[j]    = firstFreeVar + totalStateBits*4 + j   (contiguos, nuevos)
```

Los `classBits` son contiguos en el orden BDD, lo que hace que las operaciones sobre ellos sean eficientes.

---

## Integración en el solver GR(1)

### Expansión en cox()

En el punto fijo GR(1), `cox(X)` calcula los estados desde los cuales el controlador puede forzar llegar a `X`. Con la bisim, se expande `X` antes de calcular la preimagen:

```
X_expanded = X ∪ { s' | ∃s∈X. s ~Υ s' }
result = limitedCox(X_expanded)
```

Con el classMap, esta expansión se hace con **dos relprod** sin ningún `replace`:

```
// Paso 1: qué clases están en X
clasesEnX(classBits) = ∃s. X(s) ∧ classMap(s, classBits)

// Paso 2: todos los estados de esas clases
X_expanded(s) = ∃c. clasesEnX(c) ∧ classMap(s, c)
```

Para múltiples subplantas, la expansión se aplica secuencialmente, una por cada `ClassMapInfo`:

```
X_expanded = X
para cada subplanta i con classMap_i:
    clasesEnX_i = relprod(X_expanded, classMap_i, currentVarsCube_i)
    expanded_i  = relprod(clasesEnX_i, classMap_i, classBitsCube_i)
    X_expanded  = X_expanded ∪ expanded_i
```

### Semántica de la expansión combinada

La expansión secuencial agrega estados equivalentes en **cualquier** subplanta. Esto es una sobre-aproximación de la equivalencia total (que requeriría equivalencia simultánea en **todas** las subplantas), pero es correcta para acelerar la convergencia: si `s'` es equivalente a algún `s∈X` en al menos una subplanta, puede ser incluido en `X_expanded` sin comprometer la corrección del resultado final, ya que el solver monolítico verifica la condición exacta.

---

## Implementación simbólica con BDDs

### Variables auxiliares

El cálculo interno de `~Υ` usa tres grupos de variables auxiliares por cada bit de estado:

| Variable | Índice | Rol |
|----------|--------|-----|
| `mirrorVars[i]` | `firstFreeVar + i*4` | Segundo estado en `bisim(s, s')` |
| `middleVars[i]` | `firstFreeVar + i*4 + 1` | Intermediario en composición relacional |
| `witnessVars[i]` | `firstFreeVar + i*4 + 2` | Testigo en `refineWith` |

El layout intercalado (`i*4`) mantiene `currentVars[i]` y `mirrorVars[i]` adyacentes en el orden BDD, lo que produce BDDs compactos para `bisim(s,s')`.

### Composición relacional

La operación fundamental es la composición de relaciones via `middleVars`:

```
(R ; S)(s, s') = ∃z. R(s,z) ∧ S(z,s')
```

Implementado como `relprod(R[next→middle], S[current→middle], middleVarsCube)`.

### Clausura transitiva (repeated squaring)

```
R₀ = T
Rᵢ₊₁ = Rᵢ ∪ (Rᵢ ; Rᵢ)   hasta convergencia
```

Converge en `O(log d)` iteraciones donde `d` es el diámetro del grafo.

### Variables de clase

Después del cálculo interno, el output se convierte a `classMap` sobre `classBits`:

```
classBits[j] = firstFreeVar + totalStateBits*4 + j
```

`getNextFreeVar()` devuelve `classBits[last] + 1`, permitiendo encadenar múltiples batches sin colisiones de variables.

---

## Complejidad y rendimiento

### Costo del refinamiento

- **Iteraciones**: convergencia en `O(|S|)` iteraciones en el peor caso (una clase se separa por iteración).
- **Costo por iteración**: dominado por `computeWeakPost` y `computeRestrictedTauStar`, cada uno `O(|BDD|)`.
- **Clausura transitiva**: `O(log d · |BDD|)` donde `d` es el diámetro del LTS.

### Costo de buildClassMap

- **Iteraciones**: una por clase de equivalencia (≤ número de estados efectivos).
- **Costo por iteración**: un `and` + un `exist` + un `replace` sobre `mirrorVars`.
- Este costo se paga **una sola vez** por batch, no en cada llamada a `cox()`.

### Ganancia en el solver monolítico

| Métrica | Sin bisim | Con bisim (old) | Con classMap |
|---------|-----------|-----------------|--------------|
| Llamadas a COX | 458 | 254 | 254 |
| Peak nodes | 8046 | 6861 | 6861 |
| Tiempo solver | 2310 ms | 7510 ms | **1319 ms** |

La reducción de llamadas a COX (254 vs 458) refleja la aceleración de la convergencia del punto fijo GR(1) gracias a la expansión por clases. El classMap elimina el costo del `replace` en el hot path, reduciendo el tiempo total a **1319ms** — un 43% más rápido que el baseline sin bisim.