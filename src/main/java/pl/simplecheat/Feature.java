package pl.simplecheat;

import net.minecraft.client.MinecraftClient;

/** Pojedynczy modul (funkcja), ktory mozna wlaczyc/wylaczyc z menu. */
public abstract class Feature {

	public enum Category {
		COMBAT("Combat", "Fighting helpers"),
		MOVEMENT("Movement", "Move faster and further"),
		PLAYER("Player", "Quality of life"),
		VISUALS("Visuals", "See more of the world"),
		CLIENT("Client", "Interface settings");

		public final String label;
		public final String description;

		Category(String label, String description) {
			this.label = label;
			this.description = description;
		}
	}

	public final String name;
	public final String description;
	public final Category category;

	/** 0..1, plynnie rosnie po wlaczeniu (uzywane przez HUD i menu). */
	public float anim = 0f;
	/** 0..1, podswietlenie po najechaniu myszka w menu. */
	public float hover = 0f;

	private boolean enabled = false;

	protected Feature(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void setEnabled(boolean value) {
		if (value == enabled) {
			return;
		}
		enabled = value;
		if (value) {
			onEnable();
		} else {
			onDisable();
		}
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Wywolywane co tick, tylko gdy modul jest wlaczony i gracz jest w swiecie. */
	public void onTick(MinecraftClient mc) {
	}
}
