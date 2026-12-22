package io.ostudio.ontology.engine;

import org.apache.jena.query.Dataset;
import org.apache.jena.tdb2.TDB2Factory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Tdb2Configuration {
 @Bean(destroyMethod="close")
 Dataset ontologyDataset(@Value("${ostudio.storage.tdb2.location:./data/tdb2}") String location){return TDB2Factory.connectDataset(location);}
}
