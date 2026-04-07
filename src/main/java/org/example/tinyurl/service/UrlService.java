package org.example.tinyurl.service;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import org.example.tinyurl.encoding.Base62Encoder;
import org.example.tinyurl.id.ZookeeperRangeIdAllocator;
import org.example.tinyurl.model.UrlMapping;
import org.example.tinyurl.repository.UrlMappingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class UrlService {

  private static final String CACHE_PREFIX = "tinyurl:url:";

  private final ZookeeperRangeIdAllocator idAllocator;
  private final UrlMappingRepository repository;
  private final StringRedisTemplate redisTemplate;
  private final String publicBaseUrl;
  private final Duration cacheTtl;

  public UrlService(
      ZookeeperRangeIdAllocator idAllocator,
      UrlMappingRepository repository,
      StringRedisTemplate redisTemplate,
      @Value("${tiny-url.public-base-url:http://localhost:8080}") String publicBaseUrl,
      @Value("${tiny-url.cache.ttl-hours:24}") long cacheTtlHours) {
	this.idAllocator = idAllocator;
	this.repository = repository;
	this.redisTemplate = redisTemplate;
	this.publicBaseUrl = publicBaseUrl.endsWith("/")
		? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
		: publicBaseUrl;
	this.cacheTtl = Duration.ofHours(cacheTtlHours);
  }

  public String shorten(String originalUrl) {
	String normalized = validateAndNormalizeUrl(originalUrl);
	long id = idAllocator.nextId();
	String shortCode = Base62Encoder.encode(id);
	repository.save(new UrlMapping(shortCode, normalized));
	String cacheKey = cacheKey(shortCode);
	redisTemplate.opsForValue().set(cacheKey, normalized, cacheTtl);
	return publicBaseUrl + "/" + shortCode;
  }

  public Optional<String> resolveOriginalUrl(String shortCode) {
	if (shortCode == null || shortCode.isBlank() || shortCode.length() != 7) {
	  return Optional.empty();
	}
	String cacheKey = cacheKey(shortCode);
	String cached = redisTemplate.opsForValue().get(cacheKey);
	if (cached != null) {
	  return Optional.of(cached);
	}
	return repository
		.findById(shortCode)
		.map(UrlMapping::getOriginalUrl)
		.map(
			url -> {
			  redisTemplate.opsForValue().set(cacheKey, url, cacheTtl);
			  return url;
			});
  }

  private static String cacheKey(String shortCode) {
	return CACHE_PREFIX + shortCode;
  }

  private static String validateAndNormalizeUrl(String originalUrl) {
	if (originalUrl == null || originalUrl.isBlank()) {
	  throw new IllegalArgumentException("originalUrl is required");
	}
	String trimmed = originalUrl.trim();
	try {
	  URI uri = URI.create(trimmed);
	  if (uri.getScheme() == null || uri.getHost() == null) {
		throw new IllegalArgumentException("originalUrl must be an absolute http(s) URL");
	  }
	  String scheme = uri.getScheme().toLowerCase();
	  if (!scheme.equals("http") && !scheme.equals("https")) {
		throw new IllegalArgumentException("only http and https URLs are supported");
	  }
	  return trimmed;
	} catch (IllegalArgumentException e) {
	  throw new IllegalArgumentException("invalid URL: " + e.getMessage(), e);
	}
  }
}
