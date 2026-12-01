package com.cicc.platform.library.domain.model.valueobjects;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kinds of resource. Documento, Video and Enlace, plus the thematic modules of the menu, whose
 * key is the kind and whose name is shown instead (MODULES in hub/catalog.py).
 */
public final class ResourceKinds {
    public static final String DOCUMENT = "Documento";
    public static final String VIDEO = "Video";
    public static final String LINK = "Enlace";
    public static final int MAX_LENGTH = 20;

    public static final Map<String, String> MODULES;

    static {
        var modules = new LinkedHashMap<String, String>();
        modules.put("knowledge", "Conocimiento del área");
        modules.put("environment", "Ambiente de certificación");
        modules.put("mainframe", "Mainframe");
        modules.put("distributed", "Distribuido");
        modules.put("lifecycle", "Ciclo de vida y pruebas");
        modules.put("tools", "Herramientas QA / ClearQuest");
        modules.put("procedures", "Procedimientos de certificación");
        modules.put("incidents", "Incidentes y soluciones");
        modules.put("glossary", "Glosario");
        MODULES = Map.copyOf(modules);
    }

    private ResourceKinds() {
    }

    /**
     * Name to show for a kind: the module name, or the kind itself.
     */
    public static String displayName(String kind) {
        return MODULES.getOrDefault(kind, kind);
    }
}
