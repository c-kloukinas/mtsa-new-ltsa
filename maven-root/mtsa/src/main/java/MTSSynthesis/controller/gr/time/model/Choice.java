package MTSSynthesis.controller.gr.time.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang.builder.HashCodeBuilder;

public class Choice <A>{
	private List<A> sortedChoices;
	private Set<A> unsortedChoices;


	public Choice(){
		this.sortedChoices = new ArrayList<>();
		this.unsortedChoices = new HashSet<>();
	}
	
	public Choice(Set<A> unsortedChoices){
        this.sortedChoices = new ArrayList<>();
		this.unsortedChoices = unsortedChoices;
	}
	
	public Choice(List<A> sortedChoices, Set<A> unsortedChoices){
        this.sortedChoices = sortedChoices;
        this.unsortedChoices = unsortedChoices;
	}

    public List<A> getSortedChoices() {
        return sortedChoices;
    }

    public Set<A> getUnsortedChoices() {
        return unsortedChoices;
    }

	public Set<A> getAvailableLabels() {
		Set<A> res =  new HashSet<A>();
        res.addAll(this.sortedChoices);
        res.addAll(this.unsortedChoices);
		return res;
	}
	
	@Override
	public boolean equals(Object obj) {
		if(obj instanceof Choice<?>){
			Choice<?> other = (Choice<?>) obj;
			return this.sortedChoices.equals(other.sortedChoices) && this.unsortedChoices.equals(unsortedChoices);
		}else{
			return false;
		}
	}
	
	@Override
	public int hashCode() {
		return	new HashCodeBuilder()
				.append(this.sortedChoices)
                .append(this.unsortedChoices)
                .toHashCode();
	}
	
	@Override
	public String toString() {
		return  (this.sortedChoices.isEmpty() ? "" : "Sorted choices: " + this.sortedChoices.toString() + ", ") +
				(this.unsortedChoices.isEmpty() ? "": "Unsorted choices: " + this.unsortedChoices.toString());
	}

}
