package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * Created by ezecastellano on 23/06/16.
 */
public class ActivityRelations {

    List<LogicExpression> expressions;
    Map<String,Fluent> assertionActivities;

    public ActivityRelations(){
        expressions = new LinkedList<LogicExpression>();
        assertionActivities = new HashMap<String,Fluent>();
    }

    public ActivityRelations(List<LogicExpression> expressions, Map<String,Fluent> assertionActivities){
        this.expressions = expressions;
        this.assertionActivities =assertionActivities;
    }

    public List<LogicExpression> getExpressions() {
        return expressions;
    }

    public String getAssociatedFluentName(String symbol){
        if(assertionActivities.containsKey(symbol)){
            return assertionActivities.get(symbol).getName();
        }else {
            return symbol;
        }
    }

    public int size(){
        return expressions.size();
    }

}
