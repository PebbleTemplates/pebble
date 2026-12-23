package io.pebbletemplates.pebble.extension.core;

import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.extension.Filter;
import io.pebbletemplates.pebble.template.EvaluationContext;
import io.pebbletemplates.pebble.template.PebbleTemplate;
import io.pebbletemplates.pebble.utils.StringLengthComparator;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

/**
 * This class implements the 'replace' filter.
 *
 * @author Thomas Hunziker
 */
public class ReplaceFilter implements Filter {

  public static final String FILTER_NAME = "replace";

  private static final String ARGUMENT_NAME = "replace_pairs";

  private final static List<String> ARGS = Collections.singletonList(ARGUMENT_NAME);

  @Override
  public List<String> getArgumentNames() {
    return ARGS;
  }

  @Override
  public Object apply(Object input, Map<String, Object> args, PebbleTemplate self,
                      EvaluationContext context, int lineNumber) throws PebbleException {
    if (input == null) {
      return null;
    }
    if (args.get(ARGUMENT_NAME) == null) {
      throw new PebbleException(null,
          MessageFormat.format("The argument ''{0}'' is required.", ARGUMENT_NAME), lineNumber,
          self.getName());
    }
    Map<String, String> replacements = new HashMap<>();
    for (Entry<?, ?> entry : ((Map<?, ?>) args.get(ARGUMENT_NAME)).entrySet()) {
      String placeholder = entry.getKey().toString();
      String replacement = entry.getValue().toString();
      if (!placeholder.isEmpty()) {
        replacements.put(placeholder, replacement);
      }
    }
    return replace(input.toString(), replacements);
  }

  /**
   * Replaces all placeholders in one pass, so that a replacement is never searched again. The
   * longest placeholder wins if several match at the same position.
   */
  private static String replace(String data, Map<String, String> replacements) {
    List<String> placeholders = new ArrayList<>(replacements.keySet());
    placeholders.sort(StringLengthComparator.INSTANCE);
    int[] positions = new int[placeholders.size()];
    for (int i = 0; i < positions.length; i++) {
      positions[i] = data.indexOf(placeholders.get(i));
    }

    StringBuilder result = new StringBuilder(data.length());
    int start = 0;
    while (true) {
      int next = -1;
      for (int i = 0; i < positions.length; i++) {
        if (positions[i] != -1 && positions[i] < start) {
          positions[i] = data.indexOf(placeholders.get(i), start);
        }
        if (positions[i] != -1 && (next == -1 || positions[i] < positions[next])) {
          next = i;
        }
      }
      if (next == -1) {
        return result.append(data, start, data.length()).toString();
      }
      String placeholder = placeholders.get(next);
      result.append(data, start, positions[next]).append(replacements.get(placeholder));
      start = positions[next] + placeholder.length();
    }
  }

}
