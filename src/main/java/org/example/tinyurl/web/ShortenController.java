package org.example.tinyurl.web;

import org.example.tinyurl.service.UrlService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShortenController {

  private final UrlService urlService;

  public ShortenController(UrlService urlService) {
	this.urlService = urlService;
  }

  @PostMapping("/shorten")
  public ResponseEntity<ShortenResponse> shorten(@RequestBody ShortenRequest request) {
	String shortUrl = urlService.shorten(request.originalUrl());
	return ResponseEntity.status(HttpStatus.CREATED).body(new ShortenResponse(shortUrl));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorBody> badRequest(IllegalArgumentException ex) {
	return ResponseEntity.badRequest().body(new ErrorBody(ex.getMessage()));
  }

  public record ShortenRequest(String originalUrl) {}

  public record ShortenResponse(String shortUrl) {}

  public record ErrorBody(String message) {}
}
