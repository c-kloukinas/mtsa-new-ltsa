package MTSSynthesis.controller.game.model;


public interface Rank extends Comparable<Rank> {
	boolean isInfinity();
	void increase();
	void setToInfinity();
	void set(Rank rank);
}