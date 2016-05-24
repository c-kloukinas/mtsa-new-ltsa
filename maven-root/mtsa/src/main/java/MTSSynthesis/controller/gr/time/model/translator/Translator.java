package MTSSynthesis.controller.gr.time.model.translator;

public interface Translator<S, D> {
	S translate(D d);
}
