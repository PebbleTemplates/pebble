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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;

public class AbsFilter implements Filter {

  @Override
  public List<String> getArgumentNames() {
    return null;
  }

  @Override
  public Number apply(Object input, Map<String, Object> args, PebbleTemplate self,
                      EvaluationContext context, int lineNumber)
      throws PebbleException {
    if (input == null) {
      throw new PebbleException(null, "Can not pass null value to \"abs\" filter.", lineNumber,
          self.getName());
    }

    if (input instanceof Integer) {
      int value = (Integer) input;
      return value == Integer.MIN_VALUE ? -((long) value) : Math.abs(value);
    } else if (input instanceof Byte) {
      return Math.abs((Byte) input);
    } else if (input instanceof Short) {
      return Math.abs((Short) input);
    } else if (input instanceof Float) {
      return Math.abs((Float) input);
    } else if (input instanceof Long) {
      long value = (Long) input;
      return value == Long.MIN_VALUE ? BigInteger.valueOf(value).abs() : Math.abs(value);
    } else if (input instanceof Double) {
      return Math.abs((Double) input);
    } else if (input instanceof BigDecimal) {
      return ((BigDecimal) input).abs();
    } else if (input instanceof BigInteger) {
      return ((BigInteger) input).abs();
    } else if (input instanceof Number) {
      // We make here an assumption that we have checked all special
      // cases.
      return Math.abs(((Number) input).doubleValue());
    } else {
      throw new PebbleException(null, "The 'abs' filter does require as input a number.",
          lineNumber,
          self.getName());
    }
  }

}
