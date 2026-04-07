package org.example.tinyurl.config;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ZookeeperProperties.class)
public class ZookeeperConfig {

  @Bean(destroyMethod = "close")
  public CuratorFramework curatorFramework(ZookeeperProperties zookeeperProperties) {
	ZookeeperProperties.ExponentialBackoffRetry backoff =
		zookeeperProperties.getExponentialBackoffRetry();
	CuratorFramework client =
		CuratorFrameworkFactory.builder()
			.connectString(zookeeperProperties.getUrl())
			.retryPolicy(
				new ExponentialBackoffRetry(
					backoff.getBaseSleepTimeMs(), backoff.getMaxRetries()))
			.build();
	client.start();
	return client;
  }
}
