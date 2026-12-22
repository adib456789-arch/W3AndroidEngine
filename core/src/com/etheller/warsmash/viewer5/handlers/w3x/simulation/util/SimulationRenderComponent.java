package com.etheller.warsmash.viewer5.handlers.w3x.simulation.util;

public interface SimulationRenderComponent {
	SimulationRenderComponent DO_NOTHING = new SimulationRenderComponent() {
		@Override
		public void remove() {
		}

		@Override
		public boolean isOver() {
			return true;
		}
	};

	void remove();

	/** Whether nothing of it is left to show or to end, so that what keeps it to pass calls on can let it go. */
	default boolean isOver() {
		return false;
	}
}
