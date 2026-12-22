package io.ostudio.api;
import io.ostudio.ontology.application.OntologyNotFoundException;
import io.ostudio.ontology.application.SemanticVersionUnavailableException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(OntologyNotFoundException.class) @ResponseStatus(HttpStatus.NOT_FOUND) public Map<String,String> notFound(OntologyNotFoundException ex){return Map.of("error",ex.getMessage());}
 @ExceptionHandler(SemanticVersionUnavailableException.class) @ResponseStatus(HttpStatus.CONFLICT) public Map<String,String> semanticVersionUnavailable(SemanticVersionUnavailableException ex){return Map.of("error",ex.getMessage());}
 @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST) public Map<String,String> badRequest(IllegalArgumentException ex){return Map.of("error",ex.getMessage());}
}
