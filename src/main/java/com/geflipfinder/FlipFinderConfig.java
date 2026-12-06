package com.geflipfinder;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(FlipFinderConfig.GROUP)
public interface FlipFinderConfig extends Config
{
	String GROUP = "geflipfinder";

	@ConfigItem(
		keyName = "fetchWikiPrices",
		name = "Fetch live prices",
		description = "Download real-time prices from the OSRS Wiki (prices.runescape.wiki) every minute. The panel stays empty while this is off.",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		position = 0
	)
	default boolean fetchWikiPrices()
	{
		return false;
	}

	@ConfigSection(
		name = "Filters",
		description = "Which flips to show",
		position = 1
	)
	String filters = "filters";

	@ConfigItem(
		keyName = "budget",
		name = "Budget per item (gp)",
		description = "Cash you are willing to tie up in one item",
		section = filters,
		position = 1
	)
	default int budget()
	{
		return 10_000_000;
	}

	@ConfigItem(
		keyName = "sortOrder",
		name = "Sort by",
		description = "How to rank flips",
		section = filters,
		position = 2
	)
	default SortOrder sortOrder()
	{
		return SortOrder.PROFIT;
	}

	@ConfigItem(
		keyName = "minVolume",
		name = "Min volume (1h)",
		description = "Skip items with fewer trades than this in the last hour",
		section = filters,
		position = 3
	)
	default int minVolume()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "maxPrice",
		name = "Max buy price (gp)",
		description = "Skip items costing more than this. 0 means no limit.",
		section = filters,
		position = 4
	)
	default int maxPrice()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "minMargin",
		name = "Min margin (gp)",
		description = "Minimum profit per item after GE tax",
		section = filters,
		position = 5
	)
	default int minMargin()
	{
		return 1;
	}

	@ConfigItem(
		keyName = "f2pOnly",
		name = "Free-to-play only",
		description = "Only show items tradeable on free-to-play worlds",
		section = filters,
		position = 6
	)
	default boolean f2pOnly()
	{
		return false;
	}

	@Range(min = 1, max = 1440)
	@ConfigItem(
		keyName = "maxAgeMinutes",
		name = "Max price age (min)",
		description = "Skip items whose latest trade is older than this",
		section = filters,
		position = 7
	)
	default int maxAgeMinutes()
	{
		return 30;
	}

	@Range(min = 1, max = 100)
	@ConfigItem(
		keyName = "maxSpikePercent",
		name = "Max spike (%)",
		description = "Skip items whose latest price is more than this far from the 1h average (likely a one-off spike)",
		section = filters,
		position = 8
	)
	default int maxSpikePercent()
	{
		return 15;
	}

	@Range(min = 1, max = 100)
	@ConfigItem(
		keyName = "fillSharePercent",
		name = "Fill share (%)",
		description = "A guess: the share of hourly volume you can capture. Used to estimate quantity and profit.",
		section = filters,
		position = 9
	)
	default int fillSharePercent()
	{
		return 10;
	}

	@Range(min = 5, max = 200)
	@ConfigItem(
		keyName = "maxResults",
		name = "Rows shown",
		description = "How many flips to list in the panel",
		section = filters,
		position = 10
	)
	default int maxResults()
	{
		return 40;
	}
}
