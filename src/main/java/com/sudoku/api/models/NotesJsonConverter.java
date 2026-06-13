package com.sudoku.api.models;

import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class NotesJsonConverter implements AttributeConverter<Map<String, Set<Integer>>, String> {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final TypeReference<Map<String, Set<Integer>>> TYPE = new TypeReference<>() {};

	@Override
	public String convertToDatabaseColumn(Map<String, Set<Integer>> attribute) {
		try {
			return MAPPER.writeValueAsString(attribute);
		} catch (JsonProcessingException e) {
			throw new IllegalArgumentException("Could not serialize notes", e);
		}
	}

	@Override
	public Map<String, Set<Integer>> convertToEntityAttribute(String dbData) {
		try {
			return MAPPER.readValue(dbData, TYPE);
		} catch (JsonProcessingException e) {
			throw new IllegalArgumentException("Could not deserialize notes", e);
		}
	}
}
