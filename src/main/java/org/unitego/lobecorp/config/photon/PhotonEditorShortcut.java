package org.unitego.lobecorp.config.photon;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public enum PhotonEditorShortcut {
	FIT_SELECTED("fit_selected", "F"),
	FIT_ALL("fit_all", "HOME"),
	STEP_BACK("step_back", "LEFT"),
	STEP_FORWARD("step_forward", "RIGHT"),
	STEP_BACK_LARGE("step_back_large", "SHIFT+LEFT"),
	STEP_FORWARD_LARGE("step_forward_large", "SHIFT+RIGHT"),
	DUPLICATE("duplicate", "CTRL+D"),
	MOVE("move", "G"),
	SCALE("scale", "S"),
	RANGE_IN("range_in", "I"),
	RANGE_OUT("range_out", "O"),
	RANGE_LOOP("range_loop", "L"),
	SOLO("solo", "SHIFT+H", Scope.STATE, false),
	CANCEL("cancel", "ESCAPE", Scope.STATE, true);

	private final String id;
	private final String chord;
	private final Scope scope;
	private final boolean requiresDrag;

	private PhotonEditorShortcut(String id, String chord) {
		this(id, chord, Scope.TIMELINE, false);
	}

	private PhotonEditorShortcut(String id, String chord, Scope scope, boolean requiresDrag) {
		this.id = id;
		this.chord = chord;
		this.scope = scope;
		this.requiresDrag = requiresDrag;
	}

	public static Map<String, String> defaultKeys() {
		return Arrays.stream(values()).collect(Collectors.toUnmodifiableMap(PhotonEditorShortcut::id, PhotonEditorShortcut::chord));
	}

	public String id() {
		return id;
	}

	public String chord() {
		return chord;
	}

	public Scope scope() {
		return scope;
	}

	public boolean requiresDrag() {
		return requiresDrag;
	}

	public enum Scope {
		TIMELINE,
		STATE
	}
}
