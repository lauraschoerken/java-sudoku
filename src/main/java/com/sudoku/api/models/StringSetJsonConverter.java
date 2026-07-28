package com.sudoku.api.models;

import java.util.Set;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class StringSetJsonConverter implements AttributeConverter<Set<String>, String> {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final TypeReference<Set<String>> TYPE = new TypeReference<>() {};

	@Override
	public String convertToDatabaseColumn(Set<String> attribute) {
		try {
			return MAPPER.writeValueAsString(attribute == null ? Set.of() : attribute);
		} catch (JsonProcessingException e) {
			throw new IllegalArgumentException("Could not serialize cell markers", e);
		}
	}

	@Override
	public Set<String> convertToEntityAttribute(String dbData) {
		if (dbData == null || dbData.isBlank()) return new java.util.HashSet<>();
		try {
			return MAPPER.readValue(dbData, TYPE);
		} catch (JsonProcessingException e) {
			throw new IllegalArgumentException("Could not deserialize cell markers", e);
		}
	}
}
