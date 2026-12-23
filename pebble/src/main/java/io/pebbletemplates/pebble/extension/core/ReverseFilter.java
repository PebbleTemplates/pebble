package io.pebbletemplates.pebble.extension.core;

import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.extension.Filter;
import io.pebbletemplates.pebble.template.EvaluationContext;
import io.pebbletemplates.pebble.template.PebbleTemplate;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Revert the order of an input list or array
 *
 * @author Andrea La Scola
 */
public class ReverseFilter implements Filter {

  @Override
  public List<String> getArgumentNames() {
    return null;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  @Override
  public Object apply(Object input, Map<String, Object> args, PebbleTemplate self,
                      EvaluationContext context, int lineNumber) {
    if (input == null) {
      return null;
    }
    List collection;
    if (input instanceof List) {
      collection = new ArrayList<>((List) input);
    } else if (input.getClass().isArray()) {
      int length = Array.getLength(input);
      collection = new ArrayList<>(length);
      for (int i = 0; i < length; i++) {
        collection.add(Array.get(input, i));
      }
    } else {
      throw new PebbleException(null, "Unsupported input type for reverse filter", lineNumber,
          self.getName());
    }
    Collections.reverse(collection);
    return collection;
  }
}
