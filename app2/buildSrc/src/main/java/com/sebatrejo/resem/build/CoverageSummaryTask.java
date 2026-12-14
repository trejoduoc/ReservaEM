package com.sebatrejo.resem.build;

import org.gradle.api.DefaultTask;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.work.DisableCachingByDefault;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.gradle.api.tasks.TaskAction;

@DisableCachingByDefault(because = "This task only summarizes generated coverage reports.")
public abstract class CoverageSummaryTask extends DefaultTask {
    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getAndroidUnitReport();

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getAndroidInstrumentedReport();

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getBackendReport();

    @TaskAction
    public void summarize() throws Exception {
        Map<String, Counter> androidUnit = readCounters(getAndroidUnitReport().get().getAsFile());
        Map<String, Counter> androidInstrumented = readCounters(getAndroidInstrumentedReport().get().getAsFile());
        Map<String, Counter> backend = readCounters(getBackendReport().get().getAsFile());

        print("Android unit", androidUnit);
        print("Android instrumented", androidInstrumented);
        print("Backend", backend);
        print("Weighted Android unit + backend", merge(androidUnit, backend));
    }

    private Map<String, Counter> readCounters(java.io.File report) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);

        Element root = factory.newDocumentBuilder().parse(report).getDocumentElement();
        Map<String, Counter> counters = new HashMap<>();
        for (int index = 0; index < root.getChildNodes().getLength(); index++) {
            Node node = root.getChildNodes().item(index);
            if (!(node instanceof Element element) || !"counter".equals(element.getTagName())) continue;
            counters.put(element.getAttribute("type"), new Counter(
                    Long.parseLong(element.getAttribute("covered")),
                    Long.parseLong(element.getAttribute("missed"))
            ));
        }
        return counters;
    }

    private void print(String label, Map<String, Counter> counters) {
        print(label + " lines", requireCounter(counters, "LINE"));
        print(label + " branches", requireCounter(counters, "BRANCH"));
    }

    private void print(String label, Counter counter) {
        long total = counter.covered() + counter.missed();
        double percentage = total == 0 ? 0 : counter.covered() * 100.0 / total;
        getLogger().lifecycle("{}: {}% ({}/{})", label,
                String.format(Locale.ROOT, "%.1f", percentage), counter.covered(), total);
    }

    private Counter requireCounter(Map<String, Counter> counters, String type) {
        Counter counter = counters.get(type);
        if (counter == null) throw new IllegalStateException("No " + type + " counter in coverage report.");
        return counter;
    }

    private Map<String, Counter> merge(Map<String, Counter> first, Map<String, Counter> second) {
        Map<String, Counter> result = new HashMap<>();
        for (String type : new String[]{"LINE", "BRANCH"}) {
            Counter left = requireCounter(first, type);
            Counter right = requireCounter(second, type);
            result.put(type, new Counter(left.covered() + right.covered(), left.missed() + right.missed()));
        }
        return result;
    }

    private record Counter(long covered, long missed) {}
}