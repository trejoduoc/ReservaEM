package com.sebatrejo.resem.build;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@DisableCachingByDefault(because = "This task summarizes the generated Android JVM coverage report.")
public abstract class AndroidLogicCoverageTask extends DefaultTask {
    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getReport();

    @TaskAction
    public void summarize() throws Exception {
        Element root = readReport(getReport().get().getAsFile());
        Map<String, Counter> totals = new HashMap<>();
        int matchedClasses = 0;

        for (int packageIndex = 0; packageIndex < root.getChildNodes().getLength(); packageIndex++) {
            Node packageNode = root.getChildNodes().item(packageIndex);
            if (!(packageNode instanceof Element packageElement)
                    || !"package".equals(packageElement.getTagName())) continue;

            String packageName = packageElement.getAttribute("name");
            for (int classIndex = 0; classIndex < packageElement.getChildNodes().getLength(); classIndex++) {
                Node classNode = packageElement.getChildNodes().item(classIndex);
                if (!(classNode instanceof Element classElement)
                        || !"class".equals(classElement.getTagName())
                        || !isTargetClass(packageName, classElement.getAttribute("name"))) continue;

                matchedClasses++;
                addClassCounters(classElement, totals);
            }
        }

        if (matchedClasses == 0) {
            throw new IllegalStateException("No Android ViewModel or Repository classes found in the coverage report.");
        }

        getLogger().lifecycle("Android ViewModel/Repository classes: {}", matchedClasses);
        print("Android ViewModel/Repository lines", requireCounter(totals, "LINE"));
        print("Android ViewModel/Repository branches", requireCounter(totals, "BRANCH"));
    }

    private Element readReport(File report) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(report).getDocumentElement();
    }

    private boolean isTargetClass(String packageName, String className) {
        String simpleName = className.substring(className.lastIndexOf('/') + 1);
        return packageName.equals("com/sebatrejo/resem/ui/viewmodel") || simpleName.endsWith("Repository");
    }

    private void addClassCounters(Element classElement, Map<String, Counter> totals) {
        for (int index = 0; index < classElement.getChildNodes().getLength(); index++) {
            Node node = classElement.getChildNodes().item(index);
            if (!(node instanceof Element counterElement) || !"counter".equals(counterElement.getTagName())) continue;

            String type = counterElement.getAttribute("type");
            Counter current = totals.getOrDefault(type, new Counter(0, 0));
            totals.put(type, new Counter(
                    current.covered() + Long.parseLong(counterElement.getAttribute("covered")),
                    current.missed() + Long.parseLong(counterElement.getAttribute("missed"))
            ));
        }
    }

    private Counter requireCounter(Map<String, Counter> counters, String type) {
        Counter counter = counters.get(type);
        if (counter == null) throw new IllegalStateException("No " + type + " counter in the coverage report.");
        return counter;
    }

    private void print(String label, Counter counter) {
        long total = counter.covered() + counter.missed();
        double percentage = total == 0 ? 0 : counter.covered() * 100.0 / total;
        getLogger().lifecycle("{}: {}% ({}/{})", label,
                String.format(Locale.ROOT, "%.2f", percentage), counter.covered(), total);
    }

    private record Counter(long covered, long missed) {
    }
}