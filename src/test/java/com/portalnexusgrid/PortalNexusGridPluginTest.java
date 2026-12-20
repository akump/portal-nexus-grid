package com.portalnexusgrid;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class PortalNexusGridPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(PortalNexusGridPlugin.class);
		RuneLite.main(args);
	}
}
