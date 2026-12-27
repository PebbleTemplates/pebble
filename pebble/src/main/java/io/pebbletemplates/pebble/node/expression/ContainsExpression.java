/*
 * This file is part of Pebble.
 *
 * Copyright (c) 2014 by Mitchell Bösecke
 *
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */
package io.pebbletemplates.pebble.node.expression;

import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.template.EvaluationContextImpl;
import io.pebbletemplates.pebble.template.PebbleTemplateImpl;
import io.pebbletemplates.pebble.utils.OperatorUtils;

import java.util.Collection;
import java.util.Map;

public class ContainsExpression extends BinaryExpression<Boolean> {

  @SuppressWarnings({"rawtypes", "unchecked"})
  @Override
  public Boolean evaluate(PebbleTemplateImpl self, EvaluationContextImpl context) {
    Object leftValue = this.getLeftExpression().evaluate(self, context);

    if (leftValue == null) {
      return false;
    }
    Object rightValue = this.getRightExpression().evaluate(self, context);

    if (leftValue instanceof Collection) {
      if (rightValue instanceof Collection) {
        return collectionContainsAll((Collection) leftValue, (Collection) rightValue);
      } else {
        return collectionContains((Collection) leftValue, rightValue);
      }
    } else if (leftValue instanceof Map) {
      return mapContainsKey((Map) leftValue, rightValue);
    } else if (leftValue.getClass().isArray()) {
      return arrayContains(leftValue, rightValue);
    } else if (leftValue instanceof String) {
      return leftValue.toString().contains(String.valueOf(rightValue));
    } else {
      throw new PebbleException(null,
          "Contains operator can only be used on Collections, Maps and arrays. Actual type was: "
              + leftValue.getClass().getName(), this.getLineNumber(), self.getName());
    }
  }

  private static boolean collectionContainsAll(Collection<?> collection, Collection<?> values) {
    for (Object value : values) {
      if (!collectionContains(collection, value)) {
        return false;
      }
    }
    return true;
  }

  private static boolean collectionContains(Collection<?> collection, Object value) {
    try {
      if (collection.contains(value)) {
        return true;
      }
    } catch (ClassCastException | NullPointerException e) {
      // Sorted collections (e.g. TreeSet<Integer>) throw when comparing another Number type.
    }
    if (value instanceof Number) {
      for (Object element : collection) {
        if (element instanceof Number && OperatorUtils.equals(element, value)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean mapContainsKey(Map<?, ?> map, Object key) {
    try {
      if (map.containsKey(key)) {
        return true;
      }
    } catch (ClassCastException | NullPointerException e) {
      // Sorted maps (e.g. TreeMap<Integer, ?>) throw when comparing another Number type.
    }
    if (key instanceof Number) {
      for (Object existingKey : map.keySet()) {
        if (existingKey instanceof Number && OperatorUtils.equals(existingKey, key)) {
          return true;
        }
      }
    }
    return false;
  }

  // FIXME is this right? does it make sense to support?
  private static boolean arrayContains(Object input, Object value) {
    if (input instanceof Object[]) {
      return containsObject((Object[]) input, value);
    } else if (input instanceof boolean[]) {
      return containsBoolean((boolean[]) input, value);
    } else if (input instanceof byte[]) {
      return containsByte((byte[]) input, value);
    } else if (input instanceof char[]) {
      return containsChar((char[]) input, value);
    } else if (input instanceof double[]) {
      return containsDouble((double[]) input, value);
    } else if (input instanceof float[]) {
      return containsFloat((float[]) input, value);
    } else if (input instanceof int[]) {
      return containsInt((int[]) input, value);
    } else if (input instanceof long[]) {
      return containsLong((long[]) input, value);
    } else {
      return containsShort((short[]) input, value);
    }
  }

  private static boolean containsObject(Object[] array, Object value) {
    for (Object o : array) {
      if (OperatorUtils.equals(o, value)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsBoolean(boolean[] array, Object value) {
    if (!(value instanceof Boolean)) {
      return false;
    }
    for (boolean b : array) {
      if (b == (Boolean) value) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsByte(byte[] array, Object value) {
    if (!(value instanceof Number)) {
      return false;
    }
    for (byte b : array) {
      if (OperatorUtils.equals(b, value)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsChar(char[] array, Object value) {
    if (!(value instanceof Character)) {
      return false;
    }
    for (char c : array) {
      if (c == (Character) value) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsDouble(double[] array, Object value) {
    if (!(value instanceof Number)) {
      return false;
    }
    for (double d : array) {
      if (OperatorUtils.equals(d, value)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsFloat(float[] array, Object value) {
    if (!(value instanceof Number)) {
      return false;
    }
    for (float f : array) {
      if (OperatorUtils.equals(f, value)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsInt(int[] array, Object value) {
    if (!(value instanceof Number)) {
      return false;
    }
    for (int i : array) {
      if (OperatorUtils.equals(i, value)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsLong(long[] array, Object value) {
    if (!(value instanceof Number)) {
      return false;
    }
    for (long l : array) {
      if (OperatorUtils.equals(l, value)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsShort(short[] array, Object value) {
    if (!(value instanceof Number)) {
      return false;
    }
    for (short s : array) {
      if (OperatorUtils.equals(s, value)) {
        return true;
      }
    }
    return false;
  }

}
