package com.example.osgicontainer.json;

import com.example.osgicontainer.model.ArtifactCoordinate;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

public final class ArtifactCoordinateDeserializer extends JsonDeserializer<ArtifactCoordinate> {

    @Override
    public ArtifactCoordinate deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_STRING) {
            return ArtifactCoordinate.parse(parser.getValueAsString());
        }

        JsonNode node = parser.getCodec().readTree(parser);
        return new ArtifactCoordinate(
                text(node, "groupId"),
                text(node, "artifactId"),
                text(node, "version"),
                nullableText(node, "classifier"),
                nullableText(node, "extension"));
    }

    private static String text(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.asText().isBlank()) {
            throw new IllegalArgumentException("Artifact field '" + fieldName + "' must not be blank");
        }
        return field.asText();
    }

    private static String nullableText(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        return field == null || field.isNull() ? null : field.asText();
    }
}
