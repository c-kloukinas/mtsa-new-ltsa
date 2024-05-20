package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import java.util.*;

public class Utils {


    /** this function returns the set of transtaled actions from label**/
    public static Set<String> translateFromOriginal(String label, Vector<HashMap<String, String>> translator){
        Set<String> translatesToAdd = new HashSet<String>();
        HashSet<String> translatedActions = new HashSet<String>(Collections.singleton(label));
        for(HashMap<String,String> translate : translator){
            translatesToAdd.clear();
            for(String toTranslateActions : translatedActions){
                if(translate.values().contains(toTranslateActions)){ /** this translate has a translation for label */
                    translatesToAdd.addAll(getTranslationsForLabel(toTranslateActions, translate));
                }
            }
            translatedActions.addAll(translatesToAdd);
        }
        if(translatedActions.isEmpty())
            translatedActions.add(label);
        return translatedActions;
    }

    public static Set<String> translateFromOriginalSet(Set<String> labels, Vector<HashMap<String, String>> translator){
        Set<String> translatedSet = new HashSet<String>();
        for(String label : labels){
            translatedSet.addAll(translateFromOriginal(label, translator));
        }
        return translatedSet;
    }
    public static Set<String> translateFromOriginalSet(Vector<String> labels, Vector<HashMap<String, String>> translator) {
        Set<String> translatedSet = new HashSet<String>();
        for(String label : labels){
            translatedSet.addAll(translateFromOriginal(label, translator));
        }
        return translatedSet;
    }

    private static Set<String> getTranslationsForLabel(String label, HashMap<String, String> translate) {
        Set<String> translations = new HashSet<String>();
        for(Map.Entry<String, String> eachTranslation : translate.entrySet()){
            if(eachTranslation.getValue().equals(label)){
                translations.add(eachTranslation.getKey());
            }
        }
        return translations;
    }


}
