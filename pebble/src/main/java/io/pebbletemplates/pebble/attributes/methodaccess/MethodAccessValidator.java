package io.pebbletemplates.pebble.attributes.methodaccess;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public interface MethodAccessValidator {

  boolean isMethodAccessAllowed(Object object, Method method);

  /**
   * Checks whether a template may read the given public field. Attribute resolution falls back to
   * public fields when no method of the requested name exists.
   *
   * <p>The default implementation allows every field, which keeps the behaviour of existing
   * validators unchanged.
   *
   * @param object the object the field is read from
   * @param field the field
   * @return {@code true} if the field may be read
   */
  default boolean isFieldAccessAllowed(Object object, Field field) {
    return true;
  }
}
