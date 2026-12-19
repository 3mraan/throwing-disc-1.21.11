package com.nick.throwingdisc.client;

import com.nick.throwingdisc.ThrowingDisc;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ThrowingDiscClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ThrowingDisc.THROWN_DISC_ENTITY, ThrownDiscRenderer::new);
	}
}
