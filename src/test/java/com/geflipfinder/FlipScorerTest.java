package com.geflipfinder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class FlipScorerTest
{
	private static final long NOW = 1_800_000_000L;

	private static MarketItem item(int id, String name, boolean members, int limit, int high, int low,
		int avgHigh, int avgLow, long hv, long lv)
	{
		return new MarketItem(id, name, members, limit, high, low, NOW - 60, NOW - 60, avgHigh, avgLow, hv, lv);
	}

	@Test
	public void taxIsTwoPercentRoundedDownAndCapped()
	{
		assertEquals(0, FlipScorer.tax(49, "Coal"));
		assertEquals(1, FlipScorer.tax(50, "Coal"));
		assertEquals(341, FlipScorer.tax(17_089, "Divine battlemage potion(4)"));
		assertEquals(5_000_000, FlipScorer.tax(2_000_000_000, "Twisted bow"));
		assertEquals(0, FlipScorer.tax(10_000_000, "Old school bond"));
	}

	@Test
	public void matchesPythonResultForDivineBattlemage()
	{
		// Same inputs as the 2026-12-06 flipfinder.py run: buy 15,954, sell 17,090, margin 795, qty 358.
		MarketItem it = item(24623, "Divine battlemage potion(4)", true, 2000, 17_091, 15_953, 16_500, 15_500, 1000, 895);
		List<Flip> flips = FlipScorer.score(Arrays.asList(it), new FlipScorer.Settings(), NOW);
		assertEquals(1, flips.size());
		Flip f = flips.get(0);
		assertEquals(15_954, f.getBuyAt());
		assertEquals(17_090, f.getSellAt());
		assertEquals(341, f.getTax());
		assertEquals(795, f.getMargin());
		assertEquals(358, f.getQuantity());
		assertEquals(284_610, f.getProfit());
	}

	@Test
	public void filtersAndSorts()
	{
		List<MarketItem> items = Arrays.asList(
			item(1, "Cheap", true, 10_000, 120, 100, 120, 100, 5000, 5000),
			item(2, "Spiky", true, 10_000, 200, 100, 120, 100, 5000, 5000),      // 66% off avg
			item(3, "Thin", true, 10_000, 120, 100, 120, 100, 10, 10),           // low volume
			item(4, "Crossed", true, 10_000, 100, 100, 100, 100, 5000, 5000),    // no spread
			item(5, "Members item", true, 50, 2_000, 1_800, 2_000, 1_800, 900, 900),
			item(6, "F2P item", false, 10_000, 60, 50, 60, 50, 9000, 9000));
		FlipScorer.Settings s = new FlipScorer.Settings();
		List<Flip> flips = FlipScorer.score(items, s, NOW);
		assertEquals(3, flips.size());
		for (int i = 1; i < flips.size(); i++)
		{
			assertTrue(flips.get(i - 1).getProfit() >= flips.get(i).getProfit());
		}

		s.f2pOnly = true;
		flips = FlipScorer.score(items, s, NOW);
		assertEquals(1, flips.size());
		assertEquals("F2P item", flips.get(0).getName());
	}

	@Test
	public void skipsStalePrices()
	{
		MarketItem old = new MarketItem(1, "Old", true, 100, 120, 100, NOW - 3600, NOW - 60, 120, 100, 5000, 5000);
		assertTrue(FlipScorer.score(Arrays.asList(old), new FlipScorer.Settings(), NOW).isEmpty());
	}
}
