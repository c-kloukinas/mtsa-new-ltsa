package ltsa.lts;

/**
 * -- evaluate lowerident labels
 */
public class ActionName extends ActionLabels {

	protected String name;

	public ActionName(String name) {
		this.name = name;
	}

	public ActionName(Symbol Symbol) {
		this.name = Symbol.getName();
	}

	protected String computeName() {
		return name;
	}

	protected boolean consumed;

	protected void initialise() {
		consumed = false;
	}

	protected void next() {
		consumed = true;
	}

	public boolean hasMoreNames() {
		return !consumed;
	}

	protected ActionLabels make() {
		return new ActionName(name);
	}

}
