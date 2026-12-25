package tn.esprit.prevision.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tn.esprit.prevision.domain.Forecast;
import tools.jackson.databind.json.JsonMapper;

/** Cache Redis de la liste des prévisions, la lecture la plus demandée. */
@Configuration
@EnableCaching
public class RedisConfig implements CachingConfigurer {

    public static final String PREVISIONS = "previsions";

    /** La liste est gardée 10 minutes en JSON ; chaque modification la vide avant (@CacheEvict). */
    @Bean
    public RedisCacheConfiguration redisCacheConfiguration(JsonMapper mapper) {
        var liste = mapper.getTypeFactory().constructCollectionType(List.class, Forecast.class);
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(mapper, liste)));
    }

    /** Dans une transaction, le cache est vidé après le commit. */
    @Bean
    public RedisCacheManagerBuilderCustomizer apresCommit() {
        return RedisCacheManager.RedisCacheManagerBuilder::transactionAware;
    }

    /** Redis arrêté : l'erreur est écrite dans les logs et la lecture se fait dans PostgreSQL. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
