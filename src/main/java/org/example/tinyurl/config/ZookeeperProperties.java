package org.example.tinyurl.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "zookeeper")
public class ZookeeperProperties {

  /** Curator connect string (host:port, comma-separated for ensemble). */
  private String url = "127.0.0.1:2181";

  /** Retry policy for {@link org.apache.curator.framework.CuratorFramework}. */
  private ExponentialBackoffRetry exponentialBackoffRetry = new ExponentialBackoffRetry();

  /** ZNode path for {@link org.apache.curator.framework.recipes.atomic.DistributedAtomicLong}. */
  private String counterPath = "/tiny-url/id-counter";

  /** Number of ids to reserve per Zookeeper atomic add. */
  private long rangeSize = 10_000L;

  /** Retry policy for {@link org.apache.curator.framework.recipes.atomic.DistributedAtomicLong}. */
  private RetryNTimes retryNTimes = new RetryNTimes();

  public String getUrl() {
	return url;
  }

  public void setUrl(String url) {
	this.url = url;
  }

  public ExponentialBackoffRetry getExponentialBackoffRetry() {
	return exponentialBackoffRetry;
  }

  public void setExponentialBackoffRetry(ExponentialBackoffRetry exponentialBackoffRetry) {
	this.exponentialBackoffRetry = exponentialBackoffRetry;
  }

  public String getCounterPath() {
	return counterPath;
  }

  public void setCounterPath(String counterPath) {
	this.counterPath = counterPath;
  }

  public long getRangeSize() {
	return rangeSize;
  }

  public void setRangeSize(long rangeSize) {
	this.rangeSize = rangeSize;
  }

  public RetryNTimes getRetryNTimes() {
	return retryNTimes;
  }

  public void setRetryNTimes(RetryNTimes retryNTimes) {
	this.retryNTimes = retryNTimes;
  }

  public static class ExponentialBackoffRetry {

	/** Base sleep time in ms between retries (Curator exponential backoff). */
	private int baseSleepTimeMs = 1_000;

	/** Maximum number of retry attempts. */
	private int maxRetries = 10;

	public int getBaseSleepTimeMs() {
	  return baseSleepTimeMs;
	}

	public void setBaseSleepTimeMs(int baseSleepTimeMs) {
	  this.baseSleepTimeMs = baseSleepTimeMs;
	}

	public int getMaxRetries() {
	  return maxRetries;
	}

	public void setMaxRetries(int maxRetries) {
	  this.maxRetries = maxRetries;
	}
  }

  public static class RetryNTimes {

	/** Number of retry attempts. */
	private int n = 10;

	/** Sleep in ms between retries. */
	private int sleepMsBetweenRetries = 100;

	public int getN() {
	  return n;
	}

	public void setN(int n) {
	  this.n = n;
	}

	public int getSleepMsBetweenRetries() {
	  return sleepMsBetweenRetries;
	}

	public void setSleepMsBetweenRetries(int sleepMsBetweenRetries) {
	  this.sleepMsBetweenRetries = sleepMsBetweenRetries;
	}
  }
}
