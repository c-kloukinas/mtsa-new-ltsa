package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.controller.gr.time.comparator.ResultCounter;

public enum Result {
	EQUALLYGOOD, INCOMPARABLES, BETTER, WORSE, EXCEPTION, EQUALLYGOOD_WARNING(true), BETTER_WARNING(true), WORSE_WARNING(true);
	
	private boolean warning;
	
	Result() {
		this.warning = false;
	}
	
	Result(boolean warning) {
		this.warning = warning;
	}
	
	public boolean isWarning() {
		return warning;
	}

	public static Result getResult(ResultCounter ctr_stats){
		return getResult(ctr_stats,0,1);
	}

	public static Result getResult(ResultCounter ctr_stats, Integer schedulers_used, Integer maxSchedulers){
		Result ctr_res;
		if(!ctr_stats.contains(Result.INCOMPARABLES) && !ctr_stats.contains(Result.WORSE)){
			if(ctr_stats.contains(Result.BETTER)){
				if(schedulers_used>=maxSchedulers)
					ctr_res = Result.BETTER_WARNING;
				else
					ctr_res = Result.BETTER;
			}else{
				if(schedulers_used>=maxSchedulers)
					ctr_res = Result.EQUALLYGOOD_WARNING;
				else
					ctr_res = Result.EQUALLYGOOD;
			}
		}else if(ctr_stats.contains(Result.INCOMPARABLES)||
				(ctr_stats.contains(Result.WORSE) && ctr_stats.contains(Result.BETTER))){
			ctr_res = Result.INCOMPARABLES;
		}else{
			if(schedulers_used>=maxSchedulers)
				ctr_res = Result.WORSE_WARNING;
			else
				ctr_res = Result.WORSE;
		}
		return ctr_res;
	}
	
}
