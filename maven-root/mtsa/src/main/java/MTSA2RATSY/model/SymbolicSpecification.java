package MTSA2RATSY.model;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.signal.Signal;

public class SymbolicSpecification implements IRATSYSpecification {

	protected List<Signal> environmentSignals;
	protected List<Signal> systemSignals;
	
	protected List<Formula> environmentInitialFormulas;
	protected List<Formula> systemInitialFormulas;	
	
	protected List<Formula> environmentSafetyFormulas;
	protected List<Formula> systemSafetyFormulas;
	
	protected List<Formula> environmentLivenessFormulas;
	protected List<Formula> systemLivenessFormulas;	
	
	protected <A> List<A> copyList(List<A> originalSet){
		List<A> newList	= new LinkedList<A>();
		
		for(A a : originalSet){
			newList.add(a);
		}
		
		return newList;
	}
	
	protected <A> boolean listRemove(List<A> originalList, A element){
		if(!originalList.contains(element))
			return false;
		originalList.remove(element);
		return true;
	}
	
	protected <A> boolean listAdd(List<A> originalList, A element){
		if(originalList.contains(element))
			return false;
		originalList.add(element);
		return true;
	}	
	
	public List<Signal> getEnvironmentSignalsCopy(){ return copyList(environmentSignals);}
	public boolean containsEnvironmentSignal(Signal signal){ if(signal.getType().isControllable())return false; return environmentSignals.contains(signal);}
	public boolean addEnvironmentSignal(Signal signal){ if(signal.getType().isControllable())return false; return listAdd(environmentSignals, signal);}
	public boolean removeEnvironmentSignal(Signal signal){ if(signal.getType().isControllable())return false; return listRemove(environmentSignals, signal);}

	public List<Formula> getEnvironmentInitialFormulasCopy(){ return copyList(environmentInitialFormulas);}
	public boolean containsEnvironmentInitialFormula(Formula formula){ if(formula.getType().isControllable())return false; return environmentInitialFormulas.contains(formula);}
	public boolean addEnvironmentInitialFormula(Formula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentInitialFormulas, formula);}
	public boolean removeEnvironmentInitialFormula(Formula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentInitialFormulas, formula);}

	public List<Formula> getEnvironmentSafetyFormulasCopy(){ return copyList(environmentSafetyFormulas);}
	public boolean containsEnvironmentSafetyFormula(Formula formula){ if(formula.getType().isControllable())return false; return environmentSafetyFormulas.contains(formula);}
	public boolean addEnvironmentSafetyFormula(Formula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentSafetyFormulas, formula);}
	public boolean removeEnvironmentSafetyFormula(Formula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentSafetyFormulas, formula);}

	public List<Formula> getEnvironmentLivenessFormulasCopy(){ return copyList(environmentLivenessFormulas);}
	public boolean containsEnvironmentLivenessFormula(Formula formula){ if(formula.getType().isControllable())return false; return environmentLivenessFormulas.contains(formula);}
	public boolean addEnvironmentLivenessFormula(Formula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentLivenessFormulas, formula);}
	public boolean removeEnvironmentLivenessFormula(Formula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentLivenessFormulas, formula);}

	public List<Signal> getSystemSignalsCopy(){ return copyList(systemSignals);}
	public boolean containsSystemSignal(Signal signal){ if(!signal.getType().isControllable())return false; return systemSignals.contains(signal);}
	public boolean addSystemSignal(Signal signal){ if(!signal.getType().isControllable())return false; return listAdd(systemSignals, signal);}
	public boolean removeSystemSignal(Signal signal){ if(!signal.getType().isControllable())return false; return listRemove(systemSignals, signal);}

	public List<Formula> getSystemInitialFormulasCopy(){ return copyList(systemInitialFormulas);}
	public boolean containsSystemInitialFormula(Formula formula){ if(!formula.getType().isControllable())return false; return systemInitialFormulas.contains(formula);}
	public boolean addSystemInitialFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemInitialFormulas, formula);}
	public boolean removeSystemInitialFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemInitialFormulas, formula);}

	public List<Formula> getSystemSafetyFormulasCopy(){ return copyList(systemSafetyFormulas);}
	public boolean containsSystemSafetyFormula(Formula formula){ if(!formula.getType().isControllable())return false; return systemSafetyFormulas.contains(formula);}
	public boolean addSystemSafetyFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemSafetyFormulas, formula);}
	public boolean removeSystemSafetyFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemSafetyFormulas, formula);}

	public List<Formula> getSystemLivenessFormulasCopy(){ return copyList(systemLivenessFormulas);}
	public boolean containsSystemLivenessFormula(Formula formula){ if(!formula.getType().isControllable())return false; return systemLivenessFormulas.contains(formula);}
	public boolean addSystemLivenessFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemLivenessFormulas, formula);}
	public boolean removeSystemLivenessFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemLivenessFormulas, formula);}

	public SymbolicSpecification() {
		environmentSignals		= new LinkedList<Signal>();
		systemSignals			= new LinkedList<Signal>();
		
		environmentInitialFormulas	= new LinkedList<Formula>();
		systemInitialFormulas		= new LinkedList<Formula>();
		environmentSafetyFormulas	= new LinkedList<Formula>();
		systemSafetyFormulas		= new LinkedList<Formula>();
		environmentLivenessFormulas	= new LinkedList<Formula>();
		systemLivenessFormulas		= new LinkedList<Formula>();
	}
	
	@Override
	public String getDescription() {
		String content	= "[signals]\n";
		
		for(Signal signal : environmentSignals){
			content += signal.getDescription() + "\n";
		}

		for(Signal signal : systemSignals){
			content += signal.getDescription() + "\n";
		}		
		
		content +="[requirements]\n";
		content +="[initial]\n";
		for(Formula formula : environmentInitialFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemInitialFormulas){
			content += formula.getDescription() + "\n";
		}
		content +="[safety]\n";			
		for(Formula formula : environmentSafetyFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemSafetyFormulas){
			content += formula.getDescription() + "\n";
		}
		content +="[liveness]\n";		
		for(Formula formula : environmentLivenessFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemLivenessFormulas){
			content += formula.getDescription() + "\n";
		}
		return content;
	}

	@Override
	public String getXMLDescription() {
		String content	= "<project>\n\t<signals>\n";
		
		for(Signal signal : environmentSignals){
			content += signal.getXMLDescription();
		}

		for(Signal signal : systemSignals){
			content += signal.getXMLDescription();
		}		
		
		content +="\t</signals>\n\t<requirements>\n";
		
		for(Formula formula : environmentInitialFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemInitialFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : environmentSafetyFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemSafetyFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : environmentLivenessFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemLivenessFormulas){
			content += formula.getXMLDescription();
		}
		
		content += "\t</requirements>\n";
		
		content += "<property_assurance><possibilities/><assertions/></property_assurance><property_simulation/>"
				+ "<categories><category><name>New</name><editable>no</editable><notes>This is the category of those "
				+ "traces that have been just created</notes></category><category><name>Default</name>"
				+ "<editable>no</editable><notes>This is the default category for traces</notes></category><category>"
				+ "<name>Out of Date</name><editable>no</editable><notes>Contains the traces whose dependencies might "
				+ "be no longer consistent</notes></category><category><name>Trash</name><editable>no</editable><notes>"
				+ "Contains the traces that have been deleted</notes></category></categories><automata/>"
				+ "<active_view>ga</active_view><notes></notes></project>";
		
		return content;
	}

}

