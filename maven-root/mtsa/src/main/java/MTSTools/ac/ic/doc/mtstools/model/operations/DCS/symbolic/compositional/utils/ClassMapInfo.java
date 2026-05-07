package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;
// ClassMapInfo.java
import net.sf.javabdd.BDD;

public class ClassMapInfo {
    public final BDD   classMap;
    public final int[] currentVars;
    public final int[] classBits;
    public final BDD   currentVarsCube;
    public final BDD   classBitsCube;
    public final BDD   effectiveStates;

    public ClassMapInfo(BDD classMap, int[] currentVars, int[] classBits,
                        BDD currentVarsCube, BDD classBitsCube, BDD effectiveStates) {
        this.classMap        = classMap;
        this.currentVars     = currentVars;
        this.classBits       = classBits;
        this.currentVarsCube = currentVarsCube;
        this.classBitsCube   = classBitsCube;
        this.effectiveStates = effectiveStates;
    }

    public void free() {
        classMap.free();
        currentVarsCube.free();
        classBitsCube.free();
        effectiveStates.free();
    }
}