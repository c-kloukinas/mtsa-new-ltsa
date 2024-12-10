package parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import tau.smlab.syntech.gameinput.model.TypeDef;
import tau.smlab.syntech.gameinput.model.Variable;

public class MyVar {
	private String name;
	private List<String> actions; 
	private TypeDef type;
	private List<String> fluentNames;
	private List<Integer> dimensions;
	
	public MyVar(String name, List<String> actions, TypeDef type) {
		this.name = name.substring(0, 1).toUpperCase() + name.substring(1);
		
		this.type = type;
		this.dimensions = type.getDimensions();
		
		// TODO: cambiar la línea 24 para que genere todas las n-acciones necesarias usando this.dimensions
		this.actions =actions;
		
		// TODO: ver porqué usaban el if boolean.
		if(type.isBoolean()){
			this.fluentNames = new ArrayList<String>();
			this.fluentNames.add(name.toUpperCase());
		}else {
			this.fluentNames = actions.stream().map(s -> s.toUpperCase()).collect(Collectors.toList());
		}
	}
	
	public MyVar(Variable var) {
		this(var.getName(), var.getActions(), var.getType());
	}
	
	public String printActions() {
		return actions.stream().collect(Collectors.joining(", "));
	}	
	
	public String getName() {
		return this.name;
	}
	
	public List<String> getActions() {
		return this.actions;
	}
	
	public TypeDef getType() {
		return this.type;
	}
	
	public List<String> getFluents() {
		return this.fluentNames;
	}
	
	public List<Integer> getDimensions() {
		return dimensions;
	}
}
