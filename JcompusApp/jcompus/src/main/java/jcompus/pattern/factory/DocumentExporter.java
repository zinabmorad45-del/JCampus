package jcompus.pattern.factory;

import jcompus.exception.JcompusException;
import java.io.File;

public interface DocumentExporter {
    File exporter(Object donnees, String cheminDestination) throws JcompusException;
}