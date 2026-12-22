package io.ostudio.ontology.domain;

public record OntologyProperty(String id,String uri,String label,String comment,PropertyKind kind,String domainUri,String rangeUri) {
 public OntologyProperty { if(id==null||id.isBlank()) throw new IllegalArgumentException("id is required"); requireUri(uri,"uri"); if(label==null||label.isBlank()) throw new IllegalArgumentException("label is required"); if(kind==null) throw new IllegalArgumentException("kind is required"); requireUri(domainUri,"domainUri"); requireUri(rangeUri,"rangeUri"); comment=comment==null?"":comment; }
 private static void requireUri(String value,String field){ try { if(value==null||!java.net.URI.create(value).isAbsolute()) throw new IllegalArgumentException(); } catch(Exception e){ throw new IllegalArgumentException(field+" must be an absolute URI",e); } }
}
