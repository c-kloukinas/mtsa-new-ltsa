package MTSTools.ac.ic.doc.mtstools.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class DoubleDictionary<S,D,V> {
	
	Map<S, HashMap<D, V>> values;
	public DoubleDictionary() {
		values = new HashMap<S,HashMap<D,V>>();
	}
	private final HashSet<D> empty = new HashSet<>();

	public boolean contains(S s, D d){
		return values.containsKey(s)
				&& values.get(s).containsKey(d);
	}

	public void put(S s, D d, V v){
		HashMap<D,V> dict;
		if(values.containsKey(s)){
			dict = values.get(s);
		}else{
			dict = new HashMap<D,V>();
			values.put(s, dict);
		}
		dict.put(d, v);
	}

	public V get(S s, D d){
		if(!contains(s, d)){
			return null;
		}
		return values.get(s).get(d);
	}

	public boolean isDefined(S s, D d){
		return this.get(s,d) != null;
	}


	public final Set<D> getRelatedElements(S s){
		if(this.values.get(s) != null)
			return this.values.get(s).keySet();
		else
			return empty;
	}

	@Override
	public int hashCode() {
		return values.hashCode();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;

		DoubleDictionary<?, ?, ?> that = (DoubleDictionary<?, ?, ?>) o;

		return values.equals(that.values);
	}

	@Override
	public String toString() {
		StringBuffer sb = new StringBuffer();
		for(S s: values.keySet()){
			sb.append(s);
			sb.append(":\n");
			for(D d : values.get(s).keySet()){
				sb.append("    " + d);
				sb.append(": "+ values.get(s).get(d) + "\n");
			}
		}
		return sb.toString();
	}
}
