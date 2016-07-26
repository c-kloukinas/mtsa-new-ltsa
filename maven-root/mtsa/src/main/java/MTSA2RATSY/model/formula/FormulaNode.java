package MTSA2RATSY.model.formula;

import MTSA2RATSY.model.IRATSYSpecification;

public abstract class FormulaNode implements IRATSYSpecification {
	@Override
	public String toString() {
		// TODO Auto-generated method stub
		return getDescription();
	}

}
