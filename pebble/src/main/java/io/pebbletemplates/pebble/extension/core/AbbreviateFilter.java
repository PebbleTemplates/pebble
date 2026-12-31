/*
 * This file is part of Pebble.
 *
 * Copyright (c) 2014 by Mitchell Bösecke
 *
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */
package io.pebbletemplates.pebble.extension.core;

import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.extension.Filter;
import io.pebbletemplates.pebble.template.EvaluationContext;
import io.pebbletemplates.pebble.template.PebbleTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AbbreviateFilter implements Filter {

  private final List<String> argumentNames = new ArrayList<>();

  public AbbreviateFilter() {
    this.argumentNames.add("length");
  }

  @Override
  public List<String> getArgumentNames() {
    return this.argumentNames;
  }

  @Override
  public Object apply(Object input, Map<String, Object> args, PebbleTemplate self,
                      EvaluationContext context, int lineNumber) {
    if (input == null) {
      return null;
    }
    String value = (String) input;
    Object lengthArg = args.get("length");
    if (!(lengthArg instanceof Number)) {
      throw new PebbleException(null, "Argument length of abbreviate filter must be a number. "
          + "Actual value: " + lengthArg, lineNumber, self.getName());
    }
    long maxWidth = ((Number) lengthArg).longValue();

    if (maxWidth < 0) {
      throw new PebbleException(null,
          "Invalid argument to abbreviate filter; must be greater than zero",
          lineNumber, self.getName());
    }

    String ellipsis = "...";
    int length = value.length();

    if (length <= maxWidth) {
      return value;
    }

    String suffix = maxWidth > ellipsis.length() ? ellipsis : "";
    int end = (int) maxWidth - suffix.length();
    if (end > 0 && Character.isSurrogatePair(value.charAt(end - 1), value.charAt(end))) {
      end--;
    }
    return value.substring(0, end) + suffix;
  }

}
