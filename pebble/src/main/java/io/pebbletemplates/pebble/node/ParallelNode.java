/*
 * This file is part of Pebble.
 *
 * Copyright (c) 2014 by Mitchell Bösecke
 *
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */
package io.pebbletemplates.pebble.node;

import io.pebbletemplates.pebble.extension.NodeVisitor;
import io.pebbletemplates.pebble.template.EvaluationContextImpl;
import io.pebbletemplates.pebble.template.PebbleTemplateImpl;
import io.pebbletemplates.pebble.utils.FutureWriter;
import io.pebbletemplates.pebble.utils.LimitedSizeWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ParallelNode extends AbstractRenderableNode {

  private final Logger logger = LoggerFactory.getLogger(ParallelNode.class);

  private final BodyNode body;

  /**
   * If the user is using the parallel tag but doesn't provide an ExecutorService we will warn them
   * that this tag will essentially be ignored but it's important that we only warn them once
   * because this tag may show up in a loop.
   */
  private boolean hasWarnedAboutNonExistingExecutorService = false;

  public ParallelNode(int lineNumber, BodyNode body) {
    super(lineNumber);
    this.body = body;
  }

  @Override
  public void render(final PebbleTemplateImpl self, Writer writer,
                     final EvaluationContextImpl context)
      throws IOException {

    ExecutorService es = context.getExecutorService();

    Writer target = writer instanceof LimitedSizeWriter
        ? ((LimitedSizeWriter) writer).getInternalWriter()
        : writer;

    if (es == null) {

      if (!this.hasWarnedAboutNonExistingExecutorService) {
        this.logger.info(String.format(
            "The parallel tag was used [%s:%d] but no ExecutorService was provided. The parallel tag will be ignored "
                + "and it's contents will be rendered in sequence with the rest of the template.",
            self.getName(), this.getLineNumber()));
        this.hasWarnedAboutNonExistingExecutorService = true;
      }

      /*
       * If user did not provide an ExecutorService, we simply ignore the
       * parallel tag and render it's contents like we normally would.
       */
      this.body.render(self, writer, context);

    } else if (!(target instanceof FutureWriter)) {

      // macros, blocks, the cache tag etc. collect their output in a plain writer, which cannot
      // wait for a future, so the contents are rendered in sequence
      this.body.render(self, writer, context);

    } else {

      final EvaluationContextImpl contextCopy = context.threadSafeCopy(self);

      final StringWriter newStringWriter = new StringWriter();
      // counts against the limit of the whole template, the futures bypass the outer writer
      final Writer newFutureWriter = LimitedSizeWriter
          .from(new FutureWriter(newStringWriter), context);

      Future<String> future = es.submit(() -> {
        this.body.render(self, newFutureWriter, contextCopy);
        newFutureWriter.flush();
        newFutureWriter.close();
        return newStringWriter.toString();
      });
      ((FutureWriter) target).enqueue(future);
    }
  }

  @Override
  public void accept(NodeVisitor visitor) {
    visitor.visit(this);
  }

  public BodyNode getBody() {
    return this.body;
  }
}
