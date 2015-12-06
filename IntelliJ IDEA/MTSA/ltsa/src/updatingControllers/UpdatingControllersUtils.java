package updatingControllers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import lts.LTSCompiler;
import lts.Symbol;
import ac.ic.doc.commons.relations.Pair;
import ar.dc.uba.model.condition.Fluent;

public class UpdatingControllersUtils {

	public static ArrayList<Pair<Fluent, Fluent>> compileFluents(ArrayList<Pair<Symbol, Symbol>> updFluentsDef) {
		
		ArrayList<Pair<Fluent, Fluent>> compiledDef = new ArrayList<Pair<Fluent, Fluent>>();
		
		for (Pair<Symbol,Symbol> predicateOldAndNew : updFluentsDef) {
			
			Symbol first = predicateOldAndNew.getFirst();
			Symbol second = predicateOldAndNew.getSecond();
			
			Set<Fluent> firstInvolvedFluents = new HashSet<Fluent>();
			Set<Fluent> secondInvolvedFluents = new HashSet<Fluent>();
			
			LTSCompiler.makeFluents(first, firstInvolvedFluents);
			LTSCompiler.makeFluents(second, secondInvolvedFluents);

			if (firstInvolvedFluents.size() == 1 && secondInvolvedFluents.size() == 1){
				compiledDef.add(new Pair<Fluent,Fluent>(firstInvolvedFluents.iterator().next(), secondInvolvedFluents.iterator().next()));
			} else {
				System.out.println("TWO OR MORE FLUENT IN OLD OR IN NEW IS NOT EXPECTED");
			}
		}
		
		return compiledDef;
	}

	public static ArrayList<String> compileCheckTraces(ArrayList<Symbol> checkTraceDef) {
		
		ArrayList<String> compiledDef = new ArrayList<String>();
		
		for (Symbol symbolAction : checkTraceDef) {
			compiledDef.add(symbolAction.toString());
		}
		
		return compiledDef;
	}

}
