package MTSSynthesis.controller.gr.time.comparator;

import com.microsoft.z3.BoolExpr;
import com.microsoft.z3.RealExpr;
import org.apache.commons.lang.Validate;

/**
 * Created by ezecastellano on 8/4/17.
 */
public class Gamma {

    private BoolExpr expression;
    private RealExpr parameter;
    private RealExpr clock;

    public Gamma(BoolExpr expression, RealExpr clock, RealExpr parameter){
        Validate.notNull(expression);
        Validate.notNull(parameter);
        Validate.notNull(clock);
        this.clock = clock;
        this.expression = expression;
        this.parameter = parameter;
    }

    public BoolExpr getExpression() {
        return expression;
    }

    public RealExpr getParameter() {
        return parameter;
    }

    public RealExpr getClock() {
        return clock;
    }
}


