package dev.mmcrextra.integration;
/** Consumer demand supplied through the original network, without AE dependencies. */
public interface ResourceDemand { void request(net.minecraft.resources.ResourceLocation key,long amount); }
