package com.cache.config;

import io.lettuce.core.cluster.ClusterClientOptions;
import io.lettuce.core.cluster.ClusterTopologyRefreshOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Arrays;

@Configuration
@Profile("cluster") // Only use this with cluster profile
public class RedisClusterConfig {

    @Value("${redis.cluster.nodes:localhost:10001,localhost:10002,localhost:10003,localhost:10004,localhost:10005,localhost:10006}")
    private String clusterNodes;

    @Value("${redis.cluster.max-redirects:3}")
    private int maxRedirects;

    @Value("${redis.cluster.timeout:5000}")
    private long timeout;

    @Bean
    public RedisClusterConfiguration redisClusterConfiguration() {
        RedisClusterConfiguration config = new RedisClusterConfiguration();

        // Parse cluster nodes
        String[] nodes = clusterNodes.split(",");
        Arrays.stream(nodes).forEach(node -> {
            String[] hostPort = node.trim().split(":");
            config.clusterNode(hostPort[0], Integer.parseInt(hostPort[1]));
        });

        config.setMaxRedirects(maxRedirects);
        return config;
    }

    @Bean
    public LettuceClientConfiguration lettuceClientConfiguration() {
        ClusterTopologyRefreshOptions topologyRefreshOptions = ClusterTopologyRefreshOptions.builder()
                .enableAllAdaptiveRefreshTriggers()
                .adaptiveRefreshTriggersTimeout(Duration.ofSeconds(30))
                .refreshTriggersReconnectAttempts(3)
                .build();

        ClusterClientOptions clusterClientOptions = ClusterClientOptions.builder()
                .topologyRefreshOptions(topologyRefreshOptions)
                .disconnectedBehavior(ClusterClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                .autoReconnect(true)
                .validateClusterNodeMembership(false) // Important for Docker networking
                .build();

        return LettuceClientConfiguration.builder()
                .clientOptions(clusterClientOptions)
                .commandTimeout(Duration.ofMillis(timeout))
                .build();
    }

    @Bean
    public RedisConnectionFactory redisConnectionFactory() {
        return new LettuceConnectionFactory(
                redisClusterConfiguration(),
                lettuceClientConfiguration()
        );
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate() {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(redisConnectionFactory());

        // Set serializers
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());

        // Enable transaction support
        template.setEnableTransactionSupport(true);
        template.afterPropertiesSet();

        return template;
    }
}