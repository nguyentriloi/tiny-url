package org.example.tinyurl.model;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

@Table("url_mapping")
public class UrlMapping {

  @PrimaryKey
  private String shortCode;

  @Column("original_url")
  private String originalUrl;

  public UrlMapping() {}

  public UrlMapping(String shortCode, String originalUrl) {
	this.shortCode = shortCode;
	this.originalUrl = originalUrl;
  }

  public String getShortCode() {
	return shortCode;
  }

  public void setShortCode(String shortCode) {
	this.shortCode = shortCode;
  }

  public String getOriginalUrl() {
	return originalUrl;
  }

  public void setOriginalUrl(String originalUrl) {
	this.originalUrl = originalUrl;
  }
}
