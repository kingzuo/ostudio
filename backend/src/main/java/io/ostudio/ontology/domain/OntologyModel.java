package io.ostudio.ontology.domain;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Immutable UOM aggregate content, independent from Apache Jena. */
public record OntologyModel(List<OntologyClass> classes,List<OntologyProperty> properties) {
 public OntologyModel { classes=List.copyOf(Objects.requireNonNullElse(classes,List.of())); properties=List.copyOf(Objects.requireNonNullElse(properties,List.of())); unique(classes.stream().map(OntologyClass::uri).toList(),"class URI"); unique(properties.stream().map(OntologyProperty::uri).toList(),"property URI"); var uris=classes.stream().map(OntologyClass::uri).collect(Collectors.toSet()); for(var c:classes) if(c.superClassUri()!=null&&!uris.contains(c.superClassUri())) throw new IllegalArgumentException("Unknown superclass URI: "+c.superClassUri()); for(var p:properties){ if(!uris.contains(p.domainUri())) throw new IllegalArgumentException("Property domain must reference a class: "+p.domainUri()); if(p.kind()==PropertyKind.OBJECT&&!uris.contains(p.rangeUri())) throw new IllegalArgumentException("Object property range must reference a class: "+p.rangeUri()); } }
 public static OntologyModel empty(){return new OntologyModel(List.of(),List.of());}
 private static void unique(List<String> values,String name){if(values.stream().distinct().count()!=values.size())throw new IllegalArgumentException("Duplicate "+name);}
}
