package org.example.tinyurl.web;

import java.net.URI;
import org.example.tinyurl.service.UrlService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class RedirectController {

  private final UrlService urlService;

  public RedirectController(UrlService urlService) {
	this.urlService = urlService;
  }

  @GetMapping("/{shortCode:[0-9A-Za-z]{7}}")
  public ResponseEntity<Object> redirect(@PathVariable String shortCode) {
	return urlService
		.resolveOriginalUrl(shortCode)
		.map(
			url ->
				ResponseEntity.status(HttpStatus.FOUND)
					.location(URI.create(url))
					.build())
		.orElse(ResponseEntity.notFound().build());
  }
}
