package com.dxznjy.imsadmin.tojson;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiIdentifier;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

abstract class AbstractClassToJsonAction extends AnAction {

    AbstractClassToJsonAction(String text) {
        super(text);
    }

    abstract JsonOutputFormat format();

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        // update only resolves a class, never walks its type graph.
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        event.getPresentation().setVisible(false);
        event.getPresentation().setEnabled(false);
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        PsiFile file = event.getData(CommonDataKeys.PSI_FILE);
        if (project == null || editor == null || !(file instanceof PsiJavaFile)
                || !findTargetClass(file, editor).isPresent()) {
            return;
        }
        VirtualFile virtualFile = file.getVirtualFile();
        if (virtualFile == null || !virtualFile.isInLocalFileSystem()
                || !ProjectRootManager.getInstance(project).getFileIndex().isInSourceContent(virtualFile)) {
            return;
        }
        event.getPresentation().setVisible(true);
        event.getPresentation().setEnabled(true);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        PsiFile file = event.getData(CommonDataKeys.PSI_FILE);
        if (project == null || editor == null || !(file instanceof PsiJavaFile)) {
            return;
        }
        findTargetClass(file, editor).ifPresent(psiClass ->
                ClassToJsonService.convert(project, psiClass, format(), editor.getContentComponent()));
    }

    private java.util.Optional<PsiClass> findTargetClass(PsiFile file, Editor editor) {
        int offset = editor.getCaretModel().getOffset();
        PsiElement element = file.findElementAt(offset);
        if (element == null && offset > 0) {
            // At the end of an identifier findElementAt can return its following token.
            element = file.findElementAt(offset - 1);
        }
        if (!(element instanceof PsiIdentifier)) {
            return java.util.Optional.empty();
        }
        PsiElement parent = element.getParent();
        if (parent instanceof PsiClass && ((PsiClass) parent).getNameIdentifier() == element) {
            return supportedClass((PsiClass) parent);
        }
        if (parent instanceof PsiField && ((PsiField) parent).getNameIdentifier() == element) {
            return supportedClass(PsiTreeUtil.getParentOfType(parent, PsiClass.class));
        }
        return java.util.Optional.empty();
    }

    private java.util.Optional<PsiClass> supportedClass(@Nullable PsiClass psiClass) {
        if (psiClass == null || psiClass.getQualifiedName() == null
                || psiClass.isInterface() || psiClass.isEnum() || psiClass.isAnnotationType()
                || psiClass instanceof com.intellij.psi.PsiAnonymousClass
                || PsiUtil.isLocalOrAnonymousClass(psiClass) || psiClass.isRecord()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(psiClass);
    }
}
