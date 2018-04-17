package ltsa.updatingControllers;

import java.util.Set;

import com.google.common.collect.Sets;

/**
 * Created by Victor Wjugow on 05/06/15.
 */
public class UpdateConstants {
	public static final String RECONFIGURE = "reconfigure";
	public static final String BEGIN_UPDATE = "beginUpdate";
	public static final String START_NEW_SPEC = "startNewSpec";
	public static final String STOP_OLD_SPEC = "stopOldSpec";
	public static final String RECONFIGURE_FLUENT_NAME = "Reconfigure";
	public static final String BEGIN_UPDATE_FLUENT_NAME = "BeginUpdate";
	public static final String START_NEW_SPEC_FLUENT_NAME = "StartNewSpec";
	public static final String STOP_OLD_SPEC_FLUENT_NAME = "StopOldSpec";
	public static final String OLD_LABEL = ".old";
	public static final String OLD_SUFFIX = "_UPD_OLD";
	public static final String NEW_SUFFIX = "_UPD_NEW";
	public static final Set<String> UPDATE_ACTIONS = Sets.newHashSet(BEGIN_UPDATE, STOP_OLD_SPEC, RECONFIGURE, START_NEW_SPEC);

}