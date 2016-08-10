package MTSA2RATSY.adapter;

import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerFactoryConfigurationError;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import com.google.common.collect.Sets;

import MTSA2RATSY.model.ControllableType;
import MTSA2RATSY.model.SymbolicSpecification;
import MTSA2RATSY.model.formula.BinaryNode;
import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.formula.UnaryNode;
import MTSA2RATSY.model.signal.Signal;
import MTSA2RATSY.util.MTSAFormulaAdapter;
import MTSA2RATSY.util.RATSYFormulaConstants;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.model.Assume;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;

public abstract class SymbolicBuilder {
	
	protected MTSAWrapper 			wrapper;
	protected SymbolicSpecification specification;
	
	//controllableType
	protected ControllableType controllableType;
	protected ControllableType nonControllableType;
	
	protected FormulaBuilder formulaBuilder;
	
	public MTSAWrapper getWrapper(){
		return wrapper;
	}
	
	public SymbolicSpecification getSpecification(){
		return specification;
	}
	
	public SymbolicBuilder(MTSAWrapper wrapper){
		this.wrapper		= wrapper;
		this.specification	= new SymbolicSpecification();
		
		initializeOperators();
	}
	
	protected void initializeOperators(){

		//controllable types
		controllableType	= new ControllableType(true);
		nonControllableType	= new ControllableType(false);
		formulaBuilder		= new FormulaBuilder();
	}
	
	protected boolean saveSimplifiedSpecification(String simplifiedOutputFileLocation){
		PrintWriter out;
		
		try {
			out = new PrintWriter(simplifiedOutputFileLocation);
			String description	= getSpecification().getDescription();
			out.print(description);
			out.close();
			return true;
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerFactoryConfigurationError e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return false;
	}	
	
	protected boolean saveSpecification(String outputFileLocation){
		PrintWriter out;
		
		try {
			out = new PrintWriter(outputFileLocation);
			String description	= getSpecification().getXMLDescription();

			out.print(description);
			out.close();
			return true;
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerFactoryConfigurationError e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return false;
	}
	
	public boolean buildSpecification(String outputFileLocation, String simplifiedOutputFileLocation){
		primitiveBuildSpecification(outputFileLocation, simplifiedOutputFileLocation);
		
		boolean result 	= true;
		result 			= result && saveSpecification(outputFileLocation);
		result			= result && saveSimplifiedSpecification(simplifiedOutputFileLocation);
		return result;
	}

	protected abstract void primitiveBuildSpecification(String outputFileLocation, String simplifiedOutputFileLocation);
	
	protected Set<SignalNode> signalNodesUnion(Set<SignalNode> setA, Set<SignalNode> setB){
		Set<SignalNode> returnSet	= new HashSet<SignalNode>();
		
		returnSet.addAll(setA);
		returnSet.addAll(setB);
		
		return returnSet;
	}	
	
	
	protected Set<SignalNode> signalNodesDifference(Set<SignalNode> setA, Set<SignalNode> setB){
		Set<SignalNode> returnSet	= new HashSet<SignalNode>();
		
		for(SignalNode node : setA){
			if(!setB.contains(node))
				returnSet.add(node);
		}
		
		return returnSet;
	}	

}
