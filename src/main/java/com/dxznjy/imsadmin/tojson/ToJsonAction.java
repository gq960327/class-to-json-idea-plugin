package com.dxznjy.imsadmin.tojson;

public final class ToJsonAction extends AbstractClassToJsonAction {
    public ToJsonAction() {
        super(JsonOutputFormat.EXAMPLE.actionText);
    }

    @Override
    JsonOutputFormat format() {
        return JsonOutputFormat.EXAMPLE;
    }
}
