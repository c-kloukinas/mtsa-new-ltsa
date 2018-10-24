/**
 * 
 */
package MTSTools.ac.ic.doc.mtstools.model.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Future;
import java.util.logging.Logger;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.SetUtils;
import org.apache.commons.collections15.Predicate;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.commons.relations.UniversalBinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

/**
 * 
 * 
 * @author fdario
 * 
 */
class FixedPointRelationConstructor implements RelationConstructor {

	private Simulation<?> simulation;
	private Logger logger;

	public FixedPointRelationConstructor(Simulation<?> simulation) {
		this.simulation = simulation;
		this.logger = Logger.getLogger(this.getClass().getCanonicalName());
	}

	public <S1, S2, A> BinaryRelation<S1, S2> getLargestRelation(MTS<S1, A> mts1, MTS<S2, A> mts2,
			BinaryRelation<S1, S2> initialRelation) {
		Simulation<?> sim = this.getSimulation();
		BinaryRelation<S1, S2> result = initialRelation;

		int oldSize, size = result.size();
		do {
			oldSize = size;
			Predicate<Pair<S1, S2>> predicate = new SimulationPredicate<S1, S2, A>(mts1, mts2, result, sim);
			result = this.filter(result, predicate);
			size = result.size();
		} while (oldSize != size);

		this.logger.info("R=" + result.toString());

		return result;
	}

	public <S1, S2, A> BinaryRelation<S1, S2> getLargestRelation(MTS<S1, A> mts1, MTS<S2, A> mts2) {
		return this.getLargestRelation(mts1, mts2,
				new UniversalBinaryRelation<S1, S2>(mts1.getStates(), mts2.getStates()));
	}

	protected Simulation<?> getSimulation() {
		return simulation;
	}

	public <S1, S2, A> boolean isValidRelation(MTS<S1, A> mts1, MTS<S2, A> mts2, BinaryRelation<S1, S2> relation) {
		boolean wasInterrupted = false;
		Simulation<?> sim = this.getSimulation();
		Predicate<Pair<S1, S2>> predicate = new SimulationPredicate<S1, S2, A>(mts1, mts2, relation, sim);
		List<Future<Set<Pair<S1, S2>>>> futures = new ArrayList<Future<Set<Pair<S1, S2>>>>(relation.size());

		CompletionService<Set<Pair<S1, S2>>> service = new ExecutorCompletionService<Set<Pair<S1, S2>>>(
				ExecutorServiceFactory.getExecutorService());

		boolean result = true;
		try {
			
			
			for (Pair<S1, S2> pair : relation) {
				futures.add(service.submit(new PredicateCollable<Pair<S1, S2>>(predicate, Collections.singleton(pair))));
			}
			for (int i = 0; i < futures.size(); i++) {
				Future<Set<Pair<S1, S2>>> future;
				try {
					future = service.take();
				} catch (InterruptedException e) {
					wasInterrupted = true;
					i--;
					continue;
				}
				while (true) {
					try {
						result = future.get() != null;
						break;
					} catch (InterruptedException e) {
						wasInterrupted = true;
					}
				}
				if (!result) {
					break;
				}
			}
		} catch (ExecutionException e) {
			e.printStackTrace();
			result = false; // TODO review
		} finally {
			for (Future<Set<Pair<S1, S2>>> future : futures) {
				future.cancel(true);
			}
		}
		if (wasInterrupted) {
			Thread.currentThread().interrupt();
		}
		return result;
	}

	public <S1, S2> BinaryRelation<S1, S2> filter(BinaryRelation<S1, S2> originalRelation,
			Predicate<Pair<S1, S2>> predicate) {
		BinaryRelation<S1, S2> result = new MapSetBinaryRelation<S1, S2>();
		boolean wasInterrupted = false;

		List<Future<Set<Pair<S1, S2>>>> futures = new ArrayList<Future<Set<Pair<S1, S2>>>>(originalRelation.size());
		CompletionService<Set<Pair<S1, S2>>> service = new ExecutorCompletionService<Set<Pair<S1, S2>>>(
				ExecutorServiceFactory.getExecutorService());

		try {
<<<<<<< HEAD
			int max = 1000;
=======
			int max = originalRelation.size()/20;
			System.out.println("*********************************");
			System.out.println("MAX = " + max);
			System.out.println("*********************************");

>>>>>>> 50043627cc52cf781a5065061570549073ddc5f1
			Set<Pair<S1, S2>> pairs = new HashSet<>();
			PredicateCollable<Pair<S1, S2>> task = null;
			int total = originalRelation.size();
			for (Pair<S1, S2> pair : originalRelation) {
				pairs.add(pair);
				if (pairs.size() == max) {
					task = new PredicateCollable<Pair<S1, S2>>(predicate, pairs);
					futures.add(service.submit(task));
					pairs = new HashSet<>();
				}
			}
			
			if (!pairs.isEmpty()) {
				task = new PredicateCollable<Pair<S1, S2>>(predicate, pairs);
				futures.add(service.submit(task));
		    }
			
			for (int i = 0; i < futures.size(); i++) {
				Future<Set<Pair<S1, S2>>> future;
				try {
					future = service.take();
				} catch (InterruptedException e) {
					wasInterrupted = true;
					i--;
					continue;
				}
				do {
					try {
						Set<Pair<S1, S2>> elems = future.get();
						result.addAll(elems);
						break;
					} catch (InterruptedException e) {
						wasInterrupted = true;
					}
				} while (true);
			}
		} catch (ExecutionException e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		} finally {
			for (Future<Set<Pair<S1, S2>>> future : futures) {
				future.cancel(true);
			}
		}
		if (wasInterrupted) {
			Thread.currentThread().interrupt();
		}
		return result;

	}

	private static class PredicateCollable<E> implements Callable<Set<E>> {
		private Set<E> elems;
		private Predicate<E> predicate;

		PredicateCollable(Predicate<E> predicate, Set<E> elems) {
			this.predicate = predicate;
			this.elems = elems;
		}

		@Override
		public Set<E> call() throws Exception {
			Set<E> result = new HashSet<>();
			for (E elem : elems) {
				if (this.predicate.evaluate(elem)) {
					result.add(elem);
				}
			}
			return result;
		}

	}

}
