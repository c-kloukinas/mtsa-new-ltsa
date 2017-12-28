package ltsa.custom.utils;

import java.util.Map;
import java.util.function.Supplier;

public class MapUtils {

	public static <S, V> V getExistentOrAddNew(Map<S, V> map, S key, Supplier<V> supplier) {
		V value = map.get(key);
		if (value == null) {
			value = supplier.get();
			map.put(key, value);
		}
		return value;
	}
}
