package org.mycore.pica2mods.validation;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.xml.transform.stream.StreamSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Node;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSOutput;
import org.w3c.dom.ls.LSSerializer;

import name.dmaus.schxslt.Result;
import name.dmaus.schxslt.Schematron;
import name.dmaus.schxslt.SchematronException;
import name.dmaus.schxslt.adapter.SchXslt2;

public class ModsSchematronValidator {
    private static final Logger LOGGER = LoggerFactory.getLogger(ModsSchematronValidator.class);

    public static final String DEFAULT_SCHEMATRON_RESOURCE = "/xslt/validation/ubr_mods_validation.sch.xml";

    private String schematronResource;

    public ModsSchematronValidator(String schematronResource) {
        this.schematronResource = schematronResource;
    }

    public static void main(String[] args) {
        List<Path> sampleFiles = Arrays.<Path>asList(
            Paths.get("R:\\git\\mods_validation\\sample\\rosdok_ppn642329060.mods.xml"));
        //  Paths.get("R:\\git\\mods_validation\\sample\\simoni_1567.xml"),
        //  Paths.get("R:\\git\\mods_validation\\sample\\gvd_marika_2009.xml"));
        ModsSchematronValidator validator = new ModsSchematronValidator(DEFAULT_SCHEMATRON_RESOURCE);
        validator.run(sampleFiles);
    }

    private void run(List<Path> paths) {
        for (Path p : paths) {
            System.out.println(p.getFileName().toString());
            List<String> results = run(p);
            for (String r : results) {
                System.err.println(r);
            }
        }
    }

    public List<String> run(Node n) {
        DOMImplementationLS ls = (DOMImplementationLS) n.getOwnerDocument().getImplementation();
        LSSerializer serializer = ls.createLSSerializer();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        LSOutput out = ls.createLSOutput();
        out.setEncoding("UTF-8"); // landet so auch in der XML-Deklaration
        out.setByteStream(bos);
        serializer.write(n, out);

        StreamSource xmlSource = new StreamSource(new ByteArrayInputStream(bos.toByteArray()));
        return run(xmlSource);
    }

    public List<String> run(Path p) {
        try {
            StreamSource xmlSource = new StreamSource(Files.newBufferedReader(p));
            return run(xmlSource);
        } catch (IOException e) {
            LOGGER.error("Validation error", e);
            return Arrays.asList("Validaton error: " + e.getMessage());
        }
    }

    public List<String> run(StreamSource source) {
        try {
            StreamSource streamSource = new StreamSource(getClass().getResourceAsStream(schematronResource),
                schematronResource);
            Schematron schematron = new Schematron(new SchXslt2(), streamSource);
            Result result = schematron.validate(source);
            if (result.isValid()) {
                LOGGER.info("XML is valid!");
            } else {
                for (String s : result.getValidationMessages()) {
                    LOGGER.debug(s);
                }
                return result.getValidationMessages();
            }
        } catch (SchematronException e) {
            LOGGER.error("Error in Schematron processing", e);
            return Arrays.asList("Error in Schematron processing: " + e.getMessage());
        }
        return Collections.emptyList();
    }

}
