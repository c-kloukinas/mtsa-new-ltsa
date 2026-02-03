package ltsa.lts;

public class FSPTranslator extends AbstractTranslator {


    @Override
    protected void doTranslate() {
        CompactState composition = base_composite.composition;
        if (composition != null){
            String fsp = composition.toFSP();
            add(fsp);
        }
    }
}
