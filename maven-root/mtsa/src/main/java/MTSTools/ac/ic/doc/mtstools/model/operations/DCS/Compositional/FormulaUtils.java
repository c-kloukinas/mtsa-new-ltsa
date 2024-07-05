package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.*;

import java.util.HashSet;

public class FormulaUtils {


    public static Formula copyFormula(Formula formulaToCopy) {

        if(isAndFormula(formulaToCopy)){
            Formula leftFormula = ((AndFormula) formulaToCopy).getLeftFormula();
            Formula rightFormula = ((AndFormula) formulaToCopy).getRightFormula();
            Formula result = new AndFormula(copyFormula(leftFormula), copyFormula(rightFormula));
            return result;
        } else if (isOrFormula(formulaToCopy)) {
            Formula leftFormula = ((OrFormula) formulaToCopy).getLeftFormula();
            Formula rightFormula = ((OrFormula) formulaToCopy).getRightFormula();
            Formula result = new OrFormula(copyFormula(leftFormula), copyFormula(rightFormula));
            return result;

        } else if (isNotFormula(formulaToCopy)) {
            Formula result = new NotFormula(copyFormula(formulaToCopy));
            return result;
        } else if(isFluentPropositionalVariable(formulaToCopy)){
            Formula result = new FluentPropositionalVariable(
                    new FluentImpl(((FluentPropositionalVariable) formulaToCopy).getName(),
                            new HashSet<>( ((FluentPropositionalVariable) formulaToCopy).getFluent().getInitiatingActions()),
                            new HashSet<>( ((FluentPropositionalVariable) formulaToCopy).getFluent().getTerminatingActions()),
                            false)
            );
        }
        return formulaToCopy;
    }

    private static boolean isFluentPropositionalVariable(Formula formulaToCopy) {
        return formulaToCopy.getClass().getSimpleName().equals("FluentPropositionalVariable");
    }

    private static boolean isNotFormula(Formula formulaToCopy) {
        return formulaToCopy.getClass().getSimpleName().equals("NotFormula");
    }

    private static boolean isOrFormula(Formula formulaToCopy) {
        return formulaToCopy.getClass().getSimpleName().equals("OrFormula");
    }

    private static boolean isAndFormula(Formula formulaToCopy) {
        return formulaToCopy.getClass().getSimpleName().equals("AndFormula");
    }
}
