package com.etheller.warsmash.input.touch;

/**
 * How much of the bottom of the screen the platform's on-screen keyboard covers. The game surface stays full screen
 * under the keyboard (it is neither resized nor panned), so text lines that sit low have to move up by themselves.
 */
public final class OnscreenKeyboard {
	private static volatile int coveredHeightPixels;
	private static volatile boolean physicalKeyboard;
	private static volatile boolean textFieldFocused;
	private static volatile Runnable textFieldFocusListener;

	private OnscreenKeyboard() {
	}

	/** Set by the platform when the keyboard opens, closes or changes height. */
	public static void setCoveredHeightPixels(final int pixels) {
		coveredHeightPixels = Math.max(0, pixels);
	}

	/** Set by the platform while a physical keyboard is connected: text boxes then need no on-screen keyboard. */
	public static void setPhysicalKeyboard(final boolean present) {
		physicalKeyboard = present;
	}

	/** Set by a text box while it has the keyboard focus: a keyboard that goes away with none focused is closed. */
	public static void setTextFieldFocused(final boolean focused) {
		final boolean changed = textFieldFocused != focused;
		textFieldFocused = focused;
		final Runnable listener = textFieldFocusListener;
		if (changed && (listener != null)) {
			listener.run();
		}
	}

	/** Called, from whichever thread a text box changes focus on, after the focus state changed; null removes it. */
	public static void setTextFieldFocusListener(final Runnable listener) {
		textFieldFocusListener = listener;
	}

	public static boolean isTextFieldFocused() {
		return textFieldFocused;
	}

	public static boolean isPhysicalKeyboard() {
		return physicalKeyboard;
	}

	public static int getCoveredHeightPixels() {
		return coveredHeightPixels;
	}
}
