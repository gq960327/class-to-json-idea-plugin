package com.dxznjy.imsadmin.tojson;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;

public class ClassToJsonActionTest extends com.intellij.testFramework.fixtures.BasePlatformTestCase {
    public void testClassNameAndFieldNameButNotMethodName() {
        myFixture.configureByText("Sample.java", """
                package sample;
                public class Sample {
                    private String name;
                    public void method() { String local = name; }
                }
                """);
        assertTrue(updateAt("Sample").isVisible());
        assertTrue(updateAt("name").isVisible());
        assertFalse(updateAt("method").isVisible());
        assertFalse(updateAt("local").isVisible());
    }

    public void testEnumsAreSupportedButOtherUnsupportedTypesAreHidden() {
        myFixture.configureByText("Example.java", "public enum Example { A }");
        assertTrue(updateAt("Example").isVisible());
        myFixture.configureByText("Record.java", "public record Record(String name) {}");
        assertFalse(updateAt("Record").isVisible());
        myFixture.configureByText("Contract.java", "public interface Contract {}");
        assertFalse(updateAt("Contract").isVisible());
    }

    private Presentation updateAt(String identifier) {
        int offset = myFixture.getEditor().getDocument().getText().indexOf(identifier);
        assertTrue(identifier + " not found", offset >= 0);
        myFixture.getEditor().getCaretModel().moveToOffset(offset + 1);
        Presentation presentation = new Presentation();
        ToJsonAction action = new ToJsonAction();
        DataContext context = SimpleDataContext.builder()
                .add(CommonDataKeys.PROJECT, getProject())
                .add(CommonDataKeys.EDITOR, myFixture.getEditor())
                .add(CommonDataKeys.PSI_FILE, myFixture.getFile())
                .build();
        AnActionEvent event = new AnActionEvent(null, context, "EditorPopupMenu",
                presentation, com.intellij.openapi.actionSystem.ActionManager.getInstance(), 0);
        action.update(event);
        return presentation;
    }
}
