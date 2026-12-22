package com.company.project.product.config;

import com.company.project.product.client.UserClient;
import java.net.http.HttpClient;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/**
 * HTTP clients for service-to-service calls.
 *
 * <p>Beans marked {@link LoadBalanced} resolve {@code http://<service-name>} through Eureka.
 * A separate, plain {@link Primary} builder is kept for everything else, so libraries that
 * inject a {@code RestClient.Builder} are not accidentally routed through the load balancer.
 */
/**
 * FILE ROLE: Factory for outbound HTTP clients used to call auth-service.
 * WHY IT EXISTS: Keeps @LoadBalanced (Eureka-aware) clients isolated from the
 * plain @Primary RestClient.Builder and applies connect/read timeouts.
 *
 * CONNECTIONS & DATA FLOW:
 * - loadBalancedRestTemplate() -> config/JwtDecoderConfig.java (downloads JWKS
 *   from http://auth-service/.well-known/jwks.json).
 * - userClient() -> builds the runtime proxy for client/UserClient.java, used
 *   by product/ProductSummaryService.java (calls http://auth-service/api/users/me).
 *
 * CRUD DATA FLOW (service-to-service wiring):
 * - PREVIOUS FILE: product/ProductSummaryService.java (or config/JwtDecoderConfig.java)
 * - NEXT FILE:     discovery-server -> auth-service UserController.java (or JwksController.java)
 */
@Configuration(proxyBeanMethods = false)
public class HttpClientConfig {

    // Plain (non-load-balanced) prototype builder so general libraries resolve normal DNS.
    @Bean
    @Primary
    @Scope("prototype")
    RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    // Eureka-aware builder that intercepts http://<service-name> and resolves real host:port.
    @Bean
    @LoadBalanced
    @Scope("prototype")
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    /** Spring Security's JWKS downloader still needs a {@code RestOperations}, hence a RestTemplate. */
    @Bean
    @LoadBalanced
    RestTemplate loadBalancedRestTemplate(AuthServiceProperties properties) {
        // Apply configured connect and read timeouts so unreachable auth-service fails fast.
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());
        return new RestTemplate(factory);
    }

    /**
     * Declarative HTTP client: Spring generates the implementation of {@link UserClient}
     * from its annotations - the same idea as Feign, but built into Spring Framework.
     */
    @Bean
    UserClient userClient(@LoadBalanced RestClient.Builder builder, AuthServiceProperties properties) {
        // Configure RestClient with logical baseUrl ("http://auth-service") and JDK HttpClient timeouts.
        RestClient restClient = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(properties))
                .build();
        // Dynamically generate a concrete proxy implementing the @HttpExchange UserClient interface.
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(UserClient.class);
    }

    // Builds the JDK java.net.http client wrapper carrying connect + read timeouts.
    private static ClientHttpRequestFactory requestFactory(AuthServiceProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.readTimeout());
        return factory;
    }
}
