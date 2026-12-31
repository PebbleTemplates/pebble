/*
 * This file is part of Pebble.
 * <p>
 * Copyright (c) 2014 by Mitchell Bösecke
 * <p>
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */
package io.pebbletemplates.pebble;

import io.pebbletemplates.pebble.attributes.methodaccess.AllowlistMethodAccessValidator;
import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.loader.StringLoader;
import io.pebbletemplates.pebble.template.PebbleTemplate;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WritingTest {

  private static final AllowlistMethodAccessValidator TEST_METHOD_ACCESS_VALIDATOR =
      AllowlistMethodAccessValidator.builder().allowDefaults()
          .allowPackages("io.pebbletemplates.pebble").build();

  /**
   * There was an issue where the pebble engine was closing the provided writer. This is wrong.
   */
  @Test
  void testMultipleEvaluationsWithOneWriter() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader()).build();

    PebbleTemplate template1 = pebble.getTemplate("first");
    PebbleTemplate template2 = pebble.getTemplate("second");

    Writer writer = new UncloseableWriter();
    template1.evaluate(writer);
    template2.evaluate(writer);

    assertEquals("firstsecond", writer.toString());
  }

  public class UncloseableWriter extends StringWriter {

    @Override
    public void close() {
      throw new RuntimeException("Can not close this writer.");
    }
  }

  /**
   * The following test used to fail because one parallel thread would rewrite the contents of
   * another parallel thread's character buffer.
   */
  @Test
  void testParallelCharacterBuffersBeingOverriden() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .executorService(Executors.newCachedThreadPool()).build();
    String source = "beginning {% parallel %}{{ slowObject.first }}{% endparallel %} middle {% parallel %}{{ slowObject.second }}{% endparallel %} end {% parallel %}{{ slowObject.third }}{% endparallel %}";
    PebbleTemplate template = pebble.getTemplate(source);
    for (int i = 0; i < 2; i++) {
      Writer writer = new StringWriter();
      Map<String, Object> context = new HashMap<>();
      context.put("slowObject", new SlowObject());
      template.evaluate(writer, context);

      assertEquals("beginning first middle second end third", writer.toString());
    }
  }

  /**
   * The parallel tag used to fail with a ClassCastException when the writer it rendered into was
   * not the FutureWriter itself.
   */
  @Test
  void testParallelTagWithOtherWriters() throws PebbleException, IOException {
    ExecutorService es = Executors.newCachedThreadPool();
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .executorService(es).build();
    String[] sources = {
        "{% cache 'key' %}{% parallel %}a{% endparallel %}b{% endcache %}",
        "{% macro m() %}{% parallel %}a{% endparallel %}b{% endmacro %}{{ m() }}",
        "{% filter lower %}{% parallel %}A{% endparallel %}b{% endfilter %}"};
    for (String source : sources) {
      Writer writer = new StringWriter();
      pebble.getTemplate(source).evaluate(writer);

      assertEquals("ab", writer.toString());
    }

    Writer blockWriter = new StringWriter();
    pebble.getTemplate("{% block x %}{% parallel %}a{% endparallel %}b{% endblock %}")
        .evaluateBlock("x", blockWriter);
    assertEquals("ab", blockWriter.toString());

    PebbleEngine limited = new PebbleEngine.Builder().loader(new StringLoader())
        .executorService(es).maxRenderedSize(100).build();
    Writer limitedWriter = new StringWriter();
    limited.getTemplate("{% parallel %}a{% endparallel %}b").evaluate(limitedWriter);
    assertEquals("ab", limitedWriter.toString());

    PebbleTemplate tooLong = limited.getTemplate(
        "{% parallel %}{% for i in range(1, 200) %}a{% endfor %}{% endparallel %}");
    assertThrows(IOException.class, () -> tooLong.evaluate(new StringWriter()));
    es.shutdown();
  }

  public class SlowObject {

    public String first() {
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "first";
    }

    public String second() {
      try {
        Thread.sleep(100);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "second";
    }

    public String third() {
      try {
        Thread.sleep(100);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "third";
    }
  }

}
