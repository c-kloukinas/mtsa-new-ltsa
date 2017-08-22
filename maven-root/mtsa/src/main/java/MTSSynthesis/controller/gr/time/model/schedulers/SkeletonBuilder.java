package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.schedulers.GenericChooser;

import java.util.Map;

public interface SkeletonBuilder<S,A,D> {
	GenericChooser<S, A, D> build(Map<S, Integer> skeleton);
}
