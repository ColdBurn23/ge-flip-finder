package com.geflipfinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ranks flips. Pure logic with no RuneLite dependencies, so it can be unit tested.
 * Mirrors flipfinder.py.
 */
public final class FlipScorer
{
	// GE tax: 2% of the sell price, rounded down, capped at 5m per item.
	// Source: https://oldschool.runescape.wiki/w/Tax
	static final double TAX_RATE = 0.02;
	static final int TAX_CAP = 5_000_000;
	static final Set<String> TAX_EXEMPT = new HashSet<>(Arrays.asList(
		"Old school bond", "Energy potion",
		"Bronze arrow", "Bronze dart", "Iron arrow", "Iron dart", "Mind rune",
		"Steel arrow", "Steel dart",
		"Bass", "Bread", "Cake", "Cooked chicken", "Cooked meat", "Herring",
		"Lobster", "Mackerel", "Meat pie", "Pike", "Salmon", "Shrimps", "Tuna",
		"Ardougne teleport", "Camelot teleport", "Civitas illa fortis teleport",
		"Falador teleport", "Games necklace(8)", "Kourend castle teleport",
		"Lumbridge teleport", "Ring of dueling(8)", "Teleport to house",
		"Varrock teleport",
		"Chisel", "Gardening trowel", "Glassblowing pipe", "Hammer", "Needle",
		"Pestle and mortar", "Rake", "Saw", "Secateurs", "Seed dibber", "Shears",
		"Spade", "Watering can"
	));

	private FlipScorer()
	{
	}

	/** Settings for one scoring pass. */
	public static final class Settings
	{
		long budget = 10_000_000;
		long minVolume = 100;
		long maxPrice = 0; // 0 = no limit
		int minMargin = 1;
		double maxAgeMinutes = 30;
		double maxSpikePercent = 15;
		double fillShare = 0.10;
		boolean f2pOnly = false;
		SortOrder sort = SortOrder.PROFIT;
	}

	public static int tax(int sellPrice, String name)
	{
		if (TAX_EXEMPT.contains(name))
		{
			return 0;
		}
		return (int) Math.min((long) Math.floor(sellPrice * TAX_RATE), TAX_CAP);
	}

	public static List<Flip> score(Collection<MarketItem> items, Settings s, long nowSeconds)
	{
		List<Flip> out = new ArrayList<>();
		for (MarketItem it : items)
		{
			if (s.f2pOnly && it.isMembers())
			{
				continue;
			}
			int hi = it.getHigh();
			int lo = it.getLow();
			if (hi <= 0 || lo <= 0 || it.getHighTime() <= 0 || it.getLowTime() <= 0)
			{
				continue;
			}
			double ageMinutes = (nowSeconds - Math.min(it.getHighTime(), it.getLowTime())) / 60.0;
			if (ageMinutes > s.maxAgeMinutes)
			{
				continue;
			}

			// Undercut by 1gp on each side so the offer is first in line.
			int buyAt = lo + 1;
			int sellAt = hi - 1;
			if (buyAt >= sellAt)
			{
				continue;
			}
			if (s.maxPrice > 0 && buyAt > s.maxPrice)
			{
				continue;
			}
			int tax = tax(sellAt, it.getName());
			int margin = sellAt - tax - buyAt;
			if (margin < s.minMargin)
			{
				continue;
			}

			long hv = it.getHighVolume1h();
			long lv = it.getLowVolume1h();
			if (hv + lv < s.minVolume)
			{
				continue;
			}

			// Skip items whose latest trade is far off the hourly average: likely a spike.
			double spike = 0;
			if (it.getAvgHigh1h() > 0)
			{
				spike = Math.max(spike, Math.abs(hi - it.getAvgHigh1h()) * 100.0 / it.getAvgHigh1h());
			}
			if (it.getAvgLow1h() > 0)
			{
				spike = Math.max(spike, Math.abs(lo - it.getAvgLow1h()) * 100.0 / it.getAvgLow1h());
			}
			if (spike > s.maxSpikePercent)
			{
				continue;
			}

			// GUESS: you can fill about fillShare of the thinner side's volume over a 4h window.
			long fillable = (long) (Math.min(hv, lv) * 4 * s.fillShare);
			long qty = Math.min(s.budget / buyAt, fillable);
			if (it.getBuyLimit() > 0)
			{
				qty = Math.min(qty, it.getBuyLimit());
			}
			if (qty <= 0)
			{
				continue;
			}

			out.add(new Flip(it.getId(), it.getName(), it.isMembers(), buyAt, sellAt, tax, margin,
				margin * 100.0 / buyAt, it.getBuyLimit(), hv + lv, (int) qty, qty * margin,
				(int) Math.max(0, ageMinutes), spike));
		}
		out.sort(comparator(s.sort));
		return out;
	}

	static Comparator<Flip> comparator(SortOrder sort)
	{
		switch (sort)
		{
			case MARGIN:
				return Comparator.comparingInt(Flip::getMargin).reversed();
			case ROI:
				return Comparator.comparingDouble(Flip::getRoiPercent).reversed();
			case VOLUME:
				return Comparator.comparingLong(Flip::getVolume1h).reversed();
			case PROFIT:
			default:
				return Comparator.comparingLong(Flip::getProfit).reversed();
		}
	}
}
