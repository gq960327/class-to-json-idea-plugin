package com.dxznjy.imsadmin.tojson;

enum JsonOutputFormat {
    EXAMPLE("To JSON", "示例 JSONC"),
    DETAILED("To JSON (Detailed)", "详细 JSON");

    final String actionText;
    final String displayName;

    JsonOutputFormat(String actionText, String displayName) {
        this.actionText = actionText;
        this.displayName = displayName;
    }
}
