package ltsa.lts;

public class FSPTranslator extends AbstractTranslator {


    @Override
    protected void doTranslate() {
        CompactState composition = base_composite.composition;
        String fsp = composition.toFSP();
        add(fsp);
    }
}
