package org.example.tinyurl.repository;

import org.example.tinyurl.model.UrlMapping;
import org.springframework.data.cassandra.repository.CassandraRepository;

public interface UrlMappingRepository extends CassandraRepository<UrlMapping, String> {}
