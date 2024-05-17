package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import java.util.*;

public class Utils {


    /** this function returns the set of transtaled actions from label**/
    public static Set<String> translateFromOriginal(String label, Vector<HashMap<String, String>> translator){

        HashSet<String> translatedActions = new HashSet<String>(Collections.singleton(label));
        for(HashMap<String,String> translate : translator){

            Set<String> translationsForLabel = new HashSet<>();
            for(String toTranslateActions : translatedActions){
                if(translate.values().contains(toTranslateActions)){ /** this translate has a translation for label */
                    translationsForLabel = getTranslationsForLabel(label, translate);
                }
            }
            translatedActions.clear();
            translatedActions.addAll(translationsForLabel);
        }
        if(translatedActions.isEmpty())
            translatedActions.add(label);
        return translatedActions;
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
