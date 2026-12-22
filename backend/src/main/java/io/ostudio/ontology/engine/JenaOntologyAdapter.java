package io.ostudio.ontology.engine;

import io.ostudio.ontology.domain.*;
import java.io.ByteArrayInputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.jena.rdf.model.*;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.Lang;
import org.apache.jena.vocabulary.OWL;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.springframework.stereotype.Component;

@Component
public class JenaOntologyAdapter implements OntologyEnginePort {
 @Override public String exportTurtle(OntologyDefinition ontology){return exportTurtle(ontology,OntologyModel.empty());}
 @Override public String exportTurtle(OntologyDefinition ontology,OntologyModel uom){
  Model model=ModelFactory.createDefaultModel();
  try {
   model.setNsPrefix("owl",OWL.NS); model.setNsPrefix("rdf",RDF.uri); model.setNsPrefix("rdfs",RDFS.uri); model.setNsPrefix("base",ontology.namespace());
   var root=model.createResource(ontology.namespace()); root.addProperty(RDF.type,OWL.Ontology); root.addProperty(RDFS.label,ontology.name());
   if(ontology.description()!=null&&!ontology.description().isBlank()) root.addProperty(RDFS.comment,ontology.description());
   for(OntologyClass c:uom.classes()){var r=model.createResource(c.uri());r.addProperty(RDF.type,OWL.Class);r.addProperty(RDFS.label,c.label());if(!c.comment().isBlank())r.addProperty(RDFS.comment,c.comment());if(c.superClassUri()!=null)r.addProperty(RDFS.subClassOf,model.createResource(c.superClassUri()));}
   for(OntologyProperty p:uom.properties()){var r=model.createResource(p.uri());r.addProperty(RDF.type,p.kind()==PropertyKind.OBJECT?OWL.ObjectProperty:OWL.DatatypeProperty);r.addProperty(RDFS.label,p.label());if(!p.comment().isBlank())r.addProperty(RDFS.comment,p.comment());r.addProperty(RDFS.domain,model.createResource(p.domainUri()));r.addProperty(RDFS.range,model.createResource(p.rangeUri()));
    for (PropertyCharacteristic characteristic : p.characteristics()) r.addProperty(RDF.type, model.createResource(characteristicUri(characteristic)));
    if (p.inverseOfUri() != null) r.addProperty(model.createProperty("http://www.w3.org/2002/07/owl#inverseOf"), model.createResource(p.inverseOfUri()));
   }
   var out=new java.io.StringWriter();model.write(out,"TURTLE");return out.toString();
  } finally {model.close();}
 }
 @Override public String composeTurtle(List<String> turtleDocuments) {
  Model combined=ModelFactory.createDefaultModel();
  try {
   for(String turtle:turtleDocuments) {
    if(turtle==null||turtle.isBlank())continue;
    Model part=ModelFactory.createDefaultModel();
    try {
     RDFDataMgr.read(part,new ByteArrayInputStream(turtle.getBytes(StandardCharsets.UTF_8)),Lang.TURTLE);
     combined.add(part);
     part.getNsPrefixMap().forEach((prefix,uri)->{
      String existing=combined.getNsPrefixURI(prefix);
      if(existing==null||existing.equals(uri))combined.setNsPrefix(prefix,uri);
     });
    } finally {part.close();}
   }
   StringWriter out=new StringWriter();
   RDFDataMgr.write(out,combined,Lang.TURTLE);
   return out.toString();
  } finally {combined.close();}
 }
 @Override public OntologyModel importTurtle(OntologyDefinition ontology,String turtle){
  Model rdf=ModelFactory.createDefaultModel();
  try {
   RDFDataMgr.read(rdf,new ByteArrayInputStream(turtle.getBytes(StandardCharsets.UTF_8)),Lang.TURTLE);
   Map<String,Resource> classes=new LinkedHashMap<>();
   rdf.listResourcesWithProperty(RDF.type,OWL.Class).forEachRemaining(r->classes.put(r.getURI(),r));
   rdf.listResourcesWithProperty(RDF.type,RDFS.Class).forEachRemaining(r->classes.put(r.getURI(),r));
   rdf.listResourcesWithProperty(RDF.type,OWL.ObjectProperty).forEachRemaining(p->{
    Statement d=rdf.getProperty(p,RDFS.domain),r=rdf.getProperty(p,RDFS.range);
    if(d!=null&&d.getObject().isURIResource())classes.putIfAbsent(d.getResource().getURI(),d.getResource());
    if(r!=null&&r.getObject().isURIResource())classes.putIfAbsent(r.getResource().getURI(),r.getResource());
   });
   rdf.listResourcesWithProperty(RDF.type,OWL.DatatypeProperty).forEachRemaining(p->{
    Statement d=rdf.getProperty(p,RDFS.domain);
    if(d!=null&&d.getObject().isURIResource())classes.putIfAbsent(d.getResource().getURI(),d.getResource());
   });
   List<OntologyClass> uomClasses=new ArrayList<>();
   for(var entry:classes.entrySet()){
    Resource r=entry.getValue(); Statement sup=rdf.getProperty(r,RDFS.subClassOf);
    String superUri=sup!=null&&sup.getObject().isURIResource()&&classes.containsKey(sup.getResource().getURI())?sup.getResource().getURI():null;
    uomClasses.add(new OntologyClass(localId(entry.getKey()),entry.getKey(),literal(rdf,r,RDFS.label,localId(entry.getKey())),literal(rdf,r,RDFS.comment,""),superUri));
   }
   List<OntologyProperty> props=new ArrayList<>();
   collectProperties(rdf,OWL.ObjectProperty,PropertyKind.OBJECT,props);
   collectProperties(rdf,OWL.DatatypeProperty,PropertyKind.DATATYPE,props);
   return new OntologyModel(uomClasses,props);
  } finally {rdf.close();}
 }
 private void collectProperties(Model rdf,Resource type,PropertyKind kind,List<OntologyProperty> target){
  rdf.listResourcesWithProperty(RDF.type,type).forEachRemaining(p->{
   Statement domain=rdf.getProperty(p,RDFS.domain),range=rdf.getProperty(p,RDFS.range);
   if(!p.isURIResource()||domain==null||range==null||!domain.getObject().isURIResource()||!range.getObject().isURIResource())return;
   String uri=p.getURI();
   Set<PropertyCharacteristic> characteristics = new LinkedHashSet<>();
   for (PropertyCharacteristic characteristic : PropertyCharacteristic.values()) {
    if (kind == PropertyKind.DATATYPE && characteristic != PropertyCharacteristic.FUNCTIONAL) continue;
    if (rdf.contains(p, RDF.type, rdf.createResource(characteristicUri(characteristic)))) characteristics.add(characteristic);
   }
   Statement inverse = rdf.getProperty(p, rdf.createProperty("http://www.w3.org/2002/07/owl#inverseOf"));
   String inverseUri = inverse != null && inverse.getObject().isURIResource() ? inverse.getResource().getURI() : null;
   target.add(new OntologyProperty(localId(uri),uri,literal(rdf,p,RDFS.label,localId(uri)),literal(rdf,p,RDFS.comment,""),kind,domain.getResource().getURI(),range.getResource().getURI(),characteristics,inverseUri));
  });
 }
 private String characteristicUri(PropertyCharacteristic characteristic) {
  String local = switch (characteristic) {
   case FUNCTIONAL -> "FunctionalProperty";
   case INVERSE_FUNCTIONAL -> "InverseFunctionalProperty";
   case TRANSITIVE -> "TransitiveProperty";
   case SYMMETRIC -> "SymmetricProperty";
   case ASYMMETRIC -> "AsymmetricProperty";
   case REFLEXIVE -> "ReflexiveProperty";
   case IRREFLEXIVE -> "IrreflexiveProperty";
  };
  return "http://www.w3.org/2002/07/owl#" + local;
 }
 private String literal(Model m,Resource s,org.apache.jena.rdf.model.Property p,String fallback){Statement st=m.getProperty(s,p);return st!=null&&st.getObject().isLiteral()?st.getString():fallback;}
 private String localId(String uri){String id=uri.replaceAll(".*[/#:]", "").replaceAll("[^A-Za-z0-9_-]", "_");return id.isBlank()?UUID.randomUUID().toString():id;}
}
