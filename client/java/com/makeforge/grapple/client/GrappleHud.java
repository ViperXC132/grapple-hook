package com.makeforge.grapple.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small aim brackets around the crosshair. Pure fills, so it stays VulkanMod-safe. */
public final class GrappleHud {
	private static final int ACCENT = 0xFF5CE1C8;
	private static final int BLOCKED = 0xFFE5675F;
	private static final int SHADOW = 0x90000000;

	private GrappleHud() {
	}

	public static void draw(GuiGraphicsExtractor graphics) {
		ClientRopes.Aim aim = ClientRopes.aim();

		if (aim == ClientRopes.Aim.NONE) {
			return;
		}

		int cx = graphics.guiWidth() / 2;
		int cy = graphics.guiHeight() / 2;

		switch (aim) {
			case IN_RANGE -> brackets(graphics, cx, cy, 8);
			case ATTACHED -> {
				brackets(graphics, cx, cy, 6);
				bar(graphics, cx - 4, cy + 9, 8, ACCENT);
			}
			default -> bar(graphics, cx - 3, cy + 9, 6, BLOCKED);
		}
	}

	private static void brackets(GuiGraphicsExtractor graphics, int cx, int cy, int r) {
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sy = -1; sy <= 1; sy += 2) {
				int x = cx + sx * r;
				int y = cy + sy * r;
				bar(graphics, Math.min(x, x - sx * 3), y, 4, ACCENT);
				graphics.fill(x, Math.min(y, y - sy * 3), x + 1, Math.max(y, y - sy * 3) + 1, ACCENT);
			}
		}
	}

	private static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, int color) {
		graphics.fill(x, y + 1, x + width, y + 2, SHADOW);
		graphics.fill(x, y, x + width, y + 1, color);
	}
}
