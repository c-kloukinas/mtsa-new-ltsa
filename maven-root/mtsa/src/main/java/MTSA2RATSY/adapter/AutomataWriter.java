package MTSA2RATSY.adapter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Set;

import javax.xml.transform.TransformerFactoryConfigurationError;


public class AutomataWriter {
	protected String inputFileLocation;
	protected ConflictParser parser;
	
	public AutomataWriter(String inputFileLocation){
		this.inputFileLocation	= inputFileLocation;
		
		parser					= new ConflictParser(readConflictContents());
		

	}
	
	public void writeAutomata(String outputFileLocation){
		saveSpecification(outputFileLocation, parser.getInducedAutomataFSPs());
	}
	
	protected String readConflictContents(){
		try {
			  byte[] encoded = Files.readAllBytes(Paths.get(inputFileLocation));
			  return new String(encoded);

		} catch (Exception e) {
			e.printStackTrace();
		}
		return "";
	}
	
	protected void saveSpecification(String outputFileLocation, Set<String> contentSet){
		PrintWriter out;
		
		int i = 0;
		
		for(String content : contentSet){
			try {
				out = new PrintWriter(outputFileLocation + (i == 0 ? "" : String.valueOf(i)));
				i++;
				out.print(content);
				out.close();
			} catch (FileNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (TransformerFactoryConfigurationError e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
	}	
}
