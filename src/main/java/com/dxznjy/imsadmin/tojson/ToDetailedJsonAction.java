package com.dxznjy.imsadmin.tojson;

public final class ToDetailedJsonAction extends AbstractClassToJsonAction {
    public ToDetailedJsonAction() {
        super(JsonOutputFormat.DETAILED.actionText);
    }

    @Override
    JsonOutputFormat format() {
        return JsonOutputFormat.DETAILED;
    }
}
