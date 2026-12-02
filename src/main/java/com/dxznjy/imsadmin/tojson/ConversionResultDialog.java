package com.dxznjy.imsadmin.tojson;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextArea;
import org.jetbrains.annotations.Nullable;

import javax.swing.Action;
import javax.swing.JComponent;
import java.awt.datatransfer.StringSelection;

final class ConversionResultDialog extends DialogWrapper {
    private final String json;
    private final JBTextArea textArea;

    private ConversionResultDialog(Project project, String className, JsonOutputFormat format, String json) {
        super(project);
        this.json = json;
        this.textArea = new JBTextArea(json);
        textArea.setEditable(false);
        textArea.setLineWrap(false);
        textArea.setCaretPosition(0);
        setTitle(className + " - " + format.displayName);
        setOKButtonText("再次复制");
        init();
    }

    static void show(Project project, String className, JsonOutputFormat format, String json) {
        new ConversionResultDialog(project, className, format, json).show();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JBScrollPane scrollPane = new JBScrollPane(textArea);
        scrollPane.setPreferredSize(new java.awt.Dimension(800, 600));
        return scrollPane;
    }

    @Override
    protected void doOKAction() {
        com.intellij.openapi.ide.CopyPasteManager.getInstance().setContents(new StringSelection(json));
        super.doOKAction();
    }

    @Override
    protected Action @Nullable [] createActions() {
        return new Action[]{getOKAction(), getCancelAction()};
    }
}
