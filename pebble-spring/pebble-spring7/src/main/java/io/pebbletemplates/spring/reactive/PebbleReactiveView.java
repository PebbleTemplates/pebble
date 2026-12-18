package io.pebbletemplates.spring.reactive;

import io.pebbletemplates.pebble.PebbleEngine;
import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.template.PebbleTemplate;
import io.pebbletemplates.spring.context.Beans;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.jspecify.annotations.Nullable;
import org.springframework.util.MimeType;
import org.springframework.web.reactive.result.view.AbstractUrlBasedView;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static java.util.Optional.ofNullable;

public class PebbleReactiveView extends AbstractUrlBasedView {

  private static final String BEANS_VARIABLE_NAME = "beans";
  private static final String REQUEST_VARIABLE_NAME = "request";
  private static final String RESPONSE_VARIABLE_NAME = "response";
  private static final String SESSION_VARIABLE_NAME = "session";

  private PebbleEngine pebbleEngine;
  private String templateName;
  private boolean exposeBeans;

  @Override
  public boolean checkResourceExists(Locale locale) {
    return this.pebbleEngine.getLoader().resourceExists(this.templateName);
  }

  @Override
  protected Mono<Void> renderInternal(Map<String, Object> renderAttributes,
                                      MediaType contentType,
                                      ServerWebExchange exchange) {
    if (this.logger.isDebugEnabled()) {
      this.logger.debug(exchange.getLogPrefix() + "Rendering [" + this.getUrl() + "]");
    }

    Locale locale = LocaleContextHolder.getLocale(exchange.getLocaleContext());
    // Allocate when the write requests the body, not when it subscribes: a cancel that arrives in between must not find an
    // allocated buffer that no emission will ever hand over (neither Flux.defer nor Flux.just release it on cancel).
    return exchange.getResponse().writeWith(Mono.fromCallable(() -> {
      Charset charset = this.getCharset(contentType);
      DataBuffer dataBuffer = exchange.getResponse().bufferFactory().allocateBuffer(1024);
      try (Writer writer = new OutputStreamWriter(dataBuffer.asOutputStream(), charset)) {
        this.evaluateTemplate(renderAttributes, locale, writer);
        return dataBuffer;
      } catch (Exception ex) {
        DataBufferUtils.release(dataBuffer);
        throw ex;
      }
    }).flux());
  }

  @Override
  protected Mono<Map<String, Object>> getModelAttributes(Map<String, ?> model, ServerWebExchange exchange) {
    return super.getModelAttributes(this.addVariablesToModel(model, exchange), exchange);
  }

  private Map<String, ?> addVariablesToModel(Map<String, ?> model, ServerWebExchange exchange) {
    Map<String, Object> attributes = new HashMap<>(Objects.requireNonNullElseGet(model, Map::of));
    if (this.exposeBeans) {
      attributes.put(BEANS_VARIABLE_NAME, new Beans(this.getApplicationContext()));
    }
    attributes.put(REQUEST_VARIABLE_NAME, exchange.getRequest());
    attributes.put(RESPONSE_VARIABLE_NAME, exchange.getResponse());
    attributes.put(SESSION_VARIABLE_NAME, exchange.getSession());
    return attributes;
  }

  public void setExposeBeans(boolean exposeBeans) {
    this.exposeBeans = exposeBeans;
  }

  private Charset getCharset(@Nullable MediaType mediaType) {
    return ofNullable(mediaType)
            .map(MimeType::getCharset)
            .orElse(this.getDefaultCharset());
  }

  private void evaluateTemplate(Map<String, Object> model, Locale locale, Writer writer)
          throws IOException, PebbleException {
    try {
      PebbleTemplate template = this.pebbleEngine.getTemplate(this.templateName);
      template.evaluate(writer, model, locale);
    } finally {
      writer.flush();
    }
  }

  public PebbleEngine getPebbleEngine() {
    return this.pebbleEngine;
  }

  public void setPebbleEngine(PebbleEngine pebbleEngine) {
    this.pebbleEngine = pebbleEngine;
  }

  public String getTemplateName() {
    return this.templateName;
  }

  public void setTemplateName(String templateName) {
    this.templateName = templateName;
  }
}
