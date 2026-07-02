package org.springframework.http;

public class ResponseEntity<T> {
    public static <T> ResponseEntity<T> ok(T body) { return new ResponseEntity<>(); }
    public static BodyBuilder noContent() { return new BodyBuilder(); }
    public static class BodyBuilder {
        public ResponseEntity<Void> build() { return new ResponseEntity<>(); }
    }
}
