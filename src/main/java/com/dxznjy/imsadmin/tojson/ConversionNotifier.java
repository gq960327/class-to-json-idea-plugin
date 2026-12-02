package com.dxznjy.imsadmin.tojson;

import com.intellij.notification.Notification;
import com.intellij.notification.NotificationAction;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.popup.Balloon;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.ui.awt.RelativePoint;
import org.jetbrains.annotations.NotNull;
import javax.swing.JComponent;
import java.awt.datatransfer.StringSelection;

final class ConversionNotifier {
    private static final String GROUP_ID = "Class to JSON";
    private static final int AUTO_DISMISS_MILLIS = 2000;

    private ConversionNotifier() {
    }

    static void success(Project project, String className, JsonOutputFormat format, String json, JComponent editorComponent) {
        CopyPasteManager.getInstance().setContents(new StringSelection(json));
        Notification notification = NotificationGroupManager.getInstance()
                .getNotificationGroup(GROUP_ID)
                .createNotification("Class to JSON", "已复制 " + className + " 的" + format.displayName,
                        NotificationType.INFORMATION);
        notification.addAction(new NotificationAction("查看完整结果") {
            @Override
            public void actionPerformed(@NotNull AnActionEvent event, @NotNull Notification notification) {
                ConversionResultDialog.show(project, className, format, json);
                notification.expire();
            }
        });
        notification.notify(project);
        // The editor balloon disappears after two seconds. The notification entry stays
        // available so the complete result and its Copy action remain accessible.
        if (editorComponent.isShowing()) {
            Balloon balloon = JBPopupFactory.getInstance()
                    .createHtmlTextBalloonBuilder(StringUtil.escapeXmlEntities("已复制 " + className + " 的" + format.displayName),
                            com.intellij.openapi.ui.MessageType.INFO, null)
                    .setFadeoutTime(AUTO_DISMISS_MILLIS)
                    .createBalloon();
            balloon.show(RelativePoint.getNorthEastOf(editorComponent), Balloon.Position.below);
        }
    }

    static void failure(Project project, String message) {
        NotificationGroupManager.getInstance().getNotificationGroup(GROUP_ID)
                .createNotification("Class to JSON", message, NotificationType.ERROR)
                .notify(project);
    }
}
