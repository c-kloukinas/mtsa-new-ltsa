package controller.game.gr.concurrency;

import org.apache.commons.lang.Validate;

import controller.game.gr.GRRank;
import controller.game.model.Rank;

public class ConcurrencyRank implements Rank{
	
	private double value;
	private ConcurrencyContext context;
	
	public ConcurrencyRank(double d, ConcurrencyContext context) {
		this.value = d;
		this.context = context;
	}

	@Override
	public int compareTo(Rank other) {
		if (this.equals(other)) {
			return 0;
		}
		boolean instance = other instanceof ConcurrencyRank;
		Validate.isTrue(instance, "Ranks are not comparable. ["+ this + ", " + other + "]");
		ConcurrencyRank cOther = (ConcurrencyRank) other; 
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
			ConcurrencyRank cRank = (ConcurrencyRank) anObject;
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
		// TODO Auto-generated method stub
		System.out.println("Increase increase!!!");
	}

	@Override
	public void setToInfinity() {
		// TODO Auto-generated method stub
	}

	@Override
	public void set(Rank rank) {
		boolean instance = rank instanceof ConcurrencyRank;
		Validate.isTrue(instance, "Ranks are not comparable. ["+ this + ", " + rank + "]");
		ConcurrencyRank cRank = (ConcurrencyRank) rank; 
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
