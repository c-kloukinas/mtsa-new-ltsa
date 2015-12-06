package controller.gr.time;

import java.util.HashSet;
import java.util.Set;

public class Choice <A>{
	private Set<A> choice;
	private Set<A> alternative;
	
	public Choice(){
		this.choice = new HashSet<A>();
		this.alternative = new HashSet<A>();
	}
	
	public Choice(Set<A> choice){
		this.choice = choice;
		this.alternative = new HashSet<A>();
	}
	
	public Choice(Set<A> choice, Set<A> alternative){
		this.choice = choice;
		this.alternative = alternative;
	}
	
	public Set<A> getChoice(){
		return this.choice;
	}
	
	public Set<A> getAlternative(){
		return this.alternative;
	}

	public boolean hasAlternative() {
		return !this.alternative.isEmpty();
	}
	
	public boolean hasChoice(){
		return !this.choice.isEmpty();
	}

	public Set<A> getAvailableLabels() {
		Set<A> res =  new HashSet<A>();
		res.addAll(choice);
		res.addAll(alternative);
		return res;
	}
	
	@Override
	public boolean equals(Object obj) {
		Choice<A> other = (Choice<A>) obj;
		return this.getChoice().equals(other.getChoice()) &&
			   this.getAlternative().equals(other.getAlternative()); 
	}
	
	@Override
	public int hashCode() {
		return this.choice.hashCode()+this.alternative.hashCode();
	}
	
	@Override
	public String toString() {
		return "Choice: " + this.choice.toString() + ", Alternative: " + this.alternative.toString();
	}
	
}
