package com.dxznjy.imsadmin.tojson;

import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import org.jetbrains.annotations.NotNull;

final class ClassToJsonService {
    private ClassToJsonService() {
    }

    static void convert(Project project, PsiClass psiClass, JsonOutputFormat format,
                        javax.swing.JComponent editorComponent) {
        ProgressManager.getInstance().run(new com.intellij.openapi.progress.Task.Backgroundable(
                project, "正在转换 " + psiClass.getName() + " 为 JSON", true) {
            private String result;
            private ConversionException conversionException;

            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                indicator.setIndeterminate(true);
                try {
                    result = ReadAction.nonBlocking(() ->
                            new JavaClassJsonConverter(indicator).convert(psiClass, format))
                            .executeSynchronously();
                } catch (ConversionException e) {
                    conversionException = e;
                } catch (RuntimeException e) {
                    com.intellij.openapi.diagnostic.Logger.getInstance(ClassToJsonService.class)
                            .warn("Class to JSON conversion failed", e);
                }
            }

            @Override
            public void onSuccess() {
                if (result != null) {
                    ConversionNotifier.success(project, psiClass.getName(), format, result, editorComponent);
                } else if (conversionException != null) {
                    ConversionNotifier.failure(project, conversionException.getMessage());
                } else {
                    ConversionNotifier.failure(project, "转换失败，请查看 IDE 日志");
                }
            }
        });
    }
}
