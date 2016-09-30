package MTSA2RATSY.adapter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

public class ConflictParser {
	protected String conflictContents;
	
	protected Map<String,Map<Long, Map<String, Long>>> edges;
	protected Map<String, LTS<Long, String>> inducedAutomata;
	protected List<Map<String, LTS<Long, String>>> conflicts;
	
	public List<Map<String, LTS<Long, String>>> getConflicts(){ return conflicts; }
	
	public ConflictParser(String conflictContents){
		this.conflictContents		= conflictContents;
		
		edges						= new HashMap<String, Map<Long, Map<String,Long>>>();
		
		conflicts					= new LinkedList<Map<String, LTS<Long, String>>>();
		
		BufferedReader bufReader 	= new BufferedReader(new StringReader(conflictContents));
		
		String currentConflict		= null;
		try {
			while( (currentConflict = bufReader.readLine()) != null )
			{
				conflicts.add(parseConflictContents(currentConflict));
			}
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	
	/**
	 * Transitions are marked in the Marduk specification with the prefix:
	 * *[n, s, a ,t]
	 * where n is the name of the automaton
	 * s is the source state
	 * a is the action
	 * t is the destination state
	 */
	protected Map<String, LTS<Long, String>> parseConflictContents(String currentConflict){

		inducedAutomata				= new HashMap<String, LTS<Long, String>>();		
		
		Pattern transitionPattern	= Pattern.compile("\\*\\[([^\\]]*)\\]");
		Matcher matcher				= transitionPattern.matcher(currentConflict);

		String currentTransition;
		String[] values;
		String automatonName;
		Long fromState;
		String action;
		Long toState;
		
		Map<Long, Map<String, Long>> automatonEdges;
		
		while(matcher.find()){
		    currentTransition	= matcher.group(1);
		    values				= currentTransition.split(",");
		    
		    if(values.length != 4)
		    	continue;
		    automatonName	= values[0].trim();
		    fromState		= Long.valueOf(values[1].trim());
		    action			= values[2].trim();
		    toState			= Long.valueOf(values[3].trim());
		    
		    if(!edges.containsKey(automatonName)){
		    	edges.put(automatonName, new HashMap<Long,Map<String, Long>>());
		    }
		    
		    automatonEdges	= edges.get(automatonName);
		    
		    if(!automatonEdges.containsKey(fromState)){
		    	automatonEdges.put(fromState, new HashMap<String, Long>());
		    }
		    	
		    automatonEdges.get(fromState).put(action,  toState);
		}		
		
		for(String key : edges.keySet()){
			automatonEdges	= edges.get(key);
			
			LTS<Long, String> lts	= new LTSImpl<Long, String>(0L);
			
			for(Long from: automatonEdges.keySet()){
				lts.addState(from);
				for(String act: automatonEdges.get(from).keySet()){
					lts.addAction(act);
					Long to		= automatonEdges.get(from).get(act);
					lts.addState(to);
					lts.addTransition(from,  act, to);
				}
			}
			inducedAutomata.put(key, lts);
		}
		
		return inducedAutomata;
	}
	
	public Set<String> getInducedAutomataFSPs(){
		Set<String> returnSet	= new HashSet<String>();
		for(Map<String, LTS<Long, String>> currentAutomata : conflicts){
			String result = "//automatically generated report\n//the following automata represent a\n//conlifct within your specification\n\n";
			
			for(String key : currentAutomata.keySet()){
				result += "// - " + key + " - \n";
				result += currentAutomata.get(key).toString();
			}
			returnSet.add(result);
		}
		return returnSet;
	}
}
