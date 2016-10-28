package lts;

import java.io.PrintStream;

/** This class implements the <code>AbstractTranslator</code> */
public class AldebaranTranslator extends AbstractTranslator {

	@Override
	public void translate(CompositeState composite, PrintStream output) {
		composite.composition.printAUT(output);
	}
	
	@Override
	protected void doTranslate() {}
	
}
