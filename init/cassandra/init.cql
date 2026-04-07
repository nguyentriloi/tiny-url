CREATE KEYSPACE IF NOT EXISTS tinyurl
WITH REPLICATION = {
  'class': 'SimpleStrategy',
  'replication_factor': 1
};

CREATE TABLE IF NOT EXISTS tinyurl.url_mapping (
  shortcode text PRIMARY KEY,
  original_url text
);
