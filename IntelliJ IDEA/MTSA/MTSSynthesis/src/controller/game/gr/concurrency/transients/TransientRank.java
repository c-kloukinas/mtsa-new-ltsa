package controller.game.gr.concurrency.transients;

import org.apache.commons.lang.Validate;

import controller.game.gr.GRRank;
import controller.game.model.Rank;

public class TransientRank implements Rank{
	
	private double value;
	private TransientContext context;
	
	public TransientRank(double d, TransientContext context) {
		this.value = d;
		this.context = context;
	}

	@Override
	public int compareTo(Rank other) {
		if (this.equals(other)) {
			return 0;
		}
		boolean instance = other instanceof TransientRank;
		Validate.isTrue(instance, "Ranks are not comparable. ["+ this + ", " + other + "]");
		TransientRank cOther = (TransientRank) other; 
			if (this.value < cOther.getValue()) {
				return -1;
			} else if (this.value > cOther.getValue()) {
				return 1;
			}  else  { 
				return 0;
			} 
	}
	
	
	@Override
	public boolean equals(Object anObject) {
		if(this == anObject) {
			return true;
		}
		if(anObject instanceof GRRank) {
			TransientRank cRank = (TransientRank) anObject;
			return this.value==cRank.getValue();
		} else {
			return false;
		}
	}

	public double getValue() {
		return this.value;
	}

	@Override
	public boolean isInfinity() {
		return value==(this.context.getMax());
	}

	@Override
	public void increase() {
		this.value = this.value +1;
	}

	@Override
	public void setToInfinity() {
		this.value = this.context.getMax();
	}

	@Override
	public void set(Rank rank) {
		boolean instance = rank instanceof TransientRank;
		Validate.isTrue(instance, "Ranks are not comparable. ["+ this + ", " + rank + "]");
		TransientRank cRank = (TransientRank) rank; 
		this.set(cRank.getValue());
	}


	private void set(double value) {
		this.value = value;
	}
	
	@Override
	public String toString() {
		return "[value:" + this.value + "]";
	}

}
