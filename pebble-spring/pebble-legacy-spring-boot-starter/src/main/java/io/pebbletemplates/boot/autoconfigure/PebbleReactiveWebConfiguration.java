package io.pebbletemplates.boot.autoconfigure;

import io.pebbletemplates.pebble.PebbleEngine;
import io.pebbletemplates.pebble.attributes.methodaccess.AllowlistMethodAccessValidator;
import io.pebbletemplates.pebble.attributes.methodaccess.MethodAccessValidator;
import io.pebbletemplates.pebble.loader.ClasspathLoader;
import io.pebbletemplates.spring.reactive.PebbleReactiveViewResolver;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.WebSession;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = Type.REACTIVE)
class PebbleReactiveWebConfiguration extends AbstractPebbleConfiguration {

  @Bean
  @ConditionalOnMissingBean(MethodAccessValidator.class)
  MethodAccessValidator pebbleReactiveMethodAccessValidator(PebbleProperties properties) {
    AllowlistMethodAccessValidator.Builder builder = AllowlistMethodAccessValidator.builder().allowDefaults()
            .allowMethod(ServerHttpRequest.class, "getPath")
            .allowMethod(ServerHttpResponse.class, "getStatusCode")
            .allowMethod(WebSession.class, "getAttributes");
    if (properties.getAllowPackages() != null) {
      builder.allowPackages(properties.getAllowPackages());
    }
    return builder.build();
  }

  @Bean
  @ConditionalOnMissingBean(name = "pebbleReactiveViewResolver")
  PebbleReactiveViewResolver pebbleReactiveViewResolver(PebbleProperties properties,
                                                        PebbleEngine pebbleEngine) {
    String prefix = properties.getPrefix();
    if (pebbleEngine.getLoader() instanceof ClasspathLoader) {
      // classpathloader doesn't like leading slashes in paths
      prefix = this.stripLeadingSlash(properties.getPrefix());
    }
    PebbleReactiveViewResolver resolver = new PebbleReactiveViewResolver(pebbleEngine);
    resolver.setPrefix(prefix);
    resolver.setSuffix(properties.getSuffix());
    resolver.setViewNames(properties.getViewNames());
    resolver.setRequestContextAttribute(properties.getRequestContextAttribute());
    resolver.setExposeBeans(properties.isExposeBeans());
    return resolver;
  }
}
