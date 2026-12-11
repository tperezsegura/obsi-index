package com.example.obsi.io;

import tools.jackson.databind.JsonNode;

public record ParsedInput(String calculationTime, JsonNode books) {
}
