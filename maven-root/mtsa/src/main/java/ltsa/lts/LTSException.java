package ltsa.lts;

public class LTSException extends RuntimeException {

    public Object marker;

    public LTSException (String errorMsg) {
	    //TODO: vir esto no sirve mas usar los errores internos del reduction handler
        super (errorMsg);
	    this.marker = null;
    }

    public LTSException (String errorMsg, Object marker) {
	    super (errorMsg);
    	this.marker = marker;
    }

}