package io.ostudio.ontology.domain;

public record OntologyClass(String id, String uri, String label, String comment, String superClassUri) {
 public OntologyClass { if(id==null||id.isBlank()) throw new IllegalArgumentException("id is required"); requireUri(uri,"uri"); if(label==null||label.isBlank()) throw new IllegalArgumentException("label is required"); comment=comment==null?"":comment; if(superClassUri!=null&&!superClassUri.isBlank()) requireUri(superClassUri,"superClassUri"); else superClassUri=null; }
 private static void requireUri(String value,String field){ try { if(value==null||!java.net.URI.create(value).isAbsolute()) throw new IllegalArgumentException(); } catch(Exception e){ throw new IllegalArgumentException(field+" must be an absolute URI",e); } }
}
