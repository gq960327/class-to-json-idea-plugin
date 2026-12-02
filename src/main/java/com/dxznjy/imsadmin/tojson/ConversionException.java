package com.dxznjy.imsadmin.tojson;

/** An expected conversion failure, displayed without replacing clipboard content. */
final class ConversionException extends RuntimeException {
    ConversionException(String message) {
        super(message);
    }
}
