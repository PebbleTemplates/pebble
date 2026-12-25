package io.pebbletemplates.pebble.utils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;

/**
 * A small utility class to handle type operation.
 *
 * @author yanxiyue
 */
public class TypeUtils {

  public static Object[] compatibleCast(Object[] argumentValues, Class<?>[] parameterTypes) {
    if (argumentValues == null || parameterTypes == null) {
      return argumentValues;
    }

    Object[] result = new Object[argumentValues.length];
    for (int i = 0; i < result.length; i++) {
      result[i] = compatibleCast(argumentValues[i], parameterTypes[i]);
    }

    return result;
  }

  @SuppressWarnings("unchecked")
  public static <T> T compatibleCast(Object value, Class<T> type) {
    if (value == null || type == null || type.isAssignableFrom(value.getClass())) {
      return (T) value;
    }
    if (value instanceof Number) {
      Number number = (Number) value;
      if (type == int.class || type == Integer.class) {
        return (T) (Integer) checkedNarrow(number, Integer.MIN_VALUE, Integer.MAX_VALUE);
      }
      if (type == long.class || type == Long.class) {
        return (T) (Long) number.longValue();
      }
      if (type == double.class || type == Double.class) {
        return (T) (Double) number.doubleValue();
      }
      if (type == float.class || type == Float.class) {
        return (T) (Float) number.floatValue();
      }
      if (type == byte.class || type == Byte.class) {
        return (T) (Byte) checkedNarrow(number, Byte.MIN_VALUE, Byte.MAX_VALUE).byteValue();
      }
      if (type == short.class || type == Short.class) {
        return (T) (Short) checkedNarrow(number, Short.MIN_VALUE, Short.MAX_VALUE).shortValue();
      }
      if (type == BigInteger.class) {
        return (T) BigInteger.valueOf(number.longValue());
      }
      if (type == BigDecimal.class) {
        return (T) toBigDecimal(number);
      }
      if (type == Date.class) {
        return (T) new Date(number.longValue());
      }
      if (type == Boolean.class) {
        double d = number.doubleValue();
        return (T) (Boolean) (!Double.isNaN(d) && d != 0.0);
      }
    }
    if (value instanceof String) {
      String str = (String) value;
      if (type == Boolean.class) {
        return (T) (Boolean) !str.isEmpty();
      }
    }
    return (T) value;
  }

  /**
   * Converts a Number to a BigDecimal. Integral values are converted exactly,
   * because going through double adds a fraction digit and loses precision
   * above 2^53.
   */
  private static BigDecimal toBigDecimal(Number number) {
    if (number instanceof BigInteger) {
      return new BigDecimal((BigInteger) number);
    }
    if (number instanceof Long || number instanceof Integer
        || number instanceof Short || number instanceof Byte) {
      return BigDecimal.valueOf(number.longValue());
    }
    return BigDecimal.valueOf(number.doubleValue());
  }

  /**
   * Narrows a Number to the inclusive range [min, max] of a smaller integral
   * type, throwing instead of silently wrapping when the value does not fit.
   */
  private static Integer checkedNarrow(Number number, long min, long max) {
    if (number instanceof BigInteger) {
      long longValue;
      try {
        longValue = ((BigInteger) number).longValueExact();
      } catch (ArithmeticException e) {
        throw new IllegalArgumentException("number out of range: " + number);
      }
      return checkedNarrow(Long.valueOf(longValue), min, max);
    }
    long longValue = number.longValue();
    if (longValue < min || longValue > max) {
      throw new IllegalArgumentException("number out of range for narrow conversion: " + number);
    }
    return Integer.valueOf((int) longValue);
  }
}
