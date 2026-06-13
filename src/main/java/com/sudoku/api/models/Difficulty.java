package com.sudoku.api.models;

public enum Difficulty {
	EASY(8),
	MEDIUM(57),
	HARD(65),
	EXPERT(70);

	private final int hiddenPercent;

	Difficulty(int hiddenPercent) {
		this.hiddenPercent = hiddenPercent;
	}

	public int getHiddenPercent() {
		return hiddenPercent;
	}
}
