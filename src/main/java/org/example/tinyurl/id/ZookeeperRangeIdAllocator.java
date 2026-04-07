package org.example.tinyurl.id;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.atomic.AtomicValue;
import org.apache.curator.framework.recipes.atomic.DistributedAtomicLong;
import org.example.tinyurl.config.ZookeeperProperties;
import org.apache.curator.retry.RetryNTimes;
import org.springframework.stereotype.Component;

/**
 * Allocates monotonic ids using a local {@link AtomicLong} backed by Zookeeper range claims via
 * {@link DistributedAtomicLong}. On startup the first range is fetched; additional ranges are
 * claimed when the local range is exhausted.
 */
@Component
public class ZookeeperRangeIdAllocator {

  private final CuratorFramework curatorFramework;
  private final String zkCounterPath;
  private final long rangeSize;
  private final DistributedAtomicLong distributedCounter;
  private final AtomicLong localCounter = new AtomicLong();
  private volatile long rangeEndExclusive;

  public ZookeeperRangeIdAllocator(
      CuratorFramework curatorFramework, ZookeeperProperties zookeeperProperties) {
	this.curatorFramework = curatorFramework;
	this.zkCounterPath = zookeeperProperties.getCounterPath();
	this.rangeSize = zookeeperProperties.getRangeSize();
	ZookeeperProperties.RetryNTimes retry = zookeeperProperties.getRetryNTimes();
	this.distributedCounter =
		new DistributedAtomicLong(
			curatorFramework,
			zkCounterPath,
			new RetryNTimes(retry.getN(), retry.getSleepMsBetweenRetries()));
  }

  @PostConstruct
  void primeRange() throws Exception {
	ensureParentPathExists();
	fetchNewRange();
  }

  private void ensureParentPathExists() throws Exception {
	String parent = parentPath(zkCounterPath);
	if (parent == null) {
	  return;
	}
	if (curatorFramework.checkExists().forPath(parent) == null) {
	  curatorFramework.create().creatingParentContainersIfNeeded().forPath(parent);
	}
  }

  private static String parentPath(String path) {
	String p = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
	int i = p.lastIndexOf('/');
	if (i <= 0) {
	  return null;
	}
	return p.substring(0, i);
  }

  private synchronized void fetchNewRange() throws Exception {
	AtomicValue<Long> result = distributedCounter.add(rangeSize);
	if (!result.succeeded()) {
	  throw new IllegalStateException("Failed to allocate id range from Zookeeper at " + zkCounterPath);
	}
	long start = result.preValue();
	rangeEndExclusive = result.postValue();
	localCounter.set(start);
  }

  /**
   * Returns the next id in the current Zookeeper-backed range, claiming a new range when needed.
   */
  public synchronized long nextId() {
	try {
	  if (localCounter.get() >= rangeEndExclusive) {
		fetchNewRange();
	  }
	  return localCounter.getAndIncrement();
	} catch (Exception e) {
	  throw new IllegalStateException("Could not obtain next id from Zookeeper", e);
	}
  }
}
