package MTSSynthesis.controller.gr.time.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang.builder.HashCodeBuilder;

public class Choice <A>{
	private List<Set<A>> choices;


	public Choice(){
		this.choices = new ArrayList<>();
	}
	
	public Choice(Set<A> choice){
		this();
		this.choices.add(choice);
	}
	
	public Choice(Set<A> choice, Set<A> alternative){
		this(choice);
		this.choices.add(alternative);
	}
	
	public Set<A> getChoice(){
		if (this.choices.isEmpty()){
			return new HashSet<>();
		}
		return this.choices.get(0);
	}
	
	public Set<A> getAlternative(){
		if (!hasAlternative()){
			return new HashSet<>();
		}
		return this.choices.get(this.choices.size()-1);
	}

	public boolean hasAlternative() {
		return this.choices.size()>1;
	}
	

	public Set<A> getAvailableLabels() {
		Set<A> res =  new HashSet<A>();
		for(Set<A> choice : choices){
			res.addAll(choice);
		}
		return res;
	}
	
	@Override
	public boolean equals(Object obj) {
		if(obj instanceof Choice<?>){
			Choice<?> other = (Choice<?>) obj;
			return this.choices.equals(other.choices);
		}else{
			return false;
		}
	}
	
	@Override
	public int hashCode() {
		return	new HashCodeBuilder()
				.append(this.choices)
				.toHashCode();
	}
	
	@Override
	public String toString() {
		return "Choices: " + this.choices.toString();
	}
	
}
