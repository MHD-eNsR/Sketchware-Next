package sketchware.plus.ai.mcp;

import com.besome.sketch.beans.HistoryViewBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import a.a.a.Ox;
import a.a.a.cC;
import a.a.a.eC;
import a.a.a.jC;
import a.a.a.yq;
import sketchware.plus.SketchApplication;
import sketchware.plus.managers.inject.InjectRootLayoutManager;
import sketchware.plus.tools.ViewBeanParser;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.relativelayout.CircularDependencyDetector;

/**
 * The Design screen's direct XML editor: the layout XML is generated straight from the view
 * beans with the Ox generator (AppCompat wrappers excluded, exactly like
 * DesignActivity#toViewCodeEditor), and edited XML is parsed back into view beans the same way
 * ViewCodeEditorActivity does when it exits with edited content.
 */
final class McpDirectXmlTools {

    private McpDirectXmlTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject read = McpProjectTools.def("direct_xml_read",
                "Direct XML editor: return the layout XML generated straight from the project's view beans, "
                        + "with the same generator and settings the Design screen's XML editor uses.");
        McpProjectTools.prop(read, "xml_name", "string", "layout file, e.g. main.xml");
        McpProjectTools.require(read, "xml_name");
        out.add(read);

        JsonObject write = McpProjectTools.def("direct_xml_write",
                "Direct XML editor: parse edited layout XML back into the project's view tree, the way the XML editor "
                        + "saves. Rejects circular dependencies and keeps the undo history the editor keeps.");
        McpProjectTools.prop(write, "xml_name", "string", "layout file, e.g. main.xml");
        McpProjectTools.prop(write, "content", "string", "complete layout XML to apply");
        McpProjectTools.require(write, "xml_name", "content");
        out.add(write);

        return out;
    }

    static boolean handles(String name) {
        return "direct_xml_read".equals(name) || "direct_xml_write".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if ("direct_xml_read".equals(name)) return read(scId, args);
            return write(scId, args);
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    private static McpProjectTools.Result read(String scId, JsonObject args) {
        String xmlName = McpProjectTools.str(args, "xml_name", "");
        if (xmlName.isEmpty()) return McpProjectTools.fail("Missing 'xml_name'");
        McpProjectTools.ensureProject(scId);

        ProjectFileBean projectFile = projectFile(scId, xmlName);
        if (projectFile == null) return McpProjectTools.fail("No layout named '" + xmlName + "' in this project");

        eC projectDataManager = jC.a(scId);
        ArrayList<ViewBean> viewBeans;
        ViewBean viewFab;
        synchronized (projectDataManager) {
            viewBeans = projectDataManager.d(projectFile.getXmlName());
            viewFab = projectDataManager.h(projectFile.getXmlName());
        }

        Ox xmlGenerator = new Ox(new yq(SketchApplication.getContext(), scId).N, projectFile);
        xmlGenerator.setExcludeAppCompat(true);
        xmlGenerator.a(eC.a(viewBeans), viewFab);
        String content = xmlGenerator.b();

        JsonObject out = new JsonObject();
        out.addProperty("xml_name", projectFile.getXmlName());
        out.addProperty("content", content);
        return McpProjectTools.ok(out.toString(), "Generated layout XML for " + projectFile.getXmlName());
    }

    private static McpProjectTools.Result write(String scId, JsonObject args) {
        String xmlName = McpProjectTools.str(args, "xml_name", "");
        String content = McpProjectTools.str(args, "content", "");
        if (xmlName.isEmpty()) return McpProjectTools.fail("Missing 'xml_name'");
        if (content.trim().isEmpty()) return McpProjectTools.fail("Missing 'content'");
        McpProjectTools.ensureProject(scId);

        ProjectFileBean projectFile = projectFile(scId, xmlName);
        if (projectFile == null) return McpProjectTools.fail("No layout named '" + xmlName + "' in this project");
        String fileName = projectFile.getXmlName();

        ArrayList<ViewBean> parsedLayout;
        android.util.Pair<String, java.util.Map<String, String>> root;
        try {
            ViewBeanParser parser = new ViewBeanParser(content);
            parser.setSkipRoot(true);
            parsedLayout = parser.parse();
            root = parser.getRootAttributes();
        } catch (Exception e) {
            return McpProjectTools.fail("The layout XML could not be parsed: " + e.getMessage());
        }
        if (parsedLayout == null) return McpProjectTools.fail("The layout XML produced no views");

        for (ViewBean viewBean : parsedLayout) {
            CircularDependencyDetector detector = new CircularDependencyDetector(parsedLayout, viewBean);
            for (String attr : viewBean.parentAttributes.keySet()) {
                String targetId = viewBean.parentAttributes.get(attr);
                if (!detector.isLegalAttribute(targetId, attr)) {
                    return McpProjectTools.fail("Circular dependency in \"" + viewBean.name
                            + "\" through " + attr + " -> " + targetId);
                }
            }
        }

        List<McpLog.FileSnapshot> snaps = snapshotProjectData(scId);

        new InjectRootLayoutManager(scId).set(fileName, InjectRootLayoutManager.toRoot(root));
        HistoryViewBean history = new HistoryViewBean();
        history.actionOverride(parsedLayout, jC.a(scId).d(fileName));
        cC cc = cC.c(scId);
        if (!cc.c.containsKey(fileName)) {
            cc.e(fileName);
        }
        cc.a(fileName);
        cc.a(fileName, history);
        jC.a(scId).c.put(fileName, parsedLayout);

        JsonArray names = new JsonArray();
        for (ViewBean bean : parsedLayout) names.add(bean.id);

        JsonObject out = new JsonObject();
        out.addProperty("xml_name", fileName);
        out.addProperty("view_count", parsedLayout.size());
        out.add("view_ids", names);
        return McpProjectTools.ok(out.toString(), "Applied direct XML edit to " + fileName, snaps);
    }

    private static ProjectFileBean projectFile(String scId, String xmlName) {
        String wanted = xmlName.endsWith(".xml") ? xmlName : xmlName + ".xml";
        if (jC.b(scId) == null) return null;
        if (jC.b(scId).b() != null) {
            for (ProjectFileBean bean : jC.b(scId).b()) {
                if (bean.getXmlName().equalsIgnoreCase(wanted)) return bean;
            }
        }
        if (jC.b(scId).c() != null) {
            for (ProjectFileBean bean : jC.b(scId).c()) {
                if (bean.getXmlName().equalsIgnoreCase(wanted)) return bean;
            }
        }
        return null;
    }

    /** The view tree is persisted in the project's data folder; snapshot the files in it. */
    private static List<McpLog.FileSnapshot> snapshotProjectData(String scId) {
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        File dir = new File(McpProjectTools.dataDir(scId));
        File[] files = dir.listFiles();
        if (files == null) return snaps;
        for (File file : files) {
            if (file.isFile() && file.length() < 4 * 1024 * 1024) {
                snaps.add(McpLog.captureSnapshot(file));
            }
        }
        return snaps;
    }
}
